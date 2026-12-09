package com.bancotiempo.pasaportesaberes.infrastructure.adapter.in.rest;

import com.bancotiempo.pasaportesaberes.application.port.in.ModeracionUseCases;
import com.bancotiempo.pasaportesaberes.domain.model.Oferta;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints del administrador para moderar el contenido publicado.
 */
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearerAuth")
public class ModeracionRestController {
    private final ModeracionUseCases moderacion;

    public ModeracionRestController(ModeracionUseCases moderacion) {
        this.moderacion = moderacion;
    }

    @PatchMapping("/ofertas/{ofertaId}/retiro")
    public OfertaRetiradaResponse retirarOferta(
            @PathVariable Long ofertaId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Oferta oferta = moderacion.retirarOferta(IdentidadAutenticada.usuarioId(jwt), ofertaId);
        return new OfertaRetiradaResponse(oferta.id(), oferta.activa());
    }

    public record OfertaRetiradaResponse(Long ofertaId, boolean activa) {
    }
}
