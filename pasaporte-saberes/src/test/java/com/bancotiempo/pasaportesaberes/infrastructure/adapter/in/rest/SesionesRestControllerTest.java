package com.bancotiempo.pasaportesaberes.infrastructure.adapter.in.rest;

import com.bancotiempo.pasaportesaberes.application.port.in.SesionesUseCases;
import com.bancotiempo.pasaportesaberes.infrastructure.config.ConfiguracionSeguridad;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(SesionesRestController.class)
@Import({ConfiguracionSeguridad.class, RestExceptionHandler.class})
@TestPropertySource(properties = {
        "security.jwt.secret-base64=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "security.jwt.access-token-ttl=PT15M"
})
class SesionesRestControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SesionesUseCases sesiones;

    @Test
    void respondeConListaVaciaSiNoHayClasesCompletadas() throws Exception {
        when(sesiones.consultarHistorial(42L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/sesiones/me/historial")
                        .with(jwt().jwt(token -> token.subject("42"))))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(sesiones).consultarHistorial(42L);
    }

    @Test
    void consultaElHistorialDeLaIdentidadAutenticada() throws Exception {
        when(sesiones.consultarHistorial(42L)).thenReturn(List.of(
                new SesionesUseCases.HistorialSesion(
                        9L,
                        "Guitarra",
                        "Lucía",
                        SesionesUseCases.RolParticipacion.APRENDIZ,
                        new BigDecimal("1.50"),
                        OffsetDateTime.parse("2026-05-01T15:00:00Z")
                )
        ));

        mockMvc.perform(get("/api/v1/sesiones/me/historial")
                        .with(jwt().jwt(token -> token.subject("42"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sesionId").value(9))
                .andExpect(jsonPath("$[0].habilidad").value("Guitarra"))
                .andExpect(jsonPath("$[0].nombreParticipante").value("Lucía"))
                .andExpect(jsonPath("$[0].rol").value("APRENDIZ"))
                .andExpect(jsonPath("$[0].duracionHoras").value(1.5));

        verify(sesiones).consultarHistorial(42L);
    }

    @Test
    void rechazaElHistorialSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/v1/sesiones/me/historial"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(sesiones);
    }
}
