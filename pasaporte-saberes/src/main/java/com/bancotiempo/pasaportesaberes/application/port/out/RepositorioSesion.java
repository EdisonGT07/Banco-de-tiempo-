package com.bancotiempo.pasaportesaberes.application.port.out;

import com.bancotiempo.pasaportesaberes.domain.model.Sesion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface RepositorioSesion {
    Optional<Sesion> buscarPorId(Long id);

    Optional<Sesion> bloquearPorId(Long id);

    List<Sesion> listarPorPersona(Long personaId);

    List<Sesion> listarSesionesDisponibles(OffsetDateTime ahora, Long personaId);

    List<Sesion> listarSesionesActivas(Long personaId, OffsetDateTime ahora);

    List<Long> listarPendientesConfirmacionVencidas(OffsetDateTime limite);

    List<Sesion> listarCompletadasPorTutor(Long tutorId);

    List<Sesion> listarDisponibilidadPrioritaria(OffsetDateTime ahora, Long personaId);

    List<OffsetDateTime> listarInasistenciasEnVentana(
            Long personaId,
            OffsetDateTime desde,
            OffsetDateTime hasta
    );

    Sesion guardar(Sesion sesion);
}
