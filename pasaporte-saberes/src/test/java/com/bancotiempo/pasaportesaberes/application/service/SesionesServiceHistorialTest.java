package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.port.in.PasaporteUseCases;
import com.bancotiempo.pasaportesaberes.application.port.in.SesionesUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.AlmacenEvidencias;
import com.bancotiempo.pasaportesaberes.application.port.out.GeneradorToken;
import com.bancotiempo.pasaportesaberes.application.port.out.NotificadorTope;
import com.bancotiempo.pasaportesaberes.application.port.out.PoliticaTope;
import com.bancotiempo.pasaportesaberes.application.port.out.Reloj;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioBilletera;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioEvidencia;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioOferta;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioReporte;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioSesion;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioTransaccion;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioUsuario;
import com.bancotiempo.pasaportesaberes.application.port.out.UnidadDeTrabajo;
import com.bancotiempo.pasaportesaberes.domain.model.Habilidad;
import com.bancotiempo.pasaportesaberes.domain.model.Oferta;
import com.bancotiempo.pasaportesaberes.domain.model.Persona;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SesionesServiceHistorialTest {
    private final RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
    private final RepositorioSesion sesiones = mock(RepositorioSesion.class);
    private final RepositorioReporte reportes = mock(RepositorioReporte.class);
    private final SesionesService servicio = new SesionesService(
            usuarios,
            mock(RepositorioOferta.class),
            sesiones,
            mock(RepositorioBilletera.class),
            mock(RepositorioTransaccion.class),
            mock(RepositorioEvidencia.class),
            reportes,
            mock(GeneradorToken.class),
            mock(AlmacenEvidencias.class),
            mock(PoliticaTope.class),
            mock(NotificadorTope.class),
            mock(UnidadDeTrabajo.class),
            mock(Reloj.class),
            mock(PasaporteUseCases.class),
            Duration.ofMinutes(30)
    );

    @Test
    void devuelveUnHistorialVacioCuandoLaPersonaNoTieneSesiones() {
        Persona persona = persona(42L, "Ada");
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(sesiones.listarPorPersona(42L)).thenReturn(List.of());

        assertThat(servicio.consultarHistorial(42L)).isEmpty();
    }

    @Test
    void devuelveClasesCompletadasYAjustesParcialesEnOrdenYConHorasReconocidas() {
        Persona persona = persona(42L, "Ada");
        Persona tutora = persona(17L, "Lucía");
        Persona aprendiz = persona(23L, "Mateo");
        Sesion aprendida = sesion(
                1L,
                tutora,
                persona,
                OffsetDateTime.parse("2026-01-10T15:00:00Z"),
                Sesion.EstadoSesion.COMPLETADA
        );
        Sesion ensenada = sesion(
                2L,
                persona,
                aprendiz,
                OffsetDateTime.parse("2026-02-10T15:00:00Z"),
                Sesion.EstadoSesion.COMPLETADA
        );
        Sesion pendiente = sesion(
                3L,
                tutora,
                persona,
                OffsetDateTime.parse("2026-03-10T15:00:00Z"),
                Sesion.EstadoSesion.RESERVADA
        );
        Sesion parcial = sesion(
                4L,
                tutora,
                persona,
                OffsetDateTime.parse("2026-03-10T15:00:00Z"),
                Sesion.EstadoSesion.RESUELTA
        );
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(sesiones.listarPorPersona(42L))
                .thenReturn(List.of(aprendida, pendiente, ensenada, parcial));
        when(reportes.buscarHorasReconocidasPorSesion(4L))
                .thenReturn(Optional.of(new BigDecimal("0.40")));

        var historial = servicio.consultarHistorial(42L);

        assertThat(historial).hasSize(3);
        assertThat(historial)
                .extracting(SesionesUseCases.HistorialSesion::sesionId)
                .containsExactly(4L, 2L, 1L);
        assertThat(historial.get(0).duracionHoras()).isEqualByComparingTo("0.40");
        assertThat(historial.get(0).parcial()).isTrue();
        assertThat(historial.get(0).rol())
                .isEqualTo(SesionesUseCases.RolParticipacion.APRENDIZ);
        assertThat(historial.get(0).nombreParticipante()).isEqualTo("Lucía");
        assertThat(historial.get(1).rol())
                .isEqualTo(SesionesUseCases.RolParticipacion.TUTOR);
        assertThat(historial.get(1).nombreParticipante()).isEqualTo("Mateo");
        assertThat(historial.get(1).parcial()).isFalse();
        assertThat(historial.get(2).rol())
                .isEqualTo(SesionesUseCases.RolParticipacion.APRENDIZ);
        assertThat(historial.get(2).nombreParticipante()).isEqualTo("Lucía");
    }

    @Test
    void omiteUnaResolucionParcialSinHorasReconocidas() {
        Persona persona = persona(42L, "Ada");
        Sesion parcial = sesion(
                4L,
                persona(17L, "Lucía"),
                persona,
                OffsetDateTime.parse("2026-03-10T15:00:00Z"),
                Sesion.EstadoSesion.RESUELTA
        );
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(sesiones.listarPorPersona(42L)).thenReturn(List.of(parcial));
        when(reportes.buscarHorasReconocidasPorSesion(4L))
                .thenReturn(Optional.of(BigDecimal.ZERO));

        assertThat(servicio.consultarHistorial(42L)).isEmpty();
    }

    @Test
    void omiteSolicitudesSinHorarioAlConstruirElHistorial() {
        Persona persona = persona(42L, "Ada");
        Persona tutora = persona(17L, "Lucía");
        OffsetDateTime creadaEn = OffsetDateTime.parse("2026-03-10T15:00:00Z");
        Oferta oferta = new Oferta(
                5L,
                tutora,
                new Habilidad(1L, "Guitarra", "Arte y cultura"),
                "Clase de guitarra",
                new BigDecimal("1.50"),
                Oferta.Modalidad.VIRTUAL,
                null,
                Oferta.DestinoHoras.BILLETERA_PROPIA,
                null,
                true,
                creadaEn.minusDays(2)
        );
        Sesion solicitada = new Sesion(
                5L,
                oferta,
                persona,
                null,
                null,
                Sesion.EstadoSesion.SOLICITADA,
                null,
                null,
                null,
                0,
                creadaEn
        );
        Sesion completada = sesion(
                1L,
                tutora,
                persona,
                creadaEn.minusDays(1),
                Sesion.EstadoSesion.COMPLETADA
        );
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(sesiones.listarPorPersona(42L)).thenReturn(List.of(solicitada, completada));

        assertThat(servicio.consultarHistorial(42L))
                .extracting(SesionesUseCases.HistorialSesion::sesionId)
                .containsExactly(1L);
    }

    private static Sesion sesion(
            Long id,
            Persona tutora,
            Persona aprendiz,
            OffsetDateTime iniciaEn,
            Sesion.EstadoSesion estado
    ) {
        if (estado == Sesion.EstadoSesion.RESUELTA) {
            return sesion(
                    id,
                    tutora,
                    aprendiz,
                    iniciaEn,
                    Sesion.EstadoSesion.RESERVADA
            ).disputar(aprendiz).resolverParcialmente(88L);
        }
        Oferta oferta = new Oferta(
                id,
                tutora,
                new Habilidad(1L, "Guitarra", "Arte y cultura"),
                "Clase de guitarra",
                new BigDecimal("1.50"),
                Oferta.Modalidad.VIRTUAL,
                null,
                Oferta.DestinoHoras.BILLETERA_PROPIA,
                null,
                true,
                iniciaEn.minusDays(2)
        );
        OffsetDateTime confirmacionTutor =
                estado == Sesion.EstadoSesion.COMPLETADA ? iniciaEn.plusHours(1) : null;
        OffsetDateTime confirmacionAprendiz =
                estado == Sesion.EstadoSesion.COMPLETADA ? iniciaEn.plusHours(1) : null;
        return new Sesion(
                id,
                oferta,
                aprendiz,
                iniciaEn,
                null,
                estado,
                confirmacionTutor,
                confirmacionAprendiz,
                null,
                0,
                iniciaEn.minusDays(3)
        );
    }

    private static Persona persona(Long id, String nombre) {
        Persona persona = new Persona();
        persona.setId(id);
        persona.setNombre(nombre);
        return persona;
    }
}
