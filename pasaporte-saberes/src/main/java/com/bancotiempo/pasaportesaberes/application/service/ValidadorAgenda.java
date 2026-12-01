package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

final class ValidadorAgenda {
    private ValidadorAgenda() {
    }

    static void validarSinCruce(
            List<Sesion> existentes,
            Long sesionExcluidaId,
            OffsetDateTime iniciaEn,
            BigDecimal duracionHoras
    ) {
        boolean hayCruce = existentes.stream()
                .filter(Sesion::ocupaAgenda)
                .filter(sesion -> !Objects.equals(sesion.id(), sesionExcluidaId))
                .anyMatch(sesion -> sesion.seSolapaCon(iniciaEn, duracionHoras));
        if (hayCruce) {
            throw new ErrorAplicacionException(
                    ErrorAplicacionException.Codigo.CONFLICTO,
                    "El horario se cruza con otra sesión de la agenda"
            );
        }
    }
}
