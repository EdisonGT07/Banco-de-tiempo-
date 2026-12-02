package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.CatalogoUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.*;
import com.bancotiempo.pasaportesaberes.domain.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CatalogoServiceTest {
    private final OffsetDateTime ahora = OffsetDateTime.parse("2026-11-24T10:00:00Z");
    private final Persona tutor = persona(11L);
    private final Oferta oferta = new Oferta(
            17L,
            tutor,
            new Habilidad(1L, "Guitarra", "Arte"),
            "Clase de guitarra",
            BigDecimal.ONE,
            Oferta.Modalidad.VIRTUAL,
            null,
            Oferta.DestinoHoras.BILLETERA_PROPIA,
            null,
            true,
            ahora.minusDays(1)
    );

    @Test
    void noRegistraUnaHabilidadConNombreDuplicadoIgnorandoMayusculas() {
        RepositorioHabilidad habilidades = mock(RepositorioHabilidad.class);
        CatalogoService servicio = servicio(
                mock(RepositorioUsuario.class),
                habilidades,
                mock(RepositorioOferta.class),
                mock(RepositorioSesion.class)
        );
        when(habilidades.existePorNombreIgnorandoMayusculas("Java"))
                .thenReturn(true);

        assertThatThrownBy(() -> servicio.registrarHabilidad(
                new CatalogoUseCases.NuevaHabilidad(" Java ", " Programación ")
        )).isInstanceOf(ErrorAplicacionException.class);
        verify(habilidades, never()).guardar(any());
    }

    @Test
    void noProgramaUnaSesionQueSeCruzaConLaAgendaDelTutor() {
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        RepositorioOferta ofertas = mock(RepositorioOferta.class);
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        Sesion existente = new Sesion(
                90L,
                oferta,
                null,
                ahora.plusHours(2),
                null,
                Sesion.EstadoSesion.PROGRAMADA,
                null,
                null,
                null,
                0,
                ahora.minusDays(1)
        );
        when(usuarios.bloquearPersonaPorId(tutor.getId()))
                .thenReturn(Optional.of(tutor));
        when(ofertas.buscarPorId(oferta.id())).thenReturn(Optional.of(oferta));
        when(sesiones.listarPorPersona(tutor.getId())).thenReturn(List.of(existente));
        CatalogoService servicio = servicio(usuarios, mock(RepositorioHabilidad.class),
                ofertas, sesiones);

        assertThatThrownBy(() -> servicio.crearSesion(new CatalogoUseCases.CrearSesion(
                tutor.getId(),
                oferta.id(),
                ahora.plusHours(2).plusMinutes(30),
                null
        ))).isInstanceOf(ErrorAplicacionException.class);
        verify(sesiones, never()).guardar(any());
    }

    @Test
    void creaSolicitudDeTutoriaSinReservarHorasNiHorario() {
        RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
        RepositorioOferta ofertas = mock(RepositorioOferta.class);
        RepositorioSesion sesiones = mock(RepositorioSesion.class);
        Persona aprendiz = persona(12L);
        when(usuarios.bloquearPersonaPorId(aprendiz.getId()))
                .thenReturn(Optional.of(aprendiz));
        when(ofertas.buscarPorId(oferta.id())).thenReturn(Optional.of(oferta));
        when(sesiones.listarPorPersona(aprendiz.getId())).thenReturn(List.of());
        when(sesiones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CatalogoService servicio = servicio(
                usuarios,
                mock(RepositorioHabilidad.class),
                ofertas,
                sesiones
        );

        Sesion solicitud = servicio.solicitarTutoria(
                new CatalogoUseCases.SolicitarTutoria(aprendiz.getId(), oferta.id())
        );

        assertThat(solicitud.estado()).isEqualTo(Sesion.EstadoSesion.SOLICITADA);
        assertThat(solicitud.aprendiz()).isSameAs(aprendiz);
        assertThat(solicitud.iniciaEn()).isNull();
        verify(sesiones).guardar(any(Sesion.class));
    }

    private CatalogoService servicio(
            RepositorioUsuario usuarios,
            RepositorioHabilidad habilidades,
            RepositorioOferta ofertas,
            RepositorioSesion sesiones
    ) {
        UnidadDeTrabajo unidad = mock(UnidadDeTrabajo.class);
        doAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get())
                .when(unidad).ejecutar(any());
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(ahora);
        return new CatalogoService(
                usuarios,
                habilidades,
                ofertas,
                sesiones,
                mock(RepositorioQuererAprender.class),
                unidad,
                reloj
        );
    }

    private static Persona persona(Long id) {
        Persona persona = new Persona();
        persona.setId(id);
        return persona;
    }
}
