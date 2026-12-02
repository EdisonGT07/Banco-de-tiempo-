package com.bancotiempo.pasaportesaberes.application.port.in;

import com.bancotiempo.pasaportesaberes.domain.model.Evidencia;
import com.bancotiempo.pasaportesaberes.domain.model.Reporte;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public interface SesionesUseCases {
    List<HistorialSesion> consultarHistorial(Long personaId);

    List<SesionResumen> consultarSesionesDisponibles(Long personaId);

    List<SesionResumen> consultarSesionesActivas(Long personaId);

    int expirarConfirmacionesVencidas();

    Sesion inscribirseEnSesion(Long aprendizId, Long sesionId);

    Sesion proponerHorario(
            Long tutorId,
            Long sesionId,
            OffsetDateTime iniciaEn,
            String lugarOEnlace
    );

    Sesion confirmarHorario(Long aprendizId, Long sesionId);

    Sesion guardarEnlaceMeet(Long tutorId, Long sesionId, String enlaceMeet);

    Sesion cancelarInscripcion(Long actorId, Long sesionId);

    Handshake iniciarHandshake(Long tutorId, Long sesionId);

    Sesion confirmarHandshake(ConfirmarHandshake solicitud);

    Sesion confirmarFinSesion(Long actorId, Long sesionId);

    Reporte reportarProblema(ReportarProblema solicitud);

    Sesion reportarInasistencia(Long actorId, Long sesionId, Sesion.Inasistente inasistente);

    List<Sesion> consultarDisponibilidadPrioritaria(Long personaId);

    Reporte revisarReporte(RevisionReporte solicitud);

    enum RolParticipacion {
        APRENDIZ,
        TUTOR
    }

    record HistorialSesion(
            Long sesionId,
            String habilidad,
            String nombreParticipante,
            RolParticipacion rol,
            BigDecimal duracionHoras,
            OffsetDateTime iniciaEn,
            boolean parcial
    ) {
        public HistorialSesion(
                Long sesionId,
                String habilidad,
                String nombreParticipante,
                RolParticipacion rol,
                BigDecimal duracionHoras,
                OffsetDateTime iniciaEn
        ) {
            this(sesionId, habilidad, nombreParticipante, rol, duracionHoras, iniciaEn, false);
        }
    }

    record SesionResumen(
            Long sesionId,
            Long ofertaId,
            Long tutorId,
            String nombreTutor,
            Long aprendizId,
            String nombreAprendiz,
            String habilidad,
            BigDecimal duracionHoras,
            OffsetDateTime iniciaEn,
            String lugarOEnlace,
            Sesion.EstadoSesion estado,
            boolean prioritaria,
            String enlaceMeet
    ) {
    }

    record Handshake(Evidencia evidencia, String token, String codigoCorto) {
    }

    record ConfirmarHandshake(
            Long aprendizId,
            Long sesionId,
            String token,
            String codigoCorto,
            byte[] foto,
            String tipoContenidoFoto,
            BigDecimal latitud,
            BigDecimal longitud,
            boolean consienteEvidencia
    ) {
        public ConfirmarHandshake {
            foto = foto == null ? null : foto.clone();
        }

        @Override
        public byte[] foto() {
            return foto == null ? null : foto.clone();
        }
    }

    record ReportarProblema(Long autorId, Long sesionId, String motivo) {
    }

    record RevisionReporte(
            Long administradorId,
            Long reporteId,
            Reporte.Resolucion resolucion,
            BigDecimal horasReconocidas,
            String motivo
    ) {
    }
}
