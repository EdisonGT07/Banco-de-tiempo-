package com.bancotiempo.pasaportesaberes.infrastructure.adapter.in.rest;

import com.bancotiempo.pasaportesaberes.application.port.in.GestionInstitucionalUseCases;
import com.bancotiempo.pasaportesaberes.domain.model.Aval;
import com.bancotiempo.pasaportesaberes.domain.model.Credencial;
import com.bancotiempo.pasaportesaberes.domain.model.EntidadAliada;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Endpoints del administrador para gestionar entidades aliadas y avales.
 */
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearerAuth")
public class GestionInstitucionalRestController {
    private final GestionInstitucionalUseCases gestion;

    public GestionInstitucionalRestController(GestionInstitucionalUseCases gestion) {
        this.gestion = gestion;
    }

    @PostMapping("/entidades")
    @ResponseStatus(HttpStatus.CREATED)
    public EntidadResponse crearEntidad(
            @Valid @RequestBody NuevaEntidadRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return entidad(gestion.crearEntidad(new GestionInstitucionalUseCases.NuevaEntidad(
                IdentidadAutenticada.usuarioId(jwt),
                request.nombre(),
                request.correo(),
                request.contrasena(),
                request.tipoEntidad(),
                request.codigoInstitucional()
        )));
    }

    @GetMapping("/entidades")
    public List<EntidadResponse> listarEntidades(@AuthenticationPrincipal Jwt jwt) {
        return gestion.listarEntidades(IdentidadAutenticada.usuarioId(jwt)).stream()
                .map(GestionInstitucionalRestController::entidad)
                .toList();
    }

    @DeleteMapping("/entidades/{entidadId}")
    public EntidadEliminadaResponse eliminarEntidad(
            @PathVariable Long entidadId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        int avalesEliminados = gestion.eliminarEntidad(
                IdentidadAutenticada.usuarioId(jwt), entidadId);
        return new EntidadEliminadaResponse(entidadId, avalesEliminados);
    }

    @GetMapping("/credenciales/{codigo}")
    public CredencialAdminResponse consultarCredencial(
            @PathVariable String codigo,
            @AuthenticationPrincipal Jwt jwt
    ) {
        GestionInstitucionalUseCases.CredencialConAvales resultado =
                gestion.consultarCredencial(IdentidadAutenticada.usuarioId(jwt), codigo);
        Credencial credencial = resultado.credencial();
        return new CredencialAdminResponse(
                credencial.id(),
                credencial.codigoVerificacion(),
                credencial.persona().getId(),
                credencial.persona().getNombre(),
                credencial.habilidad().nombre(),
                credencial.horasEnsenadas(),
                credencial.ratingPromedio(),
                resultado.avales().stream()
                        .map(GestionInstitucionalRestController::aval)
                        .toList()
        );
    }

    @PostMapping("/avales")
    @ResponseStatus(HttpStatus.CREATED)
    public AvalAdminResponse emitirAval(
            @Valid @RequestBody EmitirAvalRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return aval(gestion.emitirAval(new GestionInstitucionalUseCases.EmitirAval(
                IdentidadAutenticada.usuarioId(jwt),
                request.entidadId(),
                request.credencialId(),
                request.fecha(),
                request.vigenciaHasta()
        )));
    }

    @PatchMapping("/avales/{avalId}/revocacion")
    public AvalAdminResponse revocarAval(
            @PathVariable Long avalId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return aval(gestion.revocarAval(IdentidadAutenticada.usuarioId(jwt), avalId));
    }

    private static EntidadResponse entidad(EntidadAliada entidad) {
        return new EntidadResponse(
                entidad.getId(),
                entidad.getNombre(),
                entidad.getCorreo(),
                entidad.getTipoEntidad(),
                entidad.getCodigoInstitucional()
        );
    }

    private static AvalAdminResponse aval(Aval aval) {
        return new AvalAdminResponse(
                aval.id(),
                aval.entidad().getId(),
                aval.entidad().getNombre(),
                aval.credencial().id(),
                aval.fecha(),
                aval.vigenciaHasta(),
                aval.estado()
        );
    }

    public record NuevaEntidadRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Email @Size(max = 160) String correo,
            @NotBlank @Size(min = 8, max = 72) String contrasena,
            @NotBlank @Size(max = 40) String tipoEntidad,
            @NotBlank @Size(max = 40) String codigoInstitucional
    ) {
    }

    public record EmitirAvalRequest(
            @NotNull Long entidadId,
            @NotNull Long credencialId,
            @NotNull LocalDate fecha,
            @NotNull LocalDate vigenciaHasta
    ) {
    }

    public record EntidadResponse(
            Long id,
            String nombre,
            String correo,
            String tipoEntidad,
            String codigoInstitucional
    ) {
    }

    public record EntidadEliminadaResponse(Long entidadId, int avalesEliminados) {
    }

    public record AvalAdminResponse(
            Long id,
            Long entidadId,
            String entidadNombre,
            Long credencialId,
            LocalDate fecha,
            LocalDate vigenciaHasta,
            Aval.EstadoAval estado
    ) {
    }

    public record CredencialAdminResponse(
            Long id,
            String codigoVerificacion,
            Long personaId,
            String personaNombre,
            String habilidad,
            BigDecimal horasEnsenadas,
            BigDecimal ratingPromedio,
            List<AvalAdminResponse> avales
    ) {
    }
}
