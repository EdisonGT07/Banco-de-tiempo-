package com.bancotiempo.pasaportesaberes.infrastructure.adapter.in.rest;

import com.bancotiempo.pasaportesaberes.application.port.in.SesionesUseCases;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/sesiones")
@SecurityRequirement(name = "bearerAuth")
public class SesionesRestController {
    private final SesionesUseCases sesiones;

    public SesionesRestController(SesionesUseCases sesiones) {
        this.sesiones = sesiones;
    }

    @GetMapping("/me/historial")
    public List<RespuestasApi.HistorialSesionResponse> historial(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return sesiones.consultarHistorial(IdentidadAutenticada.usuarioId(jwt)).stream()
                .map(RespuestasApi::historialSesion)
                .toList();
    }

    @GetMapping("/disponibles")
    public List<RespuestasApi.SesionResumenResponse> sesionesDisponibles(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return sesiones.consultarSesionesDisponibles(
                        IdentidadAutenticada.usuarioId(jwt))
                .stream()
                .map(RespuestasApi::sesionResumen)
                .toList();
    }

    @GetMapping("/me/activas")
    public List<RespuestasApi.SesionResumenResponse> sesionesActivas(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return sesiones.consultarSesionesActivas(
                        IdentidadAutenticada.usuarioId(jwt))
                .stream()
                .map(RespuestasApi::sesionResumen)
                .toList();
    }

    @GetMapping("/disponibilidad-prioritaria")
    public List<RespuestasApi.SesionPrioritariaResponse> disponibilidadPrioritaria(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return sesiones.consultarDisponibilidadPrioritaria(
                        IdentidadAutenticada.usuarioId(jwt))
                .stream()
                .map(RespuestasApi::sesionPrioritaria)
                .toList();
    }

    @PostMapping("/{sesionId}/inscripcion")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestasApi.SesionResponse inscribirse(
            @PathVariable Long sesionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(
                sesiones.inscribirseEnSesion(
                        IdentidadAutenticada.usuarioId(jwt),
                        sesionId
                )
        );
    }

    @PostMapping("/{sesionId}/propuesta-horario")
    public RespuestasApi.SesionResponse proponerHorario(
            @PathVariable Long sesionId,
            @Valid @RequestBody PropuestaHorarioRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(sesiones.proponerHorario(
                IdentidadAutenticada.usuarioId(jwt),
                sesionId,
                request.iniciaEn(),
                request.lugarOEnlace()
        ));
    }

    @PostMapping("/{sesionId}/confirmacion-horario")
    public RespuestasApi.SesionResponse confirmarHorario(
            @PathVariable Long sesionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(sesiones.confirmarHorario(
                IdentidadAutenticada.usuarioId(jwt),
                sesionId
        ));
    }

    @PostMapping("/{sesionId}/enlace-meet")
    public RespuestasApi.SesionResponse guardarEnlaceMeet(
            @PathVariable Long sesionId,
            @Valid @RequestBody EnlaceMeetRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(sesiones.guardarEnlaceMeet(
                IdentidadAutenticada.usuarioId(jwt),
                sesionId,
                request.enlaceMeet()
        ));
    }

    @DeleteMapping("/{sesionId}/inscripcion")
    public RespuestasApi.SesionResponse cancelarInscripcion(
            @PathVariable Long sesionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(
                sesiones.cancelarInscripcion(
                        IdentidadAutenticada.usuarioId(jwt),
                        sesionId
                )
        );
    }

    @PostMapping("/{sesionId}/handshake")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestasApi.HandshakeResponse iniciarHandshake(
            @PathVariable Long sesionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.handshake(
                sesiones.iniciarHandshake(
                        IdentidadAutenticada.usuarioId(jwt),
                        sesionId
                )
        );
    }

    @PostMapping(path = "/{sesionId}/confirmacion-handshake",
            consumes = "multipart/form-data")
    public RespuestasApi.SesionResponse confirmarHandshake(
            @PathVariable Long sesionId,
            @Valid @RequestPart("solicitud") ConfirmarHandshakeRequest request,
            @RequestPart(value = "foto", required = false) MultipartFile foto,
            @AuthenticationPrincipal Jwt jwt
    ) throws IOException {
        byte[] bytes = foto == null ? null : foto.getBytes();
        String tipoContenido = foto == null ? null : foto.getContentType();
        return RespuestasApi.sesion(sesiones.confirmarHandshake(
                new SesionesUseCases.ConfirmarHandshake(
                        IdentidadAutenticada.usuarioId(jwt),
                        sesionId,
                        request.token(),
                        request.codigoCorto(),
                        bytes,
                        tipoContenido,
                        request.latitud(),
                        request.longitud(),
                        request.consienteEvidencia()
                )
        ));
    }

    @PostMapping("/{sesionId}/confirmacion-fin")
    public RespuestasApi.SesionResponse confirmarFin(
            @PathVariable Long sesionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(sesiones.confirmarFinSesion(
                IdentidadAutenticada.usuarioId(jwt),
                sesionId
        ));
    }

    @PostMapping("/{sesionId}/reportes")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestasApi.ReporteResponse reportarProblema(
            @PathVariable Long sesionId,
            @Valid @RequestBody ReportarProblemaRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.reporte(sesiones.reportarProblema(
                new SesionesUseCases.ReportarProblema(
                        IdentidadAutenticada.usuarioId(jwt),
                        sesionId,
                        request.motivo()
                )
        ));
    }

    @PostMapping("/{sesionId}/inasistencias")
    public RespuestasApi.SesionResponse reportarInasistencia(
            @PathVariable Long sesionId,
            @Valid @RequestBody InasistenciaRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return RespuestasApi.sesion(sesiones.reportarInasistencia(
                IdentidadAutenticada.usuarioId(jwt),
                sesionId,
                request.inasistente()
        ));
    }

    public record ConfirmarHandshakeRequest(
            String token,
            String codigoCorto,
            BigDecimal latitud,
            BigDecimal longitud,
            boolean consienteEvidencia
    ) {
    }

    public record ReportarProblemaRequest(@NotBlank String motivo) {
    }

    public record PropuestaHorarioRequest(
            @NotNull java.time.OffsetDateTime iniciaEn,
            @Size(max = 300) String lugarOEnlace
    ) {
    }

    public record EnlaceMeetRequest(
            @NotBlank @Size(max = 2048) String enlaceMeet
    ) {
    }

    public record InasistenciaRequest(@NotNull Sesion.Inasistente inasistente) {
    }
}
