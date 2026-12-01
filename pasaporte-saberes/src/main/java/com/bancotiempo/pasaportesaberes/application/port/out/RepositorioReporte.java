package com.bancotiempo.pasaportesaberes.application.port.out;

import com.bancotiempo.pasaportesaberes.domain.model.Reporte;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RepositorioReporte {
    Optional<Reporte> buscarPorId(Long id);

    List<Reporte> listarPendientesParaAdmin(Long administradorId);

    Optional<BigDecimal> buscarHorasReconocidasPorSesion(Long sesionId);

    Reporte guardar(Reporte reporte);
}
