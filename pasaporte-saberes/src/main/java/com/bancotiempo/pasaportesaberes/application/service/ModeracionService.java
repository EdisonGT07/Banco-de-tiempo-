package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.ModeracionUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioOferta;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioUsuario;
import com.bancotiempo.pasaportesaberes.application.port.out.UnidadDeTrabajo;
import com.bancotiempo.pasaportesaberes.domain.model.Administrador;
import com.bancotiempo.pasaportesaberes.domain.model.Oferta;

import java.util.Objects;

public final class ModeracionService implements ModeracionUseCases {
    private final RepositorioUsuario usuarios;
    private final RepositorioOferta ofertas;
    private final UnidadDeTrabajo unidadDeTrabajo;

    public ModeracionService(
            RepositorioUsuario usuarios,
            RepositorioOferta ofertas,
            UnidadDeTrabajo unidadDeTrabajo
    ) {
        this.usuarios = Objects.requireNonNull(usuarios);
        this.ofertas = Objects.requireNonNull(ofertas);
        this.unidadDeTrabajo = Objects.requireNonNull(unidadDeTrabajo);
    }

    @Override
    public Oferta retirarOferta(Long administradorId, Long ofertaId) {
        if (administradorId == null || ofertaId == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El administrador y la oferta son obligatorios");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            usuarios.buscarPorId(administradorId)
                    .filter(Administrador.class::isInstance)
                    .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_AUTORIZADO,
                            "El usuario no es administrador"));
            Oferta oferta = ofertas.buscarPorId(ofertaId)
                    .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_ENCONTRADO,
                            "No se encontró la oferta"));
            if (!oferta.activa()) {
                return oferta;
            }
            return ofertas.guardar(oferta.desactivar());
        });
    }

    private static ErrorAplicacionException error(
            ErrorAplicacionException.Codigo codigo,
            String mensaje
    ) {
        return new ErrorAplicacionException(codigo, mensaje);
    }
}
