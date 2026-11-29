package edu.unam.talleres.repository;

import java.util.List;

import edu.unam.talleres.model.EstadoInscripcion;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    long countByTallerAndEstado(Taller taller, EstadoInscripcion estado);

    boolean existsByTallerAndDocumentoAndEstado(Taller taller, String documento, EstadoInscripcion estado);

    List<Inscripcion> findByTallerAndEstadoOrderByIdAsc(Taller taller, EstadoInscripcion estado);

    List<Inscripcion> findByEstadoOrderByIdAsc(EstadoInscripcion estado);
}
