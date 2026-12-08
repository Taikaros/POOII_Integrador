package edu.unam.talleres.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import edu.unam.talleres.model.EstadoTaller;
import edu.unam.talleres.model.Taller;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TallerRepository extends JpaRepository<Taller, Long> {

    List<Taller> findAllByOrderByIdAsc();

    // ADR-013 b): el combo de talleres abiertos se filtra en la base por estado y
    // fecha límite inclusiva, sin cargar talleres cerrados o vencidos.
    @Query("""
            select t from Taller t
            where t.estado = :estado
              and t.fechaLimite >= :hoy
            order by t.id asc
            """)
    List<Taller> buscarAbiertos(@Param("estado") EstadoTaller estado, @Param("hoy") LocalDate hoy);

    // UC-004 BR-003 / BR-004 / C-006: el listado incluye todos los talleres, filtrado
    // por fecha de inicio inclusiva y paginado en la base de datos.
    @Query("""
            select t from Taller t
            where (:desde is null or t.fechaInicio >= :desde)
              and (:hasta is null or t.fechaInicio <= :hasta)
            """)
    Page<Taller> buscarPorFechaInicio(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
            Pageable pageable);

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
