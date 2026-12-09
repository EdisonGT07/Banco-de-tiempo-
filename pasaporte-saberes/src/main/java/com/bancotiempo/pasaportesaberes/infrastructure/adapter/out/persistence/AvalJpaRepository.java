package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvalJpaRepository extends JpaRepository<AvalJpaEntity, Long> {
    List<AvalJpaEntity> findAllByCredencialId(Long credencialId);

    Optional<AvalJpaEntity> findByEntidadIdAndCredencialId(
            Long entidadId,
            Long credencialId
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from AvalJpaEntity a where a.entidadId = :entidadId")
    int deleteAllByEntidadId(@Param("entidadId") Long entidadId);
}
