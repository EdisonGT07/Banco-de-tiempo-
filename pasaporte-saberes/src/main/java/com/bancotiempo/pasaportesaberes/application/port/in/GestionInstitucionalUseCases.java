package com.bancotiempo.pasaportesaberes.application.port.in;

import com.bancotiempo.pasaportesaberes.domain.model.Aval;
import com.bancotiempo.pasaportesaberes.domain.model.Credencial;
import com.bancotiempo.pasaportesaberes.domain.model.EntidadAliada;

import java.time.LocalDate;
import java.util.List;

/**
 * Casos de uso con los que el administrador gestiona las entidades aliadas
 * y los avales institucionales de las credenciales.
 */
public interface GestionInstitucionalUseCases {
    EntidadAliada crearEntidad(NuevaEntidad solicitud);

    List<EntidadAliada> listarEntidades(Long administradorId);

    /**
     * Elimina la entidad aliada y todos los avales que emitió.
     *
     * @return cantidad de avales eliminados junto con la entidad
     */
    int eliminarEntidad(Long administradorId, Long entidadId);

    CredencialConAvales consultarCredencial(Long administradorId, String codigoVerificacion);

    Aval emitirAval(EmitirAval solicitud);

    Aval revocarAval(Long administradorId, Long avalId);

    record NuevaEntidad(
            Long administradorId,
            String nombre,
            String correo,
            String contrasena,
            String tipoEntidad,
            String codigoInstitucional
    ) {
    }

    record EmitirAval(
            Long administradorId,
            Long entidadId,
            Long credencialId,
            LocalDate fecha,
            LocalDate vigenciaHasta
    ) {
    }

    record CredencialConAvales(Credencial credencial, List<Aval> avales) {
    }
}
