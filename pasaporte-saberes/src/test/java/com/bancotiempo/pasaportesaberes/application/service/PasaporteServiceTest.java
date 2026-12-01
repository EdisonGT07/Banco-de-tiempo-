package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.port.out.*;
import com.bancotiempo.pasaportesaberes.domain.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class PasaporteServiceTest {
    @Test
    void acreditaSoloLasHorasReconocidasEnUnaResolucionParcial() {
        OffsetDateTime ahora = OffsetDateTime.parse("2026-11-24T10:00:00Z");
        Persona tutor = persona(11L, "Tutor");
        Persona aprendiz = persona(22L, "Aprendiz");
        Habilidad habilidad = new Habilidad(1L, "Guitarra", "Arte");
        Oferta oferta = new Oferta(
                17L,
                tutor,
                habilidad,
                "Clase de guitarra",
                new BigDecimal("1.50"),
                Oferta.Modalidad.VIRTUAL,
                null,
                Oferta.DestinoHoras.BILLETERA_PROPIA,
                null,
                true,
                ahora.minusDays(1)
        );
        Sesion sesion = new Sesion(
                90L,
                oferta,
                aprendiz,
                ahora.minusHours(1),
                "Enlace",
                Sesion.EstadoSesion.RESERVADA,
                null,
                null,
                null,
                0,
                ahora.minusDays(1)
        ).disputar(aprendiz).resolverParcialmente(44L);

        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        RepositorioCredencial credenciales = mock(RepositorioCredencial.class);
        RepositorioRango rangos = mock(RepositorioRango.class);
        RepositorioResena resenas = mock(RepositorioResena.class);
        ConsultasPasaporte consultas = mock(ConsultasPasaporte.class);
        GeneradorCodigoVerificacion codigos = mock(GeneradorCodigoVerificacion.class);
        FirmadorCredenciales firmador = mock(FirmadorCredenciales.class);
        Reloj reloj = mock(Reloj.class);
        UnidadDeTrabajo unidad = mock(UnidadDeTrabajo.class);
        PasaporteService servicio = new PasaporteService(
                usuarios,
                credenciales,
                mock(RepositorioAval.class),
                rangos,
                resenas,
                consultas,
                codigos,
                firmador,
                mock(VerificadorCredenciales.class),
                mock(GeneradorCertificadoPdf.class),
                unidad,
                reloj,
                new BigDecimal("3.00"),
                3
        );

        when(usuarios.buscarPorId(tutor.getId())).thenReturn(Optional.of(tutor));
        when(usuarios.buscarPorId(aprendiz.getId())).thenReturn(Optional.of(aprendiz));
        when(consultas.obtenerEstadisticas(anyLong(), any()))
                .thenReturn(new ConsultasPasaporte.Estadisticas(
                        BigDecimal.ZERO, null, 0, 0, BigDecimal.ZERO));
        when(rangos.listarPorEscala(any())).thenReturn(List.of());
        when(credenciales.buscarPorPersonaYHabilidad(tutor.getId(), habilidad.id()))
                .thenReturn(Optional.empty());
        when(credenciales.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(resenas.listarRecibidasPorTutor(tutor.getId())).thenReturn(List.of());
        when(codigos.generar()).thenReturn("CODIGO-VERIFICACION");
        when(firmador.firmar(any(), any(), any(), any(), any(), any())).thenReturn("firma");
        when(reloj.ahora()).thenReturn(ahora);
        doAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get())
                .when(unidad).ejecutar(any());

        servicio.actualizarCredencialPorResolucion(sesion, new BigDecimal("0.40"));

        verify(credenciales).guardar(argThat(credencial ->
                credencial.horasEnsenadas().compareTo(new BigDecimal("0.40")) == 0));
        verify(consultas).obtenerEstadisticas(
                tutor.getId(), Rango.EscalaRango.ENSENANZA);
        verify(consultas).obtenerEstadisticas(
                aprendiz.getId(), Rango.EscalaRango.APRENDIZAJE);
    }

    private static Persona persona(Long id, String nombre) {
        Persona persona = new Persona();
        persona.setId(id);
        persona.setNombre(nombre);
        return persona;
    }
}
