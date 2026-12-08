package edu.unam.talleres.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.ConflictoDeConcurrenciaException;
import edu.unam.talleres.model.EstadoTaller;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.model.TallerException;
import edu.unam.talleres.repository.TallerRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.StaleStateException;
import org.hibernate.internal.SessionImpl;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CierreService {

    private final TallerRepository talleres;

    private final EntityManager entityManager;

    private final Clock reloj;

    public CierreService(TallerRepository talleres, EntityManager entityManager, Clock reloj) {
        this.talleres = talleres;
        this.entityManager = entityManager;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        // UC-005 BR-001 / ADR-013 b): solo se ofrecen talleres con las inscripciones
        // abiertas, filtrados en la base por estado y fecha límite inclusiva.
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.buscarAbiertos(EstadoTaller.ABIERTO, hoy).stream()
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @Transactional
    public void cerrar(Long tallerId) {
        // ADR-002: la obligatoriedad del dato de entrada se valida antes del dominio.
        if (tallerId == null) {
            throw new TallerException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaCerrar(tallerId)
                .orElseThrow(() -> new TallerException("El taller elegido no es válido."));
        // UC-005 BR-001 / A2 / A4: la entidad decide si el cierre está permitido.
        taller.cerrar(LocalDate.now(reloj));
        try {
            // ADR-008: el incremento de versión del bloqueo optimista se resuelve en
            // beforeTransactionCompletion, no en flush. Se fuerza aquí, dentro de la
            // transacción, para poder traducirlo antes de salir del servicio.
            talleres.flush();
            entityManager.unwrap(SessionImpl.class).beforeTransactionCompletion();
        } catch (OptimisticLockingFailureException | StaleStateException ex) {
            // UC-005 A3: el taller cambió durante la confirmación.
            throw new ConflictoDeConcurrenciaException(
                    "El taller cambió y las inscripciones no se cerraron.", ex);
        }
    }
}
