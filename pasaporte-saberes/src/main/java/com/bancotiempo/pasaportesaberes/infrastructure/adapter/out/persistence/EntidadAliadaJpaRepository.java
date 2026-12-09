package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EntidadAliadaJpaRepository
        extends JpaRepository<EntidadAliadaJpaEntity, Long> {
    boolean existsByCodigoInstitucional(String codigoInstitucional);
}
