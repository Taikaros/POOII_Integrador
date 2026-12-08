package edu.unam.talleres.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.ConflictoDeConcurrenciaException;
import edu.unam.talleres.model.EstadoTaller;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.InscripcionException;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.StaleStateException;
import org.hibernate.internal.SessionImpl;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InscripcionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    private final EntityManager entityManager;

    private final Clock reloj;

    public InscripcionService(TallerRepository talleres, InscripcionRepository inscripciones,
            EntityManager entityManager, Clock reloj) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.entityManager = entityManager;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        // UC-002 BR-006 / ADR-013 b): solo se ofrecen talleres con la inscripción
        // abierta, filtrados en la base por estado y fecha límite inclusiva.
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.buscarAbiertos(EstadoTaller.ABIERTO, hoy).stream()
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @Transactional
    public void inscribir(Long tallerId, String nombre, String documento) {
        // UC-002 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        String documentoLimpio = documento == null ? "" : documento.strip();
        long vigentes = inscripciones.countByTallerAndEstado(taller, Inscripcion.VIGENTE);
        boolean duplicado = !documentoLimpio.isEmpty() && inscripciones
                .existsByTallerAndDocumentoAndEstado(taller, documentoLimpio, Inscripcion.VIGENTE);
        // UC-002 BR-005: el plazo se evalúa con el reloj inyectado.
        inscripciones.save(taller.inscribir(nombre, documentoLimpio, vigentes, duplicado,
                LocalDate.now(reloj)));
        try {
            // ADR-008: el incremento de versión del bloqueo optimista se resuelve en
            // beforeTransactionCompletion, no en flush. Se fuerza aquí, dentro de la
            // transacción, para poder traducirlo antes de salir del servicio.
            inscripciones.flush();
            entityManager.unwrap(SessionImpl.class).beforeTransactionCompletion();
        } catch (OptimisticLockingFailureException | StaleStateException ex) {
            // UC-002 A4: el taller cambió durante la confirmación.
            throw new ConflictoDeConcurrenciaException(
                    "El taller cambió y la inscripción no quedó hecha.", ex);
        }
    }
}
