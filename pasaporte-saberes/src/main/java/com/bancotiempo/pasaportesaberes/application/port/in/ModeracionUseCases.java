package com.bancotiempo.pasaportesaberes.application.port.in;

import com.bancotiempo.pasaportesaberes.domain.model.Oferta;

/**
 * Casos de uso con los que el administrador modera el contenido publicado.
 */
public interface ModeracionUseCases {
    /**
     * Retira una oferta del catálogo (queda inactiva). Las sesiones que ya
     * existían para la oferta no se modifican.
     */
    Oferta retirarOferta(Long administradorId, Long ofertaId);
}
