package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.PasaporteUseCases;
import com.bancotiempo.pasaportesaberes.application.port.in.SesionesUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.*;
import com.bancotiempo.pasaportesaberes.domain.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class SesionesServicePoliticasTest {
    private final OffsetDateTime ahora =
            OffsetDateTime.parse("2026-11-24T10:00:00Z");
    private final Persona tutor = persona(11L, "Tutor");
    private final Persona aprendiz = persona(22L, "Aprendiz");
    private final Oferta oferta = oferta(new BigDecimal("1.50"));

    @Test
    void cancelaTardeLaReservaYPublicaElMismoEspacioConOrigenTrazable() {
        Sesion reservada = sesionReservada(ahora.plusHours(2));
        Billetera billetera = billeteraAprendiz(new BigDecimal("1.50"));
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioBilletera billeteras = mock(RepositorioBilletera.class);
        RepositorioTransaccion transacciones = mock(RepositorioTransaccion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        UnidadDeTrabajo unidad = unidadDeTrabajoDirecta();
        PoliticaTope politica = mock(PoliticaTope.class);
        SesionesService servicio = servicio(
                sesiones,
                billeteras,
                transacciones,
                usuarios,
                unidad,
                mock(RepositorioReporte.class),
                relojFijo(),
                politica
        );
        when(usuarios.buscarPorId(aprendiz.getId())).thenReturn(Optional.of(aprendiz));
        when(sesiones.bloquearPorId(90L)).thenReturn(Optional.of(reservada));
        when(sesiones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(billeteras.buscarPorPersona(aprendiz.getId())).thenReturn(Optional.of(billetera));
        when(billeteras.bloquearPorIds(anyList())).thenReturn(List.of(billetera));
        when(transacciones.buscarPorClaveIdempotencia(any()))
                .thenReturn(Optional.empty());
        when(transacciones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Sesion cancelada = servicio.cancelarInscripcion(aprendiz.getId(), 90L);

        assertThat(cancelada.estado()).isEqualTo(Sesion.EstadoSesion.CANCELADA);
        assertThat(cancelada.canceladaPorId()).isEqualTo(aprendiz.getId());
        assertThat(cancelada.cancelacionTardia()).isTrue();
        verify(sesiones, times(2)).guardar(any());
        verify(sesiones).guardar(argThat(espacio ->
                espacio.prioritaria()
                        && espacio.id() == null
                        && espacio.sesionOrigenId().equals(reservada.id())
                        && espacio.iniciaEn().equals(reservada.iniciaEn())
                        && espacio.oferta().tutor().getId().equals(tutor.getId())));
        assertThat(billetera.getSaldoDisponible())
                .isEqualByComparingTo("1.50");
        assertThat(billetera.getSaldoReservado())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void reportaInasistenciaDespuesDeQuinceMinutosDevuelveLaReservaYBloqueaATerceraFalta() {
        Sesion reservada = sesionReservada(ahora.minusMinutes(15));
        Billetera billetera = billeteraAprendiz(new BigDecimal("1.50"));
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioBilletera billeteras = mock(RepositorioBilletera.class);
        RepositorioTransaccion transacciones = mock(RepositorioTransaccion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        UnidadDeTrabajo unidad = unidadDeTrabajoDirecta();
        PoliticaTope politica = mock(PoliticaTope.class);
        SesionesService servicio = servicio(
                sesiones,
                billeteras,
                transacciones,
                usuarios,
                unidad,
                mock(RepositorioReporte.class),
                relojFijo(),
                politica
        );
        when(sesiones.bloquearPorId(90L)).thenReturn(Optional.of(reservada));
        when(sesiones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(sesiones.listarInasistenciasEnVentana(
                eq(aprendiz.getId()), any(), eq(ahora)))
                .thenReturn(List.of(ahora.minusDays(8), ahora.minusDays(2), ahora));
        when(usuarios.buscarPorId(tutor.getId())).thenReturn(Optional.of(tutor));
        when(usuarios.bloquearPersonaPorId(aprendiz.getId()))
                .thenReturn(Optional.of(aprendiz));
        when(billeteras.buscarPorPersona(aprendiz.getId())).thenReturn(Optional.of(billetera));
        when(billeteras.bloquearPorIds(anyList())).thenReturn(List.of(billetera));
        when(billeteras.guardar(billetera)).thenReturn(billetera);
        when(transacciones.buscarPorClaveIdempotencia(any()))
                .thenReturn(Optional.empty());
        when(transacciones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Sesion noAsistio = servicio.reportarInasistencia(
                tutor.getId(),
                reservada.id(),
                Sesion.Inasistente.APRENDIZ
        );

        assertThat(noAsistio.estado()).isEqualTo(Sesion.EstadoSesion.NO_ASISTIO);
        assertThat(noAsistio.inasistenciaReportadaEn()).isEqualTo(ahora);
        assertThat(billetera.getSaldoDisponible()).isEqualByComparingTo("1.50");
        assertThat(billetera.getSaldoReservado()).isEqualByComparingTo("0.00");
        assertThat(aprendiz.getBloqueadoHasta()).isEqualTo(ahora.plus(Duration.ofDays(7)));
        verify(usuarios).guardarPersona(aprendiz);
    }

    @Test
    void bloqueaLaGeneracionDelHandshakeAntesDeLaHoraAcordada() {
        Sesion reservada = sesionReservada(ahora.plusSeconds(1));
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        when(sesiones.bloquearPorId(reservada.id())).thenReturn(Optional.of(reservada));
        when(usuarios.buscarPorId(tutor.getId())).thenReturn(Optional.of(tutor));

        SesionesService servicio = servicio(
                sesiones,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                usuarios,
                unidadDeTrabajoDirecta(),
                mock(RepositorioReporte.class),
                relojFijo(),
                mock(PoliticaTope.class)
        );

        assertThatThrownBy(() -> servicio.iniciarHandshake(tutor.getId(), reservada.id()))
                .isInstanceOf(ErrorAplicacionException.class)
                .hasMessageContaining("hora acordada");
    }

    @Test
    void bloqueaLaConfirmacionDeAsistenciaAntesDeLaHoraAcordada() {
        Sesion reservada = sesionReservada(ahora.plusSeconds(1));
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        when(sesiones.bloquearPorId(reservada.id())).thenReturn(Optional.of(reservada));
        when(usuarios.buscarPorId(aprendiz.getId())).thenReturn(Optional.of(aprendiz));

        SesionesService servicio = servicio(
                sesiones,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                usuarios,
                unidadDeTrabajoDirecta(),
                mock(RepositorioReporte.class),
                relojFijo(),
                mock(PoliticaTope.class)
        );

        assertThatThrownBy(() -> servicio.confirmarHandshake(
                new SesionesUseCases.ConfirmarHandshake(
                        aprendiz.getId(),
                        reservada.id(),
                        "a".repeat(32),
                        null,
                        null,
                        null,
                        null,
                        null,
                        false
                )
        )).isInstanceOf(ErrorAplicacionException.class)
                .hasMessageContaining("hora acordada");
    }

    @Test
    void bloqueaLaConfirmacionDeFinAntesDeLaHoraAcordada() {
        Sesion enCurso = sesionReservada(ahora.plusSeconds(1)).confirmarHandshake(aprendiz);
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        when(sesiones.bloquearPorId(enCurso.id())).thenReturn(Optional.of(enCurso));
        when(usuarios.buscarPorId(tutor.getId())).thenReturn(Optional.of(tutor));

        SesionesService servicio = servicio(
                sesiones,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                usuarios,
                unidadDeTrabajoDirecta(),
                mock(RepositorioReporte.class),
                relojFijo(),
                mock(PoliticaTope.class)
        );

        assertThatThrownBy(() -> servicio.confirmarFinSesion(tutor.getId(), enCurso.id()))
                .isInstanceOf(ErrorAplicacionException.class)
                .hasMessageContaining("hora acordada");
    }

    @Test
    void soloElTutorPuedeGuardarElEnlaceMeetDeUnaSesionReservada() {
        Sesion reservada = sesionReservada(ahora.plusHours(1));
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        when(sesiones.bloquearPorId(reservada.id())).thenReturn(Optional.of(reservada));
        when(sesiones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(usuarios.buscarPorId(tutor.getId())).thenReturn(Optional.of(tutor));
        when(usuarios.buscarPorId(aprendiz.getId())).thenReturn(Optional.of(aprendiz));

        SesionesService servicio = servicio(
                sesiones,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                usuarios,
                unidadDeTrabajoDirecta(),
                mock(RepositorioReporte.class),
                relojFijo(),
                mock(PoliticaTope.class)
        );

        assertThatThrownBy(() -> servicio.guardarEnlaceMeet(
                aprendiz.getId(),
                reservada.id(),
                "https://meet.google.com/abc-defg-hij"
        )).isInstanceOf(ErrorAplicacionException.class);

        Sesion actualizada = servicio.guardarEnlaceMeet(
                tutor.getId(),
                reservada.id(),
                "https://meet.google.com/abc-defg-hij"
        );

        assertThat(actualizada.enlaceMeet())
                .isEqualTo("https://meet.google.com/abc-defg-hij");
    }

    @Test
    void ajusteAdministrativoLiquidaHorasAlDestinoYDevuelveElRestoConAuditoria() {
        Sesion disputada = sesionReservada(ahora.minusHours(1)).disputar(aprendiz);
        Reporte reporte = new Reporte(
                72L,
                disputada,
                aprendiz,
                null,
                "Se reportó una diferencia",
                Reporte.EstadoReporte.ABIERTO,
                ahora.minusMinutes(30)
        );
        Administrador administrador = new Administrador();
        administrador.setId(44L);
        Billetera billeteraAprendiz = billeteraAprendiz(new BigDecimal("1.50"));
        Billetera billeteraTutor = new Billetera(
                33L,
                Billetera.TipoBilletera.USUARIO,
                tutor,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                0
        );
        Billetera fondo = new Billetera(
                55L,
                Billetera.TipoBilletera.FONDO,
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                0
        );
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioBilletera billeteras = mock(RepositorioBilletera.class);
        RepositorioTransaccion transacciones = mock(RepositorioTransaccion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        RepositorioReporte reportes = mock(RepositorioReporte.class);
        PoliticaTope politica = mock(PoliticaTope.class);
        SesionesService servicio = servicio(
                sesiones,
                billeteras,
                transacciones,
                usuarios,
                unidadDeTrabajoDirecta(),
                reportes,
                relojFijo(),
                politica
        );
        when(reportes.buscarPorId(72L)).thenReturn(Optional.of(reporte));
        when(reportes.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(sesiones.bloquearPorId(disputada.id())).thenReturn(Optional.of(disputada));
        when(sesiones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(usuarios.buscarPorId(administrador.getId()))
                .thenReturn(Optional.of(administrador));
        when(billeteras.buscarPorPersona(aprendiz.getId()))
                .thenReturn(Optional.of(billeteraAprendiz));
        when(billeteras.buscarPorPersona(tutor.getId()))
                .thenReturn(Optional.of(billeteraTutor));
        when(billeteras.buscarSistema(Billetera.TipoBilletera.FONDO))
                .thenReturn(Optional.of(fondo));
        when(billeteras.bloquearPorIds(anyList())).thenAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            Map<Long, Billetera> billeterasPorId = Map.of(
                    billeteraAprendiz.getId(), billeteraAprendiz,
                    billeteraTutor.getId(), billeteraTutor,
                    fondo.getId(), fondo
            );
            return ids.stream().map(billeterasPorId::get).toList();
        });
        when(billeteras.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(transacciones.buscarPorClaveIdempotencia(any()))
                .thenReturn(Optional.empty());
        when(transacciones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(politica.maximoSaldoDisponible()).thenReturn(new BigDecimal("100.00"));

        Reporte resuelto = servicio.revisarReporte(
                new SesionesUseCases.RevisionReporte(
                        administrador.getId(),
                        reporte.id(),
                        Reporte.Resolucion.AJUSTAR_HORAS,
                        new BigDecimal("0.40"),
                        "Se reconoce parcialmente el tiempo dictado."
                )
        );

        assertThat(resuelto.estado()).isEqualTo(Reporte.EstadoReporte.RESUELTO);
        assertThat(resuelto.resolucion()).isEqualTo(Reporte.Resolucion.AJUSTAR_HORAS);
        assertThat(resuelto.motivoResolucion())
                .isEqualTo("Se reconoce parcialmente el tiempo dictado.");
        assertThat(resuelto.horasReconocidas()).isEqualByComparingTo("0.40");
        assertThat(resuelto.sesion().estado()).isEqualTo(Sesion.EstadoSesion.RESUELTA);
        assertThat(billeteraAprendiz.getSaldoDisponible())
                .isEqualByComparingTo("1.10");
        assertThat(billeteraAprendiz.getSaldoReservado())
                .isEqualByComparingTo("0.00");
        assertThat(billeteraTutor.getSaldoDisponible())
                .isEqualByComparingTo("0.40");
        verify(transacciones, times(2)).guardar(argThat(transaccion ->
                transaccion.reporteId().equals(reporte.id())
                        && transaccion.administradorId().equals(administrador.getId())
                        && transaccion.motivoAuditoria().equals(
                        "Se reconoce parcialmente el tiempo dictado.")));
    }

    @Test
    void renuevaHandshakeExpiradoReutilizandoLaEvidenciaExistente() {
        Sesion reservada = sesionReservada(ahora.minusMinutes(1));
        Evidencia expirada = new Evidencia(
                81L,
                reservada,
                "a".repeat(64),
                "b".repeat(64),
                ahora.minusMinutes(1),
                null,
                (short) 0,
                null,
                null,
                null,
                ahora.minusMinutes(31)
        );
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        RepositorioEvidencia evidencias = mock(RepositorioEvidencia.class);
        GeneradorToken generador = mock(GeneradorToken.class);
        when(sesiones.bloquearPorId(reservada.id())).thenReturn(Optional.of(reservada));
        when(usuarios.buscarPorId(tutor.getId())).thenReturn(Optional.of(tutor));
        when(evidencias.buscarPorSesion(reservada.id())).thenReturn(Optional.of(expirada));
        when(evidencias.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(generador.generarTokenSesion()).thenReturn("c".repeat(32));
        when(generador.generarCodigoCorto()).thenReturn("123456");

        SesionesService servicio = new SesionesService(
                usuarios,
                mock(RepositorioOferta.class),
                sesiones,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                evidencias,
                mock(RepositorioReporte.class),
                generador,
                mock(AlmacenEvidencias.class),
                mock(PoliticaTope.class),
                mock(NotificadorTope.class),
                unidadDeTrabajoDirecta(),
                relojFijo(),
                mock(PasaporteUseCases.class),
                Duration.ofMinutes(30)
        );

        SesionesUseCases.Handshake handshake =
                servicio.iniciarHandshake(tutor.getId(), reservada.id());

        assertThat(handshake.token()).isEqualTo("c".repeat(32));
        assertThat(handshake.codigoCorto()).isEqualTo("123456");
        assertThat(handshake.evidencia().id()).isEqualTo(expirada.id());
        verify(evidencias).guardar(argThat(evidencia ->
                evidencia.id().equals(expirada.id())
                        && evidencia.intentosFallidos() == 0
                        && evidencia.expiraEn().equals(ahora.plusMinutes(30))));
    }

    @Test
    void alCumplir24HorasMueveLaSesionARevisionYGeneraReporteAutomatico() {
        Sesion pendiente = new Sesion(
                90L,
                oferta,
                aprendiz,
                ahora.minusHours(25),
                "Enlace",
                Sesion.EstadoSesion.PENDIENTE_CONFIRMACION,
                ahora.minusHours(24),
                null,
                null,
                1,
                ahora.minusDays(2)
        );
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        RepositorioReporte reportes = mock(RepositorioReporte.class);
        when(sesiones.listarPendientesConfirmacionVencidas(ahora.minusHours(24)))
                .thenReturn(List.of(pendiente.id()));
        when(sesiones.bloquearPorId(pendiente.id())).thenReturn(Optional.of(pendiente));
        when(sesiones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(reportes.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SesionesService servicio = servicio(
                sesiones,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                mock(RepositorioUsuario.class),
                unidadDeTrabajoDirecta(),
                reportes,
                relojFijo(),
                mock(PoliticaTope.class)
        );

        assertThat(servicio.expirarConfirmacionesVencidas()).isEqualTo(1);
        verify(sesiones).guardar(argThat(sesion ->
                sesion.estado() == Sesion.EstadoSesion.DISPUTADA
                        && sesion.estadoPrevioDisputa() == Sesion.EstadoSesion.EXPIRADA));
        verify(reportes).guardar(argThat(reporte ->
                reporte.automatico()
                        && reporte.autor() == null
                        && reporte.estado() == Reporte.EstadoReporte.ABIERTO
                        && reporte.sesion().estado() == Sesion.EstadoSesion.DISPUTADA));
    }

    private SesionesService servicio(
            RepositorioSesion sesiones,
            RepositorioBilletera billeteras,
            RepositorioTransaccion transacciones,
            RepositorioUsuario usuarios,
            UnidadDeTrabajo unidad,
            RepositorioReporte reportes,
            Reloj reloj,
            PoliticaTope politica
    ) {
        return new SesionesService(
                usuarios,
                mock(RepositorioOferta.class),
                sesiones,
                billeteras,
                transacciones,
                mock(RepositorioEvidencia.class),
                reportes,
                mock(GeneradorToken.class),
                mock(AlmacenEvidencias.class),
                politica,
                mock(NotificadorTope.class),
                unidad,
                reloj,
                mock(PasaporteUseCases.class),
                Duration.ofMinutes(30)
        );
    }

    private UnidadDeTrabajo unidadDeTrabajoDirecta() {
        UnidadDeTrabajo unidad = mock(UnidadDeTrabajo.class);
        doAnswer(invocation ->
                ((Supplier<?>) invocation.getArgument(0)).get())
                .when(unidad).ejecutar(any());
        return unidad;
    }

    private Reloj relojFijo() {
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(ahora);
        return reloj;
    }

    private Sesion sesionReservada(OffsetDateTime iniciaEn) {
        return new Sesion(
                90L,
                oferta,
                aprendiz,
                iniciaEn,
                "Enlace",
                Sesion.EstadoSesion.RESERVADA,
                null,
                null,
                null,
                0,
                ahora.minusDays(1)
        );
    }

    private Billetera billeteraAprendiz(BigDecimal horasReservadas) {
        return new Billetera(
                22L,
                Billetera.TipoBilletera.USUARIO,
                aprendiz,
                BigDecimal.ZERO,
                horasReservadas,
                0
        );
    }

    private Oferta oferta(BigDecimal duracion) {
        return new Oferta(
                17L,
                tutor,
                new Habilidad(1L, "Guitarra", "Arte"),
                "Clase de guitarra",
                duracion,
                Oferta.Modalidad.VIRTUAL,
                null,
                Oferta.DestinoHoras.BILLETERA_PROPIA,
                null,
                true,
                ahora.minusDays(1)
        );
    }

    private static Persona persona(Long id, String nombre) {
        Persona persona = new Persona();
        persona.setId(id);
        persona.setNombre(nombre);
        return persona;
    }
}
