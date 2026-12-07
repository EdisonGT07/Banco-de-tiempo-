package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.persistence;

import com.bancotiempo.pasaportesaberes.application.port.in.AgoraUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.AlmacenFotosPerfil;
import com.bancotiempo.pasaportesaberes.application.port.out.Reloj;
import com.bancotiempo.pasaportesaberes.domain.model.AvatarPerfil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsultasAgoraJpaTest {
    @Test
    void sugiereOfertasDeInteresesAunqueNoExistaCruceMutuo() {
        EntityManager entityManager = mock(EntityManager.class);
        Query consulta = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(consulta);
        when(consulta.setParameter(anyString(), any())).thenReturn(consulta);
        when(consulta.getResultList()).thenReturn(List.of(
                (Object) new Object[]{10L, 40L, 20L, 3L, false},
                (Object) new Object[]{10L, 41L, 21L, 4L, true}
        ));

        ConsultasAgoraJpa consultas = new ConsultasAgoraJpa(
                entityManager,
                mock(Reloj.class),
                mock(AlmacenFotosPerfil.class),
                new BigDecimal("4.50"),
                3
        );

        List<AgoraUseCases.SugerenciaEmparejamiento> sugerencias = consultas.sugerir(10L);

        assertEquals(2, sugerencias.size());
        assertFalse(sugerencias.getFirst().cruceMutuo());
        assertTrue(sugerencias.getLast().cruceMutuo());

        ArgumentCaptor<String> consultaSql = ArgumentCaptor.forClass(String.class);
        verify(entityManager).createNativeQuery(consultaSql.capture());
        String desdeFiltroDeOferta = consultaSql.getValue()
                .substring(consultaSql.getValue().indexOf("WHERE candidata.activa"));
        assertFalse(desdeFiltroDeOferta.contains("AND EXISTS"));
    }

    @Test
    void incluyeElAvatarYLaFotoFirmadaDelPerfilDelTutor() {
        EntityManager entityManager = mock(EntityManager.class);
        Query consulta = mock(Query.class);
        Reloj reloj = mock(Reloj.class);
        AlmacenFotosPerfil fotos = mock(AlmacenFotosPerfil.class);
        String rutaFoto = "perfiles/17/123e4567-e89b-12d3-a456-426614174000.jpg";
        String urlFirmada = "https://storage.example/foto?token=firmado";

        when(entityManager.createNativeQuery(anyString())).thenReturn(consulta);
        when(consulta.setParameter(anyString(), any())).thenReturn(consulta);
        when(consulta.setFirstResult(anyInt())).thenReturn(consulta);
        when(consulta.setMaxResults(anyInt())).thenReturn(consulta);
        when(consulta.getResultList()).thenReturn(List.of((Object) new Object[]{
                50L,
                17L,
                "Tutora",
                "Guitarra",
                "Clases de guitarra",
                new BigDecimal("1.50"),
                "VIRTUAL",
                null,
                new BigDecimal("4.80"),
                "Avanzado",
                "VALIDADA_POR_PARES",
                "MUJER",
                rutaFoto,
                3L,
        }));
        when(reloj.hoy()).thenReturn(LocalDate.of(2026, 12, 4));
        when(fotos.crearUrlFirmada(rutaFoto)).thenReturn(urlFirmada);

        ConsultasAgoraJpa consultas = new ConsultasAgoraJpa(
                entityManager,
                reloj,
                fotos,
                new BigDecimal("4.50"),
                3
        );

        AgoraUseCases.TarjetaOferta oferta = consultas.buscar(
                new AgoraUseCases.FiltrosBusqueda(
                        null, null, null, null, null, null, 0, 12
                )
        ).getFirst();

        assertEquals(AvatarPerfil.MUJER, oferta.avatarPerfil());
        assertEquals(urlFirmada, oferta.fotoPerfilUrl());
        assertEquals(3L, oferta.habilidadId());

        ArgumentCaptor<String> consultaSql = ArgumentCaptor.forClass(String.class);
        verify(entityManager).createNativeQuery(consultaSql.capture());
        assertTrue(consultaSql.getValue()
                .contains("u.avatar_perfil, u.foto_perfil_ruta, o.habilidad_id"));
    }
}
