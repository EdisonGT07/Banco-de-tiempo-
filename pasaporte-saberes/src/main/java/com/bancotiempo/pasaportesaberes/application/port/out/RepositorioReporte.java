package com.bancotiempo.pasaportesaberes.application.port.out;

import com.bancotiempo.pasaportesaberes.domain.model.Reporte;

import java.math.BigDecimal;
import java.util.Optional;

public interface RepositorioReporte {
    Optional<Reporte> buscarPorId(Long id);

    Optional<BigDecimal> buscarHorasReconocidasPorSesion(Long sesionId);

    Reporte guardar(Reporte reporte);
}
