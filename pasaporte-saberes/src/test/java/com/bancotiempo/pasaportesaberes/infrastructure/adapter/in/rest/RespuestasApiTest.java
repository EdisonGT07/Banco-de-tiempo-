package com.bancotiempo.pasaportesaberes.infrastructure.adapter.in.rest;

import com.bancotiempo.pasaportesaberes.domain.model.Habilidad;
import com.bancotiempo.pasaportesaberes.domain.model.Oferta;
import com.bancotiempo.pasaportesaberes.domain.model.Persona;
import com.bancotiempo.pasaportesaberes.domain.model.Reporte;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class RespuestasApiTest {
    @Test
    void convierteReportesAutomaticosConAutorNulo() {
        OffsetDateTime ahora = OffsetDateTime.parse("2026-11-24T10:00:00Z");
        Persona tutor = persona(11L);
        Persona aprendiz = persona(22L);
        Oferta oferta = new Oferta(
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
        Sesion disputada = new Sesion(
                90L,
                oferta,
                aprendiz,
                ahora.plusHours(1),
                null,
                Sesion.EstadoSesion.RESERVADA,
                null,
                null,
                null,
                0,
                ahora
        ).disputar(aprendiz);
        Reporte reporte = Reporte.porVencimiento(
                disputada,
                "Venció el plazo de confirmación.",
                ahora
        );

        RespuestasApi.ReporteResponse respuesta = RespuestasApi.reporte(reporte);

        assertThat(respuesta.autorId()).isNull();
        assertThat(respuesta.automatico()).isTrue();
    }

    private static Persona persona(Long id) {
        Persona persona = new Persona();
        persona.setId(id);
        return persona;
    }
}
