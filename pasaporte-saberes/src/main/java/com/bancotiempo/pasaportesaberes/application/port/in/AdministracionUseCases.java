package com.bancotiempo.pasaportesaberes.application.port.in;

import com.bancotiempo.pasaportesaberes.domain.model.Persona;
import com.bancotiempo.pasaportesaberes.domain.model.Reporte;

import java.math.BigDecimal;
import java.util.List;

public interface AdministracionUseCases {
    PanelImpacto obtenerPanelImpacto();

    List<Reporte> listarReportesPendientes(Long administradorId);

    Reporte revisarReporte(SesionesUseCases.RevisionReporte solicitud);

    Persona desbloquearUsuario(DesbloquearUsuario solicitud);

    record PanelImpacto(
            BigDecimal horasIntercambiadas,
            long personasFormadas,
            long habilidadesNuevas,
            long credencialesEmitidas,
            long verificaciones
    ) {
    }

    record DesbloquearUsuario(Long administradorId, Long personaId) {
    }
}
