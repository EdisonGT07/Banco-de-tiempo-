package com.bancotiempo.pasaportesaberes.domain.model;

import com.bancotiempo.pasaportesaberes.domain.exception.SesionInvalidaException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SesionTest {
    private final OffsetDateTime ahora = OffsetDateTime.parse("2026-11-24T10:00:00Z");
    private final Persona tutor = persona(1L);
    private final Persona aprendiz = persona(2L);
    private final Persona ajeno = persona(3L);
    private final Oferta oferta = new Oferta(
            1L,
            tutor,
            new Habilidad(1L, "Habilidad", "General"),
            "Oferta de prueba",
            BigDecimal.ONE,
            Oferta.Modalidad.VIRTUAL,
            null,
            Oferta.DestinoHoras.BILLETERA_PROPIA,
            null,
            true,
            ahora
    );

    @Test
    void reservarAsignaAprendizDistintoDelTutor() {
        Sesion reservada = programada().reservar(aprendiz);

        assertThat(reservada.estado()).isEqualTo(Sesion.EstadoSesion.RESERVADA);
        assertThat(reservada.aprendiz()).isSameAs(aprendiz);
        assertThat(reservada.version()).isEqualTo(1);
        assertThatThrownBy(() -> programada().reservar(tutor))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void solicitudSoloSeReservaCuandoElAprendizConfirmaElHorarioPropuesto() {
        Sesion solicitud = new Sesion(
                null,
                oferta,
                aprendiz,
                null,
                null,
                Sesion.EstadoSesion.SOLICITADA,
                null,
                null,
                null,
                0,
                ahora
        );

        Sesion propuesta = solicitud.proponerHorario(
                tutor,
                ahora.plusDays(1),
                "https://reunion.example"
        );

        assertThat(propuesta.estado()).isEqualTo(Sesion.EstadoSesion.HORARIO_PROPUESTO);
        assertThat(propuesta.ocupaAgenda()).isTrue();
        assertThatThrownBy(() -> propuesta.confirmarHorario(tutor))
                .isInstanceOf(SesionInvalidaException.class);

        Sesion reservada = propuesta.confirmarHorario(aprendiz);
        assertThat(reservada.estado()).isEqualTo(Sesion.EstadoSesion.RESERVADA);
        assertThat(reservada.iniciaEn()).isEqualTo(ahora.plusDays(1));
    }

    @Test
    void soloElTutorPuedeProponerUnHorarioFuturoParaUnaSolicitud() {
        Sesion solicitud = new Sesion(
                null,
                oferta,
                aprendiz,
                null,
                null,
                Sesion.EstadoSesion.SOLICITADA,
                null,
                null,
                null,
                0,
                ahora
        );

        assertThatThrownBy(() -> solicitud.proponerHorario(
                aprendiz,
                ahora.plusDays(1),
                null
        )).isInstanceOf(SesionInvalidaException.class);
        assertThatThrownBy(() -> solicitud.proponerHorario(tutor, null, null))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void handshakeSoloIniciaLaSesionCuandoLoConfirmaElAprendiz() {
        Sesion enCurso = reservada().confirmarHandshake(aprendiz);

        assertThat(enCurso.estado()).isEqualTo(Sesion.EstadoSesion.EN_CURSO);
        assertThat(enCurso.version()).isEqualTo(2);
        assertThatThrownBy(() -> reservada().confirmarHandshake(tutor))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void soloElTutorPuedeCompartirUnEnlaceRealDeGoogleMeet() {
        String enlace = "https://meet.google.com/abc-defg-hij";

        Sesion actualizada = reservada().actualizarEnlaceMeet(tutor, enlace);

        assertThat(actualizada.enlaceMeet()).isEqualTo(enlace);
        assertThat(actualizada.lugarOEnlace()).isNull();
        assertThat(actualizada.version()).isEqualTo(2);
        assertThatThrownBy(() -> reservada().actualizarEnlaceMeet(
                aprendiz,
                enlace
        )).isInstanceOf(SesionInvalidaException.class);
        assertThatThrownBy(() -> reservada().actualizarEnlaceMeet(
                tutor,
                "https://example.com/abc-defg-hij"
        )).isInstanceOf(SesionInvalidaException.class);
        assertThatThrownBy(() -> reservada().actualizarEnlaceMeet(
                tutor,
                "https://meet.google.com/home"
        )).isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void ambasConfirmacionesCompletanLaSesion() {
        Sesion pendiente = enCurso().confirmarFin(tutor, ahora);
        Sesion completada = pendiente.confirmarFin(aprendiz, ahora.plusMinutes(2));

        assertThat(pendiente.estado())
                .isEqualTo(Sesion.EstadoSesion.PENDIENTE_CONFIRMACION);
        assertThat(completada.estado()).isEqualTo(Sesion.EstadoSesion.COMPLETADA);
        assertThat(completada.finConfirmacionTutor()).isEqualTo(ahora);
        assertThat(completada.finConfirmacionAprendiz()).isEqualTo(ahora.plusMinutes(2));
    }

    @Test
    void repetirConfirmacionDelMismoParticipanteNoCambiaLaSesion() {
        Sesion pendiente = enCurso().confirmarFin(tutor, ahora);

        Sesion repetida = pendiente.confirmarFin(tutor, ahora.plusMinutes(10));

        assertThat(repetida).isSameAs(pendiente);
        assertThat(repetida.finConfirmacionTutor()).isEqualTo(ahora);
    }

    @Test
    void participantesAjenoNoPuedeConfirmarElFin() {
        assertThatThrownBy(() -> enCurso().confirmarFin(ajeno, ahora))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void tutorOAprendizPuedeCancelarAntesDeLaHoraProgramada() {
        Sesion canceladaPorTutor = programada().cancelar(tutor, ahora);
        Sesion canceladaPorAprendiz = reservada().cancelar(aprendiz, ahora);

        assertThat(canceladaPorTutor.estado()).isEqualTo(Sesion.EstadoSesion.CANCELADA);
        assertThat(canceladaPorAprendiz.estado()).isEqualTo(Sesion.EstadoSesion.CANCELADA);
        assertThat(canceladaPorAprendiz.canceladaPorId()).isEqualTo(aprendiz.getId());
        assertThatThrownBy(() -> reservada().cancelar(ajeno, ahora))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void aplicaLosLimitesDeCancelacionYRepublicaSoloLaCancelacionTardiaDelAprendiz() {
        Sesion sesionAprendiz = reservada();
        Sesion canceladaCuatroHorasAntes = new Sesion(
                sesionAprendiz.id(),
                oferta,
                aprendiz,
                ahora.plusHours(4),
                null,
                Sesion.EstadoSesion.RESERVADA,
                null,
                null,
                null,
                0,
                ahora
        ).cancelar(aprendiz, ahora);
        Sesion canceladaAntesDeCuatroHoras = reservada().cancelar(aprendiz, ahora);
        Sesion espacioPrioritario =
                canceladaAntesDeCuatroHoras.crearDisponibilidadPrioritaria(ahora);
        Sesion canceladaPorTutor = programada().cancelar(tutor, ahora.plusMinutes(30));

        assertThat(canceladaCuatroHorasAntes.cancelacionTardia()).isFalse();
        assertThat(espacioPrioritario.prioritaria()).isTrue();
        assertThat(espacioPrioritario.sesionOrigenId()).isEqualTo(sesionAprendiz.id());
        assertThat(canceladaPorTutor.cancelacionTardia()).isTrue();
        assertThatThrownBy(() -> canceladaPorTutor.crearDisponibilidadPrioritaria(ahora))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void noPermiteCancelarAlLlegarLaHoraProgramadaNiDespuesDeIniciar() {
        assertThatThrownBy(() -> reservada().cancelar(tutor, programada().iniciaEn()))
                .isInstanceOf(SesionInvalidaException.class);
        assertThatThrownBy(() -> enCurso().cancelar(tutor, ahora))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void inasistenciaRequierePlazoVencidoYReporteDelParticipanteQueAsistio() {
        Sesion reservada = reservada();
        OffsetDateTime limite = reservada.iniciaEn().plusMinutes(15);

        assertThatThrownBy(() -> reservada.marcarInasistencia(
                aprendiz, Sesion.Inasistente.TUTOR, limite.minusNanos(1), Duration.ofMinutes(15)
        )).isInstanceOf(SesionInvalidaException.class);

        Sesion noAsistio = reservada.marcarInasistencia(
                aprendiz,
                Sesion.Inasistente.TUTOR,
                limite,
                Duration.ofMinutes(15)
        );
        assertThat(noAsistio.estado()).isEqualTo(Sesion.EstadoSesion.NO_ASISTIO);
        assertThat(noAsistio.inasistente()).isEqualTo(Sesion.Inasistente.TUTOR);
        assertThat(noAsistio.inasistenciaReportadaEn()).isEqualTo(limite);
    }

    @Test
    void participanteNoPuedeReportarseComoInasistente() {
        assertThatThrownBy(() -> reservada().marcarInasistencia(
                tutor,
                Sesion.Inasistente.TUTOR,
                programada().iniciaEn().plusHours(1),
                Duration.ofMinutes(15)
        )).isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void expiracionCuentaDesdeLaPrimeraConfirmacion() {
        Sesion pendiente = enCurso().confirmarFin(tutor, ahora);
        OffsetDateTime limite = ahora.plusHours(72);

        assertThatThrownBy(() -> pendiente.expirar(
                limite.minusNanos(1), Duration.ofHours(72)))
                .isInstanceOf(SesionInvalidaException.class);

        Sesion expirada = pendiente.expirar(limite, Duration.ofHours(72));
        assertThat(expirada.estado()).isEqualTo(Sesion.EstadoSesion.EXPIRADA);
        assertThat(expirada.finConfirmacionTutor()).isEqualTo(ahora);
    }

    @Test
    void detectaCrucesDeAgendaPeroPermiteHorariosAdyacentes() {
        Sesion programada = programada();

        assertThat(programada.seSolapaCon(
                ahora.plusHours(1).plusMinutes(30), BigDecimal.ONE)).isTrue();
        assertThat(programada.seSolapaCon(
                ahora.plusHours(2), BigDecimal.ONE)).isFalse();
    }

    @Test
    void participantesPuedenDisputarUnaSesionActiva() {
        Sesion disputada = reservada().disputar(aprendiz);

        assertThat(disputada.estado()).isEqualTo(Sesion.EstadoSesion.DISPUTADA);
        assertThatThrownBy(() -> completada().disputar(tutor))
                .isInstanceOf(SesionInvalidaException.class);
    }

    @Test
    void constructorRechazaInvariantesInvalidas() {
        assertThatThrownBy(() -> new Sesion(
                1L, oferta, tutor, ahora, null, Sesion.EstadoSesion.RESERVADA,
                null, null, null, 0, ahora
        )).isInstanceOf(SesionInvalidaException.class);

        assertThatThrownBy(() -> new Sesion(
                1L, oferta, aprendiz, ahora, null, Sesion.EstadoSesion.COMPLETADA,
                ahora, null, null, 0, ahora
        )).isInstanceOf(SesionInvalidaException.class);

        assertThatThrownBy(() -> new Sesion(
                1L, oferta, aprendiz, ahora, null, Sesion.EstadoSesion.NO_ASISTIO,
                null, null, null, 0, ahora
        )).isInstanceOf(SesionInvalidaException.class);
    }

    private Sesion programada() {
        return new Sesion(
                10L,
                oferta,
                null,
                ahora.plusHours(1),
                null,
                Sesion.EstadoSesion.PROGRAMADA,
                null,
                null,
                null,
                0,
                ahora
        );
    }

    private Sesion reservada() {
        return programada().reservar(aprendiz);
    }

    private Sesion enCurso() {
        return reservada().confirmarHandshake(aprendiz);
    }

    private Sesion completada() {
        return enCurso()
                .confirmarFin(tutor, ahora)
                .confirmarFin(aprendiz, ahora.plusMinutes(1));
    }

    private Persona persona(Long id) {
        Persona persona = new Persona();
        persona.setId(id);
        return persona;
    }
}
