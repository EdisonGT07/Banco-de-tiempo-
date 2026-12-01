package com.bancotiempo.pasaportesaberes.infrastructure.adapter.in.scheduling;

import com.bancotiempo.pasaportesaberes.application.port.in.SesionesUseCases;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiracionSesionesScheduler {
    private static final Logger LOGGER =
            LoggerFactory.getLogger(ExpiracionSesionesScheduler.class);

    private final SesionesUseCases sesiones;

    public ExpiracionSesionesScheduler(SesionesUseCases sesiones) {
        this.sesiones = sesiones;
    }

    @Scheduled(fixedDelay = 60_000L, initialDelay = 60_000L)
    public void expirarConfirmacionesVencidas() {
        int revisadas = sesiones.expirarConfirmacionesVencidas();
        if (revisadas > 0) {
            LOGGER.info(
                    "Se enviaron {} sesiones vencidas a revisión administrativa",
                    revisadas
            );
        }
    }
}
