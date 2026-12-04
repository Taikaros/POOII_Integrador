package edu.unam.talleres.repository;

import java.util.List;
import java.util.Optional;

import edu.unam.talleres.model.Taller;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TallerRepository extends JpaRepository<Taller, Long> {

    List<Taller> findAllByOrderByIdAsc();

    // UC-002 A4: la inscripción decide sobre el taller actualizado; si otro
    // movimiento tocó el taller, la confirmación falla con bloqueo optimista.
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select t from Taller t where t.id = :id")
    Optional<Taller> buscarParaInscribir(@Param("id") Long id);

    // UC-005 A3: el cierre decide sobre el taller actualizado; si otro movimiento
    // tocó el taller, la confirmación falla con bloqueo optimista (ADR-010).
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select t from Taller t where t.id = :id")
    Optional<Taller> buscarParaCerrar(@Param("id") Long id);
}
