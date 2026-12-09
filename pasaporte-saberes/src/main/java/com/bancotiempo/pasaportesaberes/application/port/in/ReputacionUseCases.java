package com.bancotiempo.pasaportesaberes.application.port.in;

import com.bancotiempo.pasaportesaberes.domain.model.Resena;

import java.math.BigDecimal;
import java.util.List;

public interface ReputacionUseCases {
    Resena calificarSesion(CalificarSesion solicitud);

    Reputacion obtenerReputacion(Long tutorId, Long habilidadId);

    /**
     * Sesiones que la persona ya calificó, en su rol de tutor o de aprendiz.
     */
    List<Long> listarSesionesCalificadas(Long personaId);

    record CalificarSesion(
            Long autorId,
            Long sesionId,
            short calificacion,
            String comentario
    ) {
    }

    record Reputacion(
            BigDecimal promedioPonderado,
            int aprendicesDistintos,
            long cantidadResenas
    ) {
    }
}
