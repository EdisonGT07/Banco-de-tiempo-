package com.bancotiempo.pasaportesaberes.domain.model;

import com.bancotiempo.pasaportesaberes.domain.exception.ReporteInvalidoException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Reporte(
    Long id,
    Sesion sesion,
    Persona autor,
    Administrador revisor,
    String motivo,
    EstadoReporte estado,
    OffsetDateTime creadoEn,
    Resolucion resolucion,
    String motivoResolucion,
    BigDecimal horasReconocidas,
    OffsetDateTime resueltoEn,
    boolean automatico
) {
    public enum EstadoReporte {
        ABIERTO,
        EN_REVISION,
        RESUELTO,
        DESCARTADO
    }

    public enum Resolucion {
        COMPLETAR,
        CANCELAR_LIBERAR,
        AJUSTAR_HORAS,
        DESCARTAR_REANUDAR
    }

    public Reporte(
            Long id,
            Sesion sesion,
            Persona autor,
            Administrador revisor,
            String motivo,
            EstadoReporte estado,
            OffsetDateTime creadoEn
    ) {
        this(
                id,
                sesion,
                autor,
                revisor,
                motivo,
                estado,
                creadoEn,
                null,
                null,
                null,
                null,
                false
        );
    }

    public Reporte(
            Long id,
            Sesion sesion,
            Persona autor,
            Administrador revisor,
            String motivo,
            EstadoReporte estado,
            OffsetDateTime creadoEn,
            Resolucion resolucion,
            String motivoResolucion,
            BigDecimal horasReconocidas,
            OffsetDateTime resueltoEn
    ) {
        this(
                id,
                sesion,
                autor,
                revisor,
                motivo,
                estado,
                creadoEn,
                resolucion,
                motivoResolucion,
                horasReconocidas,
                resueltoEn,
                false
        );
    }

    public static Reporte porVencimiento(
            Sesion sesion,
            String motivo,
            OffsetDateTime creadoEn
    ) {
        return new Reporte(
                null,
                sesion,
                null,
                null,
                motivo,
                EstadoReporte.ABIERTO,
                creadoEn,
                null,
                null,
                null,
                null,
                true
        );
    }

    public Reporte {
        if (sesion == null || motivo == null || motivo.isBlank()
                || estado == null || creadoEn == null) {
            throw new ReporteInvalidoException(
                    "La sesión, motivo, estado y fecha son obligatorios");
        }
        if ((automatico && autor != null) || (!automatico && autor == null)) {
            throw new ReporteInvalidoException(
                    "Solo un reporte automático puede carecer de autor participante");
        }
        if ((estado == EstadoReporte.ABIERTO || estado == EstadoReporte.EN_REVISION)
                && sesion.estado() != Sesion.EstadoSesion.DISPUTADA) {
            throw new ReporteInvalidoException(
                    "Un reporte abierto requiere una sesión DISPUTADA");
        }
        if (autor != null && !esParticipante(autor, sesion)) {
            throw new ReporteInvalidoException(
                    "El autor del reporte debe participar en la sesión");
        }
        if (estado == EstadoReporte.ABIERTO && revisor != null) {
            throw new ReporteInvalidoException("Un reporte ABIERTO aún no tiene revisor");
        }
        if (estado != EstadoReporte.ABIERTO && revisor == null) {
            throw new ReporteInvalidoException(
                    "Un reporte revisado debe tener un administrador revisor");
        }
        boolean tieneDatosResolucion = resolucion != null || motivoResolucion != null
                || horasReconocidas != null || resueltoEn != null;
        if (tieneDatosResolucion && (resolucion == null || motivoResolucion == null
                || motivoResolucion.isBlank() || resueltoEn == null)) {
            throw new ReporteInvalidoException(
                    "La resolución debe guardar decisión, motivo y fecha");
        }
        if (resolucion == Resolucion.AJUSTAR_HORAS && horasReconocidas == null) {
            throw new ReporteInvalidoException(
                    "El ajuste debe guardar las horas reconocidas");
        }
        if (resolucion != Resolucion.AJUSTAR_HORAS && horasReconocidas != null) {
            throw new ReporteInvalidoException(
                    "Solo un ajuste parcial puede guardar horas reconocidas");
        }
        if (resolucion != null) {
            boolean estadoFinalCoherente = switch (resolucion) {
                case COMPLETAR -> estado == EstadoReporte.RESUELTO
                        && sesion.estado() == Sesion.EstadoSesion.COMPLETADA;
                case CANCELAR_LIBERAR -> estado == EstadoReporte.RESUELTO
                        && sesion.estado() == Sesion.EstadoSesion.CANCELADA;
                case AJUSTAR_HORAS -> estado == EstadoReporte.RESUELTO
                        && sesion.estado() == Sesion.EstadoSesion.RESUELTA;
                case DESCARTAR_REANUDAR -> estado == EstadoReporte.DESCARTADO
                        && sesion.estado() != Sesion.EstadoSesion.DISPUTADA;
            };
            if (!estadoFinalCoherente) {
                throw new ReporteInvalidoException(
                        "El cierre del reporte no coincide con el estado final de la sesión");
            }
        }
    }

    public Reporte iniciarRevision(Administrador administrador) {
        if (estado != EstadoReporte.ABIERTO) {
            throw new ReporteInvalidoException(
                    "Solo un reporte ABIERTO puede pasar a EN_REVISION");
        }
        if (administrador == null) {
            throw new ReporteInvalidoException("El administrador revisor es obligatorio");
        }
        return nuevo(
                sesion,
                administrador,
                EstadoReporte.EN_REVISION,
                null,
                null,
                null,
                null
        );
    }

    public Reporte resolver(
            Administrador administrador,
            Resolucion decision,
            BigDecimal horas,
            String razon,
            OffsetDateTime fechaResolucion,
            Sesion sesionFinal
    ) {
        validarRevisor(administrador);
        if (decision == null || decision == Resolucion.DESCARTAR_REANUDAR) {
            throw new ReporteInvalidoException(
                    "Debe elegirse una decisión válida para resolver el reporte");
        }
        validarRazonYFecha(razon, fechaResolucion);
        if (decision == Resolucion.AJUSTAR_HORAS) {
            validarHorasReconocidas(horas);
        } else if (horas != null) {
            throw new ReporteInvalidoException(
                    "Las horas reconocidas solo aplican a un ajuste parcial");
        }
        validarSesionFinal(sesionFinal);
        return nuevo(
                sesionFinal,
                revisor,
                EstadoReporte.RESUELTO,
                decision,
                razon,
                horas,
                fechaResolucion
        );
    }

    public Reporte descartar(
            Administrador administrador,
            String razon,
            OffsetDateTime fechaResolucion,
            Sesion sesionReanudada
    ) {
        validarRevisor(administrador);
        validarRazonYFecha(razon, fechaResolucion);
        validarSesionFinal(sesionReanudada);
        return nuevo(
                sesionReanudada,
                revisor,
                EstadoReporte.DESCARTADO,
                Resolucion.DESCARTAR_REANUDAR,
                razon,
                null,
                fechaResolucion
        );
    }

    private void validarSesionFinal(Sesion sesionFinal) {
        if (sesionFinal == null || !java.util.Objects.equals(sesion.id(), sesionFinal.id())
                || sesionFinal.estado() == Sesion.EstadoSesion.DISPUTADA) {
            throw new ReporteInvalidoException(
                    "La sesión final debe ser la misma y haber salido de DISPUTADA");
        }
    }

    private void validarRevisor(Administrador administrador) {
        if (estado != EstadoReporte.EN_REVISION) {
            throw new ReporteInvalidoException(
                    "Solo un reporte EN_REVISION puede resolverse o descartarse");
        }
        if (!mismoAdministrador(revisor, administrador)) {
            throw new ReporteInvalidoException(
                    "Solo el administrador asignado puede cerrar el reporte");
        }
    }

    private void validarHorasReconocidas(BigDecimal horas) {
        if (horas == null || horas.signum() < 0
                || horas.compareTo(sesion.oferta().duracionHoras()) > 0) {
            throw new ReporteInvalidoException(
                    "Las horas reconocidas deben estar entre cero y la duración de la sesión");
        }
        try {
            horas.setScale(2, java.math.RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ReporteInvalidoException(
                    "Las horas reconocidas deben tener máximo dos decimales");
        }
    }

    private static void validarRazonYFecha(String razon, OffsetDateTime fecha) {
        if (razon == null || razon.isBlank()) {
            throw new ReporteInvalidoException(
                    "El motivo de resolución administrativa es obligatorio");
        }
        if (fecha == null) {
            throw new ReporteInvalidoException(
                    "La fecha de resolución administrativa es obligatoria");
        }
    }

    private Reporte nuevo(
            Sesion nuevaSesion,
            Administrador nuevoRevisor,
            EstadoReporte nuevoEstado,
            Resolucion nuevaResolucion,
            String nuevoMotivoResolucion,
            BigDecimal nuevasHorasReconocidas,
            OffsetDateTime nuevaFechaResolucion
    ) {
        return new Reporte(
                id,
                nuevaSesion,
                autor,
                nuevoRevisor,
                motivo,
                nuevoEstado,
                creadoEn,
                nuevaResolucion,
                nuevoMotivoResolucion,
                nuevasHorasReconocidas,
                nuevaFechaResolucion,
                automatico
        );
    }

    private static boolean esParticipante(Persona persona, Sesion sesion) {
        return mismaPersona(persona, sesion.oferta().tutor())
                || mismaPersona(persona, sesion.aprendiz());
    }

    private static boolean mismaPersona(Persona primera, Persona segunda) {
        if (primera == null || segunda == null) {
            return false;
        }
        if (primera == segunda) {
            return true;
        }
        return primera.getId() != null && primera.getId().equals(segunda.getId());
    }

    private static boolean mismoAdministrador(
            Administrador primero,
            Administrador segundo
    ) {
        if (primero == null || segundo == null) {
            return false;
        }
        if (primero == segundo) {
            return true;
        }
        return primero.getId() != null && primero.getId().equals(segundo.getId());
    }
}
