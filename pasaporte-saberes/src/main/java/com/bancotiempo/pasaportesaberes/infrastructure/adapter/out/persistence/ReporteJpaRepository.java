package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ReporteJpaRepository extends JpaRepository<ReporteJpaEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReporteJpaEntity r where r.id = :id")
    Optional<ReporteJpaEntity> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select r
            from ReporteJpaEntity r
            where r.estado = com.bancotiempo.pasaportesaberes.domain.model.Reporte.EstadoReporte.ABIERTO
               or (r.estado = com.bancotiempo.pasaportesaberes.domain.model.Reporte.EstadoReporte.EN_REVISION
                   and r.revisorId = :administradorId)
            order by r.creadoEn
            """)
    List<ReporteJpaEntity> findAllPendingForAdmin(
            @Param("administradorId") Long administradorId
    );

    @Query(value = """
            SELECT r.horas_reconocidas
            FROM reporte r
            WHERE r.sesion_id = :sesionId
              AND r.estado = 'RESUELTO'
              AND r.resolucion = 'AJUSTAR_HORAS'
              AND r.horas_reconocidas > 0
            ORDER BY r.resuelto_en DESC, r.id DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<BigDecimal> findHorasReconocidasPorSesion(
            @Param("sesionId") Long sesionId
    );
}
