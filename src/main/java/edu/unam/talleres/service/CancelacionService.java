package edu.unam.talleres.service;

import java.util.List;

import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.model.ConflictoDeConcurrenciaException;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.InscripcionException;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.StaleStateException;
import org.hibernate.internal.SessionImpl;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelacionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    private final EntityManager entityManager;

    public CancelacionService(TallerRepository talleres, InscripcionRepository inscripciones,
            EntityManager entityManager) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<InscripcionOpcion> vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(Inscripcion.VIGENTE).stream()
                .map(inscripcion -> new InscripcionOpcion(inscripcion.getId(),
                        inscripcion.getTaller().getNombre(), inscripcion.getNombre(),
                        inscripcion.getDocumento()))
                .toList();
    }

    @Transactional
    public void cancelar(Long inscripcionId) {
        Inscripcion inscripcion = inscripcionId == null ? null
                : inscripciones.findById(inscripcionId).orElse(null);
        if (inscripcion == null) {
            throw new InscripcionException("La inscripción ya no está vigente.");
        }
        // La cancelación toca el taller en la misma transacción: si otro movimiento
        // lo cambió, la confirmación falla con bloqueo optimista (ADR-003).
        talleres.buscarParaInscribir(inscripcion.getTaller().getId());
        inscripcion.cancelar();
        inscripciones.save(inscripcion);
        try {
            // ADR-008: el incremento de versión del bloqueo optimista se resuelve en
            // beforeTransactionCompletion, no en flush. Se fuerza aquí, dentro de la
            // transacción, para poder traducirlo antes de salir del servicio.
            inscripciones.flush();
            entityManager.unwrap(SessionImpl.class).beforeTransactionCompletion();
        } catch (OptimisticLockingFailureException | StaleStateException ex) {
            // UC-003 A1: al confirmar, la inscripción ya no está vigente.
            throw new ConflictoDeConcurrenciaException(
                    "La inscripción ya no está vigente.", ex);
        }
        // UC-003 BR-003: el lugar vuelve al cupo; la disponibilidad sale de contar
        // las vigentes, sin contador almacenado.
    }
}
