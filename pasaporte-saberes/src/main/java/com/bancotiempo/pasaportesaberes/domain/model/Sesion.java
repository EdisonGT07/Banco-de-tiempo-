package com.bancotiempo.pasaportesaberes.domain.model;

import com.bancotiempo.pasaportesaberes.domain.exception.SesionInvalidaException;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.OffsetDateTime;

public record Sesion(
    Long id,
    Oferta oferta,
    Persona aprendiz,
    OffsetDateTime iniciaEn,
    String lugarOEnlace,
    EstadoSesion estado,
    OffsetDateTime finConfirmacionTutor,
    OffsetDateTime finConfirmacionAprendiz,
    Inasistente inasistente,
    long version,
    OffsetDateTime creadaEn,
    OffsetDateTime canceladaEn,
    Long canceladaPorId,
    OffsetDateTime inasistenciaReportadaEn,
    EstadoSesion estadoPrevioDisputa,
    boolean prioritaria,
    Long sesionOrigenId,
    Long resueltoPorAdminId,
    String enlaceMeet
) {
    public enum EstadoSesion {
        SOLICITADA,
        HORARIO_PROPUESTO,
        PROGRAMADA,
        RESERVADA,
        EN_CURSO,
        PENDIENTE_CONFIRMACION,
        COMPLETADA,
        CANCELADA,
        NO_ASISTIO,
        EXPIRADA,
        DISPUTADA,
        RESUELTA
    }

    public enum Inasistente {
        TUTOR,
        APRENDIZ
    }

    public Sesion(
            Long id,
            Oferta oferta,
            Persona aprendiz,
            OffsetDateTime iniciaEn,
            String lugarOEnlace,
            EstadoSesion estado,
            OffsetDateTime finConfirmacionTutor,
            OffsetDateTime finConfirmacionAprendiz,
            Inasistente inasistente,
            long version,
            OffsetDateTime creadaEn
    ) {
        this(
                id,
                oferta,
                aprendiz,
                iniciaEn,
                lugarOEnlace,
                estado,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                inasistente,
                version,
                creadaEn,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                null
        );
    }

    public Sesion(
            Long id,
            Oferta oferta,
            Persona aprendiz,
            OffsetDateTime iniciaEn,
            String lugarOEnlace,
            EstadoSesion estado,
            OffsetDateTime finConfirmacionTutor,
            OffsetDateTime finConfirmacionAprendiz,
            Inasistente inasistente,
            long version,
            OffsetDateTime creadaEn,
            OffsetDateTime canceladaEn,
            Long canceladaPorId,
            OffsetDateTime inasistenciaReportadaEn,
            EstadoSesion estadoPrevioDisputa,
            boolean prioritaria,
            Long sesionOrigenId,
            Long resueltoPorAdminId
    ) {
        this(
                id,
                oferta,
                aprendiz,
                iniciaEn,
                lugarOEnlace,
                estado,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                inasistente,
                version,
                creadaEn,
                canceladaEn,
                canceladaPorId,
                inasistenciaReportadaEn,
                estadoPrevioDisputa,
                prioritaria,
                sesionOrigenId,
                resueltoPorAdminId,
                null
        );
    }

    public Sesion {
        if (oferta == null || oferta.tutor() == null) {
            throw new SesionInvalidaException("La sesión debe tener una oferta con tutor");
        }
        if (creadaEn == null || estado == null) {
            throw new SesionInvalidaException(
                    "La fecha de creación y el estado son obligatorios");
        }
        if ((iniciaEn == null && estado != EstadoSesion.SOLICITADA
                && estado != EstadoSesion.CANCELADA)
                || (estado == EstadoSesion.SOLICITADA && iniciaEn != null)) {
            throw new SesionInvalidaException(
                    "Solo una solicitud sin horario o cancelada antes de proponerlo "
                            + "puede carecer de fecha de inicio");
        }
        if (estado == EstadoSesion.SOLICITADA && lugarOEnlace != null) {
            throw new SesionInvalidaException(
                    "Una solicitud sin horario no puede tener lugar o enlace");
        }
        if (aprendiz != null && mismaPersona(aprendiz, oferta.tutor())) {
            throw new SesionInvalidaException("El tutor no puede ser el aprendiz de su sesión");
        }
        if (estado == EstadoSesion.PROGRAMADA && aprendiz != null) {
            throw new SesionInvalidaException("Una sesión PROGRAMADA aún no tiene aprendiz");
        }
        if (requiereAprendiz(estado) && aprendiz == null) {
            throw new SesionInvalidaException(
                    "El estado " + estado + " requiere un aprendiz");
        }
        if (estado == EstadoSesion.PENDIENTE_CONFIRMACION
                && ((finConfirmacionTutor == null) == (finConfirmacionAprendiz == null))) {
            throw new SesionInvalidaException(
                    "PENDIENTE_CONFIRMACION requiere exactamente una confirmación");
        }
        if (estado == EstadoSesion.COMPLETADA
                && ((finConfirmacionTutor == null || finConfirmacionAprendiz == null)
                && resueltoPorAdminId == null)) {
            throw new SesionInvalidaException(
                    "COMPLETADA requiere ambas confirmaciones o resolución administrativa");
        }
        if (estado == EstadoSesion.NO_ASISTIO
                && (inasistente == null || inasistenciaReportadaEn == null)) {
            throw new SesionInvalidaException(
                    "NO_ASISTIO requiere identificar al inasistente y la fecha del reporte");
        }
        if (estado != EstadoSesion.NO_ASISTIO
                && (inasistente != null || inasistenciaReportadaEn != null)) {
            throw new SesionInvalidaException(
                    "Solo una sesión NO_ASISTIO puede registrar una inasistencia");
        }
        if ((estado == EstadoSesion.PROGRAMADA || estado == EstadoSesion.RESERVADA
                || estado == EstadoSesion.EN_CURSO || estado == EstadoSesion.CANCELADA
                || estado == EstadoSesion.NO_ASISTIO)
                && (finConfirmacionTutor != null || finConfirmacionAprendiz != null)) {
            throw new SesionInvalidaException(
                    "El estado " + estado + " no puede tener confirmaciones de fin");
        }
        if (estado == EstadoSesion.EXPIRADA
                && ((finConfirmacionTutor == null) == (finConfirmacionAprendiz == null))) {
            throw new SesionInvalidaException(
                    "EXPIRADA requiere una sola confirmación de fin pendiente");
        }
        if (estado == EstadoSesion.DISPUTADA
                && (estadoPrevioDisputa == null
                || estadoPrevioDisputa == EstadoSesion.DISPUTADA
                || estadoPrevioDisputa == EstadoSesion.COMPLETADA
                || estadoPrevioDisputa == EstadoSesion.CANCELADA
                || estadoPrevioDisputa == EstadoSesion.NO_ASISTIO
                || estadoPrevioDisputa == EstadoSesion.RESUELTA)) {
            throw new SesionInvalidaException(
                    "DISPUTADA requiere un estado previo activo");
        }
        if (estado != EstadoSesion.DISPUTADA && estadoPrevioDisputa != null) {
            throw new SesionInvalidaException(
                    "Solo una sesión DISPUTADA puede conservar su estado previo");
        }
        if (estado == EstadoSesion.CANCELADA) {
            boolean cancelacionHistorialAnterior = canceladaEn == null
                    && canceladaPorId == null && resueltoPorAdminId == null;
            boolean cancelacionUsuarioCompleta = canceladaEn != null
                    && canceladaPorId != null && resueltoPorAdminId == null;
            boolean cancelacionAdministrador = canceladaEn != null
                    && canceladaPorId == null && resueltoPorAdminId != null;
            if (!cancelacionHistorialAnterior && !cancelacionUsuarioCompleta
                    && !cancelacionAdministrador) {
                throw new SesionInvalidaException(
                        "CANCELADA requiere registrar quién y cuándo canceló");
            }
        } else if (canceladaEn != null || canceladaPorId != null) {
            throw new SesionInvalidaException(
                    "Solo una sesión CANCELADA puede registrar una cancelación");
        }
        if (estado == EstadoSesion.RESUELTA && resueltoPorAdminId == null) {
            throw new SesionInvalidaException(
                    "RESUELTA requiere una resolución administrativa");
        }
        if (resueltoPorAdminId != null && estado != EstadoSesion.COMPLETADA
                && estado != EstadoSesion.CANCELADA && estado != EstadoSesion.RESUELTA) {
            throw new SesionInvalidaException(
                    "La resolución administrativa solo aplica a estados finales");
        }
        if (prioritaria != (sesionOrigenId != null)) {
            throw new SesionInvalidaException(
                    "Una disponibilidad prioritaria debe referenciar su sesión original");
        }
        if (prioritaria && sesionOrigenId <= 0) {
            throw new SesionInvalidaException(
                    "La disponibilidad prioritaria debe referenciar una sesión original válida");
        }
    }

    public Sesion reservar(Persona nuevoAprendiz) {
        exigirEstado(EstadoSesion.PROGRAMADA);
        if (nuevoAprendiz == null) {
            throw new SesionInvalidaException("El aprendiz es obligatorio para reservar");
        }
        if (mismaPersona(nuevoAprendiz, oferta.tutor())) {
            throw new SesionInvalidaException("El tutor no puede reservar su propia sesión");
        }
        return nueva(
                nuevoAprendiz,
                EstadoSesion.RESERVADA,
                null,
                null,
                null
        );
    }

    public Sesion proponerHorario(
            Persona actor,
            OffsetDateTime nuevoInicio,
            String nuevoLugarOEnlace
    ) {
        exigirEstado(EstadoSesion.SOLICITADA);
        if (!mismaPersona(actor, oferta.tutor())) {
            throw new SesionInvalidaException(
                    "Solo el tutor puede proponer el horario");
        }
        if (nuevoInicio == null) {
            throw new SesionInvalidaException("La fecha y hora propuestas son obligatorias");
        }
        return new Sesion(
                id,
                oferta,
                aprendiz,
                nuevoInicio,
                nuevoLugarOEnlace,
                EstadoSesion.HORARIO_PROPUESTO,
                null,
                null,
                null,
                version + 1,
                creadaEn,
                null,
                null,
                null,
                null,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    public Sesion confirmarHorario(Persona actor) {
        exigirEstado(EstadoSesion.HORARIO_PROPUESTO);
        if (!mismaPersona(actor, aprendiz)) {
            throw new SesionInvalidaException(
                    "Solo el aprendiz asignado puede confirmar el horario");
        }
        return nueva(
                aprendiz,
                EstadoSesion.RESERVADA,
                null,
                null,
                null
        );
    }

    public boolean ocupaAgenda() {
        return estado == EstadoSesion.HORARIO_PROPUESTO
                || estado == EstadoSesion.PROGRAMADA
                || estado == EstadoSesion.RESERVADA
                || estado == EstadoSesion.EN_CURSO
                || estado == EstadoSesion.PENDIENTE_CONFIRMACION
                || estado == EstadoSesion.EXPIRADA
                || estado == EstadoSesion.DISPUTADA;
    }

    public boolean seSolapaCon(OffsetDateTime otroInicio, BigDecimal otraDuracionHoras) {
        if (otroInicio == null || otraDuracionHoras == null
                || otraDuracionHoras.signum() <= 0) {
            throw new SesionInvalidaException(
                    "El inicio y la duración de la otra sesión deben ser válidos");
        }
        OffsetDateTime finActual = iniciaEn.plus(duracionComoTiempo(oferta.duracionHoras()));
        OffsetDateTime finOtra = otroInicio.plus(duracionComoTiempo(otraDuracionHoras));
        return iniciaEn.isBefore(finOtra) && otroInicio.isBefore(finActual);
    }

    public Sesion confirmarHandshake(Persona actor) {
        exigirEstado(EstadoSesion.RESERVADA);
        if (!mismaPersona(actor, aprendiz)) {
            throw new SesionInvalidaException(
                    "Solo el aprendiz puede confirmar el handshake de la sesión");
        }
        return nueva(
                aprendiz,
                EstadoSesion.EN_CURSO,
                null,
                null,
                null
        );
    }

    public Sesion actualizarEnlaceMeet(Persona actor, String nuevoEnlaceMeet) {
        if (!mismaPersona(actor, oferta.tutor())) {
            throw new SesionInvalidaException(
                    "Solo el tutor puede compartir el enlace de Google Meet");
        }
        if (estado != EstadoSesion.RESERVADA && estado != EstadoSesion.EN_CURSO) {
            throw new SesionInvalidaException(
                    "El enlace de Meet solo puede compartirse en una sesión reservada o en curso");
        }
        if (nuevoEnlaceMeet == null || nuevoEnlaceMeet.isBlank()
                || nuevoEnlaceMeet.length() > 2048) {
            throw new SesionInvalidaException("El enlace de Google Meet es obligatorio");
        }
        URI uri;
        try {
            uri = URI.create(nuevoEnlaceMeet.trim());
        } catch (IllegalArgumentException problema) {
            throw new SesionInvalidaException("El enlace de Google Meet no es válido");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !"meet.google.com".equalsIgnoreCase(uri.getHost())
                || uri.getRawUserInfo() != null
                || uri.getPort() != -1 && uri.getPort() != 443
                || uri.getPath() == null
                || uri.getPath().isBlank()
                || "/".equals(uri.getPath())
                || "/home".equalsIgnoreCase(uri.getPath())) {
            throw new SesionInvalidaException(
                    "Usa el enlace HTTPS de una reunión creada en meet.google.com");
        }
        return new Sesion(
                id,
                oferta,
                aprendiz,
                iniciaEn,
                lugarOEnlace,
                estado,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                inasistente,
                version + 1,
                creadaEn,
                canceladaEn,
                canceladaPorId,
                inasistenciaReportadaEn,
                estadoPrevioDisputa,
                prioritaria,
                sesionOrigenId,
                resueltoPorAdminId,
                nuevoEnlaceMeet.trim()
        );
    }

    public Sesion confirmarFin(Persona actor, OffsetDateTime confirmadoEn) {
        if (confirmadoEn == null) {
            throw new SesionInvalidaException("La fecha de confirmación es obligatoria");
        }
        boolean esTutor = mismaPersona(actor, oferta.tutor());
        boolean esAprendiz = mismaPersona(actor, aprendiz);
        if (!esTutor && !esAprendiz) {
            throw new SesionInvalidaException(
                    "Solo el tutor o el aprendiz pueden confirmar el fin");
        }
        if (esTutor && finConfirmacionTutor != null
                || esAprendiz && finConfirmacionAprendiz != null) {
            return this;
        }
        if (estado != EstadoSesion.EN_CURSO
                && estado != EstadoSesion.PENDIENTE_CONFIRMACION) {
            throw new SesionInvalidaException(
                    "Solo una sesión EN_CURSO o PENDIENTE_CONFIRMACION puede confirmarse");
        }

        OffsetDateTime nuevaConfirmacionTutor =
                esTutor ? confirmadoEn : finConfirmacionTutor;
        OffsetDateTime nuevaConfirmacionAprendiz =
                esAprendiz ? confirmadoEn : finConfirmacionAprendiz;
        EstadoSesion nuevoEstado =
                nuevaConfirmacionTutor != null && nuevaConfirmacionAprendiz != null
                        ? EstadoSesion.COMPLETADA
                        : EstadoSesion.PENDIENTE_CONFIRMACION;
        return nueva(
                aprendiz,
                nuevoEstado,
                nuevaConfirmacionTutor,
                nuevaConfirmacionAprendiz,
                null
        );
    }

    public Sesion cancelar(Persona actor, OffsetDateTime ahora) {
        validarActorParticipante(actor);
        if (actor.getId() == null || actor.getId() <= 0) {
            throw new SesionInvalidaException(
                    "La persona que cancela debe tener un id válido");
        }
        boolean solicitudPendiente = estado == EstadoSesion.SOLICITADA
                || estado == EstadoSesion.HORARIO_PROPUESTO;
        if (!solicitudPendiente && estado != EstadoSesion.PROGRAMADA
                && estado != EstadoSesion.RESERVADA) {
            throw new SesionInvalidaException(
                    "Solo una solicitud pendiente o sesión programada/reservada puede cancelarse");
        }
        if (ahora == null || !solicitudPendiente
                && (iniciaEn == null || !ahora.isBefore(iniciaEn))) {
            throw new SesionInvalidaException(
                    "La sesión solo puede cancelarse antes de la hora programada");
        }
        return nueva(
                aprendiz,
                EstadoSesion.CANCELADA,
                null,
                null,
                null,
                ahora,
                actor.getId(),
                null,
                null,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    public Sesion marcarInasistencia(
            Persona actor,
            Inasistente inasistente,
            OffsetDateTime ahora,
            Duration toleranciaInasistencia
    ) {
        exigirEstado(EstadoSesion.RESERVADA);
        validarPlazo(toleranciaInasistencia, "La tolerancia de inasistencia");
        if (ahora == null) {
            throw new SesionInvalidaException("La fecha de evaluación es obligatoria");
        }
        OffsetDateTime limiteInasistencia = iniciaEn.plus(toleranciaInasistencia);
        if (ahora.isBefore(limiteInasistencia)) {
            throw new SesionInvalidaException(
                    "La tolerancia de inasistencia aún no ha vencido");
        }
        validarActorParticipante(actor);
        if (inasistente == null) {
            throw new SesionInvalidaException("Debe identificarse al inasistente");
        }
        boolean actorEsTutor = mismaPersona(actor, oferta.tutor());
        if (actorEsTutor == (inasistente == Inasistente.TUTOR)) {
            throw new SesionInvalidaException(
                    "Quien reporta la inasistencia debe ser el participante que sí asistió");
        }
        return nueva(
                aprendiz,
                EstadoSesion.NO_ASISTIO,
                null,
                null,
                inasistente,
                null,
                null,
                ahora,
                null,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    public Sesion expirar(OffsetDateTime ahora, Duration plazoConfirmacion) {
        exigirEstado(EstadoSesion.PENDIENTE_CONFIRMACION);
        validarPlazo(plazoConfirmacion, "El plazo de confirmación");
        if (ahora == null) {
            throw new SesionInvalidaException("La fecha de evaluación es obligatoria");
        }
        OffsetDateTime primeraConfirmacion = finConfirmacionTutor != null
                ? finConfirmacionTutor
                : finConfirmacionAprendiz;
        if (ahora.isBefore(primeraConfirmacion.plus(plazoConfirmacion))) {
            throw new SesionInvalidaException(
                    "El plazo para confirmar el fin aún no ha vencido");
        }
        return nueva(
                aprendiz,
                EstadoSesion.EXPIRADA,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                null
        );
    }

    public Sesion disputar(Persona actor) {
        validarActorParticipante(actor);
        if (estado != EstadoSesion.RESERVADA && estado != EstadoSesion.EN_CURSO
                && estado != EstadoSesion.PENDIENTE_CONFIRMACION) {
            throw new SesionInvalidaException(
                    "Solo una sesión activa puede pasar a DISPUTADA");
        }
        return nueva(
                aprendiz,
                EstadoSesion.DISPUTADA,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                null,
                canceladaEn,
                canceladaPorId,
                null,
                estado,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    public Sesion disputarPorExpiracion() {
        exigirEstado(EstadoSesion.EXPIRADA);
        return nueva(
                aprendiz,
                EstadoSesion.DISPUTADA,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                null,
                canceladaEn,
                canceladaPorId,
                null,
                EstadoSesion.EXPIRADA,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    public boolean cancelacionTardia() {
        if (estado != EstadoSesion.CANCELADA || canceladaEn == null
                || canceladaPorId == null || iniciaEn == null) {
            return false;
        }
        Duration anticipacion = Duration.between(canceladaEn, iniciaEn);
        if (aprendiz != null && canceladaPorId.equals(aprendiz.getId())) {
            return anticipacion.compareTo(Duration.ofHours(4)) < 0;
        }
        if (canceladaPorId.equals(oferta.tutor().getId())) {
            return anticipacion.compareTo(Duration.ofHours(1)) < 0;
        }
        return false;
    }

    public Sesion crearDisponibilidadPrioritaria(OffsetDateTime ahora) {
        if (!cancelacionTardia() || aprendiz == null
                || !canceladaPorId.equals(aprendiz.getId())) {
            throw new SesionInvalidaException(
                    "Solo una cancelación tardía del aprendiz libera un espacio prioritario");
        }
        if (id == null || ahora == null || !ahora.isBefore(iniciaEn)) {
            throw new SesionInvalidaException(
                    "No se puede republicar una sesión sin inicio futuro y persistido");
        }
        return new Sesion(
                null,
                oferta,
                null,
                iniciaEn,
                lugarOEnlace,
                EstadoSesion.PROGRAMADA,
                null,
                null,
                null,
                0,
                ahora,
                null,
                null,
                null,
                null,
                true,
                id,
                null
        );
    }

    public Sesion restaurarEstadoPrevioDisputa() {
        exigirEstado(EstadoSesion.DISPUTADA);
        if (estadoPrevioDisputa == null) {
            throw new SesionInvalidaException(
                    "No se puede restaurar una disputa sin estado previo");
        }
        if (estadoPrevioDisputa == EstadoSesion.EXPIRADA) {
            throw new SesionInvalidaException(
                    "Una sesión expirada debe resolverse administrativamente");
        }
        return nueva(
                aprendiz,
                estadoPrevioDisputa,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                null,
                null,
                null,
                null,
                null,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    public Sesion completarPorAdministrador(Long administradorId) {
        return resolverPorAdministrador(
                administradorId,
                EstadoSesion.COMPLETADA,
                null
        );
    }

    public Sesion cancelarPorAdministrador(
            Long administradorId,
            OffsetDateTime ahora
    ) {
        if (ahora == null) {
            throw new SesionInvalidaException(
                    "La fecha de resolución administrativa es obligatoria");
        }
        return resolverPorAdministrador(
                administradorId,
                EstadoSesion.CANCELADA,
                ahora
        );
    }

    public Sesion resolverParcialmente(Long administradorId) {
        return resolverPorAdministrador(
                administradorId,
                EstadoSesion.RESUELTA,
                null
        );
    }

    private Sesion resolverPorAdministrador(
            Long administradorId,
            EstadoSesion nuevoEstado,
            OffsetDateTime ahora
    ) {
        exigirEstado(EstadoSesion.DISPUTADA);
        if (administradorId == null || administradorId <= 0) {
            throw new SesionInvalidaException(
                    "El administrador que resuelve debe tener un id válido");
        }
        if (nuevoEstado != EstadoSesion.COMPLETADA
                && nuevoEstado != EstadoSesion.CANCELADA
                && nuevoEstado != EstadoSesion.RESUELTA) {
            throw new SesionInvalidaException(
                    "La resolución administrativa no admite ese estado final");
        }
        return nueva(
                aprendiz,
                nuevoEstado,
                finConfirmacionTutor,
                finConfirmacionAprendiz,
                null,
                ahora,
                null,
                null,
                null,
                prioritaria,
                sesionOrigenId,
                administradorId
        );
    }

    private Sesion nueva(
            Persona nuevoAprendiz,
            EstadoSesion nuevoEstado,
            OffsetDateTime nuevaConfirmacionTutor,
            OffsetDateTime nuevaConfirmacionAprendiz,
            Inasistente nuevoInasistente
    ) {
        return nueva(
                nuevoAprendiz,
                nuevoEstado,
                nuevaConfirmacionTutor,
                nuevaConfirmacionAprendiz,
                nuevoInasistente,
                canceladaEn,
                canceladaPorId,
                inasistenciaReportadaEn,
                null,
                prioritaria,
                sesionOrigenId,
                null
        );
    }

    private Sesion nueva(
            Persona nuevoAprendiz,
            EstadoSesion nuevoEstado,
            OffsetDateTime nuevaConfirmacionTutor,
            OffsetDateTime nuevaConfirmacionAprendiz,
            Inasistente nuevoInasistente,
            OffsetDateTime nuevaCanceladaEn,
            Long nuevoCanceladaPorId,
            OffsetDateTime nuevaInasistenciaReportadaEn,
            EstadoSesion nuevoEstadoPrevioDisputa,
            boolean nuevaPrioritaria,
            Long nuevaSesionOrigenId,
            Long nuevoResueltoPorAdminId
    ) {
        return new Sesion(
                id,
                oferta,
                nuevoAprendiz,
                iniciaEn,
                lugarOEnlace,
                nuevoEstado,
                nuevaConfirmacionTutor,
                nuevaConfirmacionAprendiz,
                nuevoInasistente,
                version + 1,
                creadaEn,
                nuevaCanceladaEn,
                nuevoCanceladaPorId,
                nuevaInasistenciaReportadaEn,
                nuevoEstadoPrevioDisputa,
                nuevaPrioritaria,
                nuevaSesionOrigenId,
                nuevoResueltoPorAdminId,
                enlaceMeet
        );
    }

    private void exigirEstado(EstadoSesion estadoRequerido) {
        if (estado != estadoRequerido) {
            throw new SesionInvalidaException(
                    "La transición requiere estado " + estadoRequerido + ", estado actual: "
                            + estado);
        }
    }

    private void validarActorParticipante(Persona actor) {
        if (!mismaPersona(actor, oferta.tutor())
                && !mismaPersona(actor, aprendiz)) {
            throw new SesionInvalidaException(
                    "El actor debe ser tutor o aprendiz de la sesión");
        }
    }

    private static boolean requiereAprendiz(EstadoSesion estado) {
        return estado != EstadoSesion.PROGRAMADA && estado != EstadoSesion.CANCELADA;
    }

    private static void validarPlazo(Duration plazo, String nombre) {
        if (plazo == null || plazo.isNegative() || plazo.isZero()) {
            throw new SesionInvalidaException(nombre + " debe ser mayor que cero");
        }
    }

    private static Duration duracionComoTiempo(BigDecimal horas) {
        try {
            long nanosegundos = horas
                    .multiply(BigDecimal.valueOf(3_600_000_000_000L))
                    .longValueExact();
            return Duration.ofNanos(nanosegundos);
        } catch (ArithmeticException exception) {
            throw new SesionInvalidaException(
                    "La duración de la sesión no se puede representar con precisión");
        }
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
}
