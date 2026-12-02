package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.PasaporteUseCases;
import com.bancotiempo.pasaportesaberes.application.port.in.SesionesUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.AlmacenEvidencias;
import com.bancotiempo.pasaportesaberes.application.port.out.GeneradorToken;
import com.bancotiempo.pasaportesaberes.application.port.out.NotificadorTope;
import com.bancotiempo.pasaportesaberes.application.port.out.PoliticaTope;
import com.bancotiempo.pasaportesaberes.application.port.out.Reloj;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioBilletera;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioEvidencia;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioOferta;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioReporte;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioSesion;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioTransaccion;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioUsuario;
import com.bancotiempo.pasaportesaberes.application.port.out.UnidadDeTrabajo;
import com.bancotiempo.pasaportesaberes.domain.exception.SesionInvalidaException;
import com.bancotiempo.pasaportesaberes.domain.model.Billetera;
import com.bancotiempo.pasaportesaberes.domain.model.Administrador;
import com.bancotiempo.pasaportesaberes.domain.model.Evidencia;
import com.bancotiempo.pasaportesaberes.domain.model.Oferta;
import com.bancotiempo.pasaportesaberes.domain.model.Persona;
import com.bancotiempo.pasaportesaberes.domain.model.Reporte;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;
import com.bancotiempo.pasaportesaberes.domain.model.Transaccion;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class SesionesService implements SesionesUseCases {
    private static final Duration TOLERANCIA_INASISTENCIA = Duration.ofMinutes(15);
    private static final int UMBRAL_INASISTENCIAS = 3;
    private static final Duration VENTANA_INASISTENCIAS = Duration.ofDays(30);
    private static final Duration BLOQUEO_INASISTENCIAS = Duration.ofDays(7);
    private static final Duration PLAZO_CONFIRMACION_FIN = Duration.ofHours(24);

    private final RepositorioUsuario usuarios;
    private final RepositorioOferta ofertas;
    private final RepositorioSesion sesiones;
    private final RepositorioBilletera billeteras;
    private final RepositorioTransaccion transacciones;
    private final RepositorioEvidencia evidencias;
    private final RepositorioReporte reportes;
    private final GeneradorToken generadorToken;
    private final AlmacenEvidencias almacenEvidencias;
    private final PoliticaTope politicaTope;
    private final NotificadorTope notificadorTope;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Reloj reloj;
    private final PasaporteUseCases pasaporte;
    private final Duration vigenciaHandshake;

    public SesionesService(
            RepositorioUsuario usuarios,
            RepositorioOferta ofertas,
            RepositorioSesion sesiones,
            RepositorioBilletera billeteras,
            RepositorioTransaccion transacciones,
            RepositorioEvidencia evidencias,
            RepositorioReporte reportes,
            GeneradorToken generadorToken,
            AlmacenEvidencias almacenEvidencias,
            PoliticaTope politicaTope,
            NotificadorTope notificadorTope,
            UnidadDeTrabajo unidadDeTrabajo,
            Reloj reloj,
            PasaporteUseCases pasaporte,
            Duration vigenciaHandshake
    ) {
        this.usuarios = Objects.requireNonNull(usuarios);
        this.ofertas = Objects.requireNonNull(ofertas);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.billeteras = Objects.requireNonNull(billeteras);
        this.transacciones = Objects.requireNonNull(transacciones);
        this.evidencias = Objects.requireNonNull(evidencias);
        this.reportes = Objects.requireNonNull(reportes);
        this.generadorToken = Objects.requireNonNull(generadorToken);
        this.almacenEvidencias = Objects.requireNonNull(almacenEvidencias);
        this.politicaTope = Objects.requireNonNull(politicaTope);
        this.notificadorTope = Objects.requireNonNull(notificadorTope);
        this.unidadDeTrabajo = Objects.requireNonNull(unidadDeTrabajo);
        this.reloj = Objects.requireNonNull(reloj);
        this.pasaporte = Objects.requireNonNull(pasaporte);
        if (vigenciaHandshake == null || vigenciaHandshake.isZero()
                || vigenciaHandshake.isNegative()) {
            throw new IllegalArgumentException("La vigencia del handshake debe ser positiva");
        }
        this.vigenciaHandshake = vigenciaHandshake;
    }

    @Override
    public List<HistorialSesion> consultarHistorial(Long personaId) {
        if (personaId == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La persona es obligatoria");
        }
        buscarPersona(personaId);
        return sesiones.listarPorPersona(personaId).stream()
                .filter(sesion -> sesion.estado() == Sesion.EstadoSesion.COMPLETADA
                        || sesion.estado() == Sesion.EstadoSesion.RESUELTA)
                .sorted(Comparator.comparing(Sesion::iniciaEn).reversed())
                .flatMap(sesion -> {
                    boolean parcial = sesion.estado() == Sesion.EstadoSesion.RESUELTA;
                    BigDecimal horas;
                    if (sesion.estado() == Sesion.EstadoSesion.COMPLETADA) {
                        horas = sesion.oferta().duracionHoras();
                    } else if (parcial) {
                        Optional<BigDecimal> reconocidas =
                                reportes.buscarHorasReconocidasPorSesion(sesion.id());
                        if (reconocidas.isEmpty() || reconocidas.get().signum() <= 0) {
                            return Stream.empty();
                        }
                        horas = reconocidas.get();
                    } else {
                        return Stream.empty();
                    }
                    boolean esAprendiz = Objects.equals(
                            sesion.aprendiz().getId(), personaId);
                    Persona participante = esAprendiz
                            ? sesion.oferta().tutor()
                            : sesion.aprendiz();
                    return Stream.of(new HistorialSesion(
                            sesion.id(),
                            sesion.oferta().habilidad().nombre(),
                            participante.getNombre(),
                            esAprendiz ? RolParticipacion.APRENDIZ : RolParticipacion.TUTOR,
                            horas,
                            sesion.iniciaEn(),
                            parcial
                    ));
                })
                .toList();
    }

    @Override
    public List<SesionResumen> consultarSesionesDisponibles(Long personaId) {
        validarPersonaId(personaId);
        buscarPersona(personaId);
        return sesiones.listarSesionesDisponibles(reloj.ahora(), personaId).stream()
                .map(this::resumenSesion)
                .toList();
    }

    @Override
    public List<SesionResumen> consultarSesionesActivas(Long personaId) {
        validarPersonaId(personaId);
        buscarPersona(personaId);
        return sesiones.listarSesionesActivas(personaId, reloj.ahora()).stream()
                .map(this::resumenSesion)
                .toList();
    }

    @Override
    public int expirarConfirmacionesVencidas() {
        OffsetDateTime limite = reloj.ahora().minus(PLAZO_CONFIRMACION_FIN);
        List<Long> sesionesVencidas =
                sesiones.listarPendientesConfirmacionVencidas(limite);
        int expiradas = 0;
        for (Long sesionId : sesionesVencidas) {
            boolean procesada = unidadDeTrabajo.ejecutar(() -> {
                Optional<Sesion> encontrada = sesiones.bloquearPorId(sesionId);
                if (encontrada.isEmpty()) {
                    return false;
                }
                Sesion actual = encontrada.get();
                if (actual.estado() != Sesion.EstadoSesion.PENDIENTE_CONFIRMACION
                        && actual.estado() != Sesion.EstadoSesion.EXPIRADA) {
                    return false;
                }
                OffsetDateTime ahora = reloj.ahora();
                Sesion expirada = actual.estado() == Sesion.EstadoSesion.EXPIRADA
                        ? actual
                        : actual.expirar(ahora, PLAZO_CONFIRMACION_FIN);
                Sesion disputada = expirada.disputarPorExpiracion();
                Sesion guardada = sesiones.guardar(disputada);
                reportes.guardar(Reporte.porVencimiento(
                        guardada,
                        "Venció el plazo de 24 horas desde la primera confirmación. "
                                + "Las horas quedan reservadas para revisión administrativa.",
                        ahora
                ));
                return true;
            });
            if (procesada) {
                expiradas++;
            }
        }
        return expiradas;
    }

    @Override
    public Sesion inscribirseEnSesion(Long aprendizId, Long sesionId) {
        return reservarSesion(aprendizId, sesionId, false);
    }

    @Override
    public Sesion confirmarHorario(Long aprendizId, Long sesionId) {
        return reservarSesion(aprendizId, sesionId, true);
    }

    private Sesion reservarSesion(
            Long aprendizId,
            Long sesionId,
            boolean confirmarHorarioPropuesto
    ) {
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(sesionId);
            if (confirmarHorarioPropuesto) {
                boolean esAprendizAsignado = mismaPersona(
                        sesion.aprendiz(),
                        buscarPersona(aprendizId)
                );
                if (!esAprendizAsignado) {
                    throw noAutorizado(
                            "Solo el aprendiz asignado puede confirmar el horario propuesto");
                }
                if (sesion.estado() != Sesion.EstadoSesion.HORARIO_PROPUESTO
                        && sesion.estado() != Sesion.EstadoSesion.RESERVADA) {
                    throw conflicto("No hay un horario pendiente de confirmación");
                }
            } else if (sesion.estado() != Sesion.EstadoSesion.PROGRAMADA
                    && (sesion.estado() != Sesion.EstadoSesion.RESERVADA
                    || !mismaPersona(sesion.aprendiz(), buscarPersona(aprendizId)))) {
                throw conflicto("Solo se pueden reservar sesiones disponibles");
            }
            Map<Long, Persona> participantes = bloquearParticipantes(
                    aprendizId,
                    sesion.oferta().tutor().getId()
            );
            Persona aprendiz = participantes.get(aprendizId);
            Persona tutor = participantes.get(sesion.oferta().tutor().getId());
            OffsetDateTime ahora = reloj.ahora();
            aprendiz.validarPuedeParticipar(ahora);
            if (!ahora.isBefore(sesion.iniciaEn())) {
                throw conflicto("No se puede reservar una sesión que ya inició");
            }
            ValidadorAgenda.validarSinCruce(
                    sesiones.listarPorPersona(aprendizId),
                    sesion.id(),
                    sesion.iniciaEn(),
                    sesion.oferta().duracionHoras()
            );
            ValidadorAgenda.validarSinCruce(
                    sesiones.listarPorPersona(tutor.getId()),
                    sesion.id(),
                    sesion.iniciaEn(),
                    sesion.oferta().duracionHoras()
            );
            if (sesion.prioritaria()) {
                Sesion original = sesiones.buscarPorId(sesion.sesionOrigenId())
                        .orElseThrow(() -> new IllegalStateException(
                                "El espacio prioritario no tiene una sesión original"));
                if (mismaPersona(original.aprendiz(), aprendiz)) {
                    throw noAutorizado(
                            "La disponibilidad prioritaria está reservada para otros aprendices");
                }
            }
            String clave = Transaccion.claveReserva(sesion.id());
            Billetera walletCandidata = billeteras.buscarPorPersona(aprendizId)
                    .orElseThrow(() -> noEncontrado("No se encontró la billetera del aprendiz"));
            Billetera wallet = bloquearBilleteras(List.of(walletCandidata))
                    .get(walletCandidata.getId());
            Optional<Transaccion> existente = transacciones.buscarPorClaveIdempotencia(clave);
            if (existente.isPresent()) {
                if (sesion.estado() == Sesion.EstadoSesion.RESERVADA
                        && mismaPersona(sesion.aprendiz(), aprendiz)
                        && esMismaTransaccionSesion(
                        existente.get(),
                        Transaccion.TipoTransaccion.RESERVA,
                        sesion,
                        wallet,
                        wallet
                )) {
                    return sesion;
                }
                throw conflicto("La clave de reserva ya fue utilizada");
            }

            Sesion reservada = confirmarHorarioPropuesto
                    ? sesion.confirmarHorario(aprendiz)
                    : sesion.reservar(aprendiz);
            Transaccion reserva = new Transaccion(
                    null,
                    Transaccion.TipoTransaccion.RESERVA,
                    sesion.oferta().duracionHoras(),
                    wallet,
                    wallet,
                    reservada,
                    clave,
                    reloj.ahora()
            );
            reserva.aplicar();
            billeteras.guardar(wallet);
            transacciones.guardar(reserva);
            return sesiones.guardar(reservada);
        });
    }

    @Override
    public Sesion proponerHorario(
            Long tutorId,
            Long sesionId,
            OffsetDateTime iniciaEn,
            String lugarOEnlace
    ) {
        if (iniciaEn == null || !iniciaEn.isAfter(reloj.ahora())) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El horario debe ser posterior al momento actual");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(sesionId);
            Map<Long, Persona> participantes = bloquearParticipantes(
                    sesion.aprendiz().getId(),
                    sesion.oferta().tutor().getId()
            );
            Persona tutor = participantes.get(tutorId);
            if (tutor == null || !mismaPersona(tutor, sesion.oferta().tutor())) {
                throw noAutorizado("Solo el tutor de la oferta puede proponer un horario");
            }
            Persona aprendiz = participantes.get(sesion.aprendiz().getId());
            OffsetDateTime ahora = reloj.ahora();
            tutor.validarPuedeParticipar(ahora);
            aprendiz.validarPuedeParticipar(ahora);
            ValidadorAgenda.validarSinCruce(
                    sesiones.listarPorPersona(tutor.getId()),
                    sesion.id(),
                    iniciaEn,
                    sesion.oferta().duracionHoras()
            );
            ValidadorAgenda.validarSinCruce(
                    sesiones.listarPorPersona(aprendiz.getId()),
                    sesion.id(),
                    iniciaEn,
                    sesion.oferta().duracionHoras()
            );
            Sesion propuesta = sesion.proponerHorario(
                    tutor,
                    iniciaEn,
                    lugarOEnlace == null || lugarOEnlace.isBlank()
                            ? null
                            : lugarOEnlace.trim()
            );
            return sesiones.guardar(propuesta);
        });
    }

    @Override
    public Sesion guardarEnlaceMeet(Long tutorId, Long sesionId, String enlaceMeet) {
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(sesionId);
            Persona tutor = buscarPersona(tutorId);
            if (!mismaPersona(tutor, sesion.oferta().tutor())) {
                throw noAutorizado("Solo el tutor de la sesión puede compartir el enlace");
            }
            try {
                return sesiones.guardar(sesion.actualizarEnlaceMeet(tutor, enlaceMeet));
            } catch (SesionInvalidaException problema) {
                throw error(ErrorAplicacionException.Codigo.VALIDACION, problema.getMessage());
            }
        });
    }

    @Override
    public Sesion cancelarInscripcion(Long actorId, Long sesionId) {
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(sesionId);
            Persona actor = buscarPersona(actorId);
            OffsetDateTime ahora = reloj.ahora();
            Sesion cancelada = sesion.cancelar(actor, ahora);
            if (sesion.estado() == Sesion.EstadoSesion.RESERVADA) {
                String clave = Transaccion.claveLiberacion(sesion.id());
                Billetera walletCandidata =
                        billeteras.buscarPorPersona(sesion.aprendiz().getId())
                        .orElseThrow(() -> noEncontrado(
                                "No se encontró la billetera del aprendiz"));
                Billetera wallet = bloquearBilleteras(List.of(walletCandidata))
                        .get(walletCandidata.getId());
                Optional<Transaccion> existente =
                        transacciones.buscarPorClaveIdempotencia(clave);
                if (existente.isPresent()) {
                    if (!esMismaTransaccionSesion(
                            existente.get(),
                            Transaccion.TipoTransaccion.LIBERACION,
                            sesion,
                            wallet,
                            wallet
                    )) {
                        throw conflicto("La clave de liberación ya fue utilizada");
                    }
                } else {
                    Transaccion liberacion = new Transaccion(
                            null,
                            Transaccion.TipoTransaccion.LIBERACION,
                            sesion.oferta().duracionHoras(),
                            wallet,
                            wallet,
                            cancelada,
                            clave,
                            reloj.ahora()
                    );
                    liberacion.aplicar();
                    billeteras.guardar(wallet);
                    transacciones.guardar(liberacion);
                }
            }
            Sesion guardada = sesiones.guardar(cancelada);
            if (cancelada.cancelacionTardia()
                    && mismaPersona(actor, sesion.aprendiz())) {
                sesiones.guardar(cancelada.crearDisponibilidadPrioritaria(ahora));
            }
            return guardada;
        });
    }

    @Override
    public Handshake iniciarHandshake(Long tutorId, Long sesionId) {
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(sesionId);
            Persona tutor = buscarPersona(tutorId);
            if (!mismaPersona(tutor, sesion.oferta().tutor())) {
                throw noAutorizado("Solo el tutor puede iniciar el handshake");
            }
            if (sesion.estado() != Sesion.EstadoSesion.RESERVADA) {
                throw conflicto("El handshake requiere una sesión RESERVADA");
            }
            OffsetDateTime ahora = reloj.ahora();
            validarInicioAlcanzado(sesion, ahora);
            Optional<Evidencia> anterior = evidencias.buscarPorSesion(sesionId);
            if (anterior.isPresent()
                    && (anterior.get().estaConsumida()
                    || !anterior.get().estaExpiradaEn(ahora)
                    && !anterior.get().estaBloqueadaPorIntentos())) {
                throw conflicto(
                        "Solo se puede renovar un handshake vencido o bloqueado por intentos");
            }

            String token = generadorToken.generarTokenSesion();
            String codigo = generadorToken.generarCodigoCorto();
            if (token == null || !token.matches("[0-9a-fA-F]{32}")
                    || codigo == null || !codigo.matches("[0-9]{6}")) {
                throw new IllegalStateException(
                        "El generador debe producir un token de 128 bits y un código de seis dígitos");
            }
            Evidencia evidencia = new Evidencia(
                    anterior.map(Evidencia::id).orElse(null),
                    sesion,
                    sha256(token),
                    sha256(codigo),
                    ahora.plus(vigenciaHandshake),
                    null,
                    (short) 0,
                    null,
                    null,
                    null,
                    ahora
            );
            Evidencia guardada = evidencias.guardar(evidencia);
            return new Handshake(guardada, token, codigo);
        });
    }

    @Override
    public Sesion confirmarHandshake(ConfirmarHandshake solicitud) {
        validarHandshake(solicitud);
        Optional<Sesion> resultado = unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(solicitud.sesionId());
            Persona aprendiz = buscarPersona(solicitud.aprendizId());
            if (!mismaPersona(aprendiz, sesion.aprendiz())) {
                throw noAutorizado("Solo el aprendiz asignado puede confirmar el handshake");
            }
            if (sesion.estado() != Sesion.EstadoSesion.RESERVADA) {
                throw conflicto("La sesión no está esperando el handshake");
            }
            validarInicioAlcanzado(sesion, reloj.ahora());

            String presentado = solicitud.token() != null
                    ? solicitud.token()
                    : solicitud.codigoCorto();
            Optional<Evidencia> consumida = evidencias.consumirSiUsable(
                    solicitud.sesionId(),
                    sha256(presentado),
                    reloj.ahora()
            );
            if (consumida.isEmpty()) {
                if (solicitud.codigoCorto() != null) {
                    evidencias.registrarIntentoFallidoSiUsable(
                            solicitud.sesionId(), reloj.ahora());
                }
                return Optional.empty();
            }

            Evidencia evidencia = consumida.get();
            Evidencia validada = new Evidencia(
                    evidencia.id(),
                    evidencia.sesion(),
                    evidencia.tokenHash(),
                    evidencia.codigoCortoHash(),
                    evidencia.expiraEn(),
                    evidencia.usadoEn(),
                    evidencia.intentosFallidos(),
                    null,
                    solicitud.latitud(),
                    solicitud.longitud(),
                    evidencia.marcaServidor()
            );
            String fotoUrl = solicitud.foto() == null ? null
                    : almacenEvidencias.guardar(
                    solicitud.sesionId(),
                    solicitud.foto(),
                    solicitud.tipoContenidoFoto()
            );
            Evidencia actualizada = new Evidencia(
                    validada.id(),
                    validada.sesion(),
                    validada.tokenHash(),
                    validada.codigoCortoHash(),
                    validada.expiraEn(),
                    validada.usadoEn(),
                    validada.intentosFallidos(),
                    fotoUrl,
                    validada.latitud(),
                    validada.longitud(),
                    validada.marcaServidor()
            );
            Sesion enCurso = sesion.confirmarHandshake(aprendiz);
            evidencias.guardar(actualizada);
            return Optional.of(sesiones.guardar(enCurso));
        });
        return resultado.orElseThrow(() -> conflicto(
                "El token o código es inválido, expiró, fue usado o está bloqueado"));
    }

    @Override
    public Sesion confirmarFinSesion(Long actorId, Long sesionId) {
        ConfirmacionFin resultado = unidadDeTrabajo.ejecutar(() -> {
            Sesion original = buscarSesion(sesionId);
            Persona actor = buscarPersona(actorId);
            OffsetDateTime ahora = reloj.ahora();
            validarInicioAlcanzado(original, ahora);
            Sesion actualizada = original.confirmarFin(actor, ahora);
            ExcedentePendiente excedente = null;
            if (actualizada.estado() == Sesion.EstadoSesion.COMPLETADA
                    && original.estado() != Sesion.EstadoSesion.COMPLETADA) {
                excedente = liquidar(actualizada);
            }
            Sesion guardada = sesiones.guardar(actualizada);
            if (guardada.estado() == Sesion.EstadoSesion.COMPLETADA
                    && original.estado() != Sesion.EstadoSesion.COMPLETADA) {
                pasaporte.actualizarCredencialPorSesion(guardada);
            }
            return new ConfirmacionFin(guardada, excedente);
        });
        if (resultado.excedente() != null) {
            notificadorTope.notificarExcedente(
                    resultado.excedente().personaId(),
                    resultado.excedente().horas()
            );
        }
        return resultado.sesion();
    }

    @Override
    public Reporte reportarProblema(ReportarProblema solicitud) {
        if (solicitud == null || solicitud.motivo() == null
                || solicitud.motivo().isBlank()) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El motivo del reporte es obligatorio");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(solicitud.sesionId());
            Persona autor = buscarPersona(solicitud.autorId());
            Sesion disputada = sesion.disputar(autor);
            Reporte reporte = new Reporte(
                    null,
                    disputada,
                    autor,
                    null,
                    solicitud.motivo(),
                    Reporte.EstadoReporte.ABIERTO,
                    reloj.ahora()
            );
            sesiones.guardar(disputada);
            return reportes.guardar(reporte);
        });
    }

    @Override
    public Sesion reportarInasistencia(
            Long actorId,
            Long sesionId,
            Sesion.Inasistente inasistente
    ) {
        if (actorId == null || sesionId == null || inasistente == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El participante, la sesión y la persona ausente son obligatorios");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            Sesion sesion = buscarSesion(sesionId);
            Persona actor = buscarPersona(actorId);
            if (sesion.estado() == Sesion.EstadoSesion.NO_ASISTIO
                    && sesion.inasistente() == inasistente
                    && actorPresenteQueReporta(actor, sesion, inasistente)) {
                return sesion;
            }
            OffsetDateTime ahora = reloj.ahora();
            Sesion reportada = sesion.marcarInasistencia(
                    actor,
                    inasistente,
                    ahora,
                    TOLERANCIA_INASISTENCIA
            );
            Billetera billeteraCandidata = billeteras.buscarPorPersona(
                            sesion.aprendiz().getId())
                    .orElseThrow(() -> noEncontrado(
                            "No se encontró la billetera del aprendiz"));
            Billetera billetera = bloquearBilleteras(List.of(billeteraCandidata))
                    .get(billeteraCandidata.getId());
            String clave = Transaccion.claveLiberacion(sesion.id());
            Optional<Transaccion> existente =
                    transacciones.buscarPorClaveIdempotencia(clave);
            if (existente.isPresent()) {
                if (!esMismaTransaccionSesion(
                        existente.get(),
                        Transaccion.TipoTransaccion.LIBERACION,
                        sesion,
                        billetera,
                        billetera
                )) {
                    throw conflicto("La clave de liberación ya fue utilizada");
                }
            } else {
                Transaccion liberacion = new Transaccion(
                        null,
                        Transaccion.TipoTransaccion.LIBERACION,
                        sesion.oferta().duracionHoras(),
                        billetera,
                        billetera,
                        reportada,
                        clave,
                        ahora
                );
                liberacion.aplicar();
                billeteras.guardar(billetera);
                transacciones.guardar(liberacion);
            }
            Sesion guardada = sesiones.guardar(reportada);
            Persona personaAusente = inasistente == Sesion.Inasistente.TUTOR
                    ? sesion.oferta().tutor()
                    : sesion.aprendiz();
            Persona bloqueada = usuarios.bloquearPersonaPorId(personaAusente.getId())
                    .orElseThrow(() -> noEncontrado(
                            "No se encontró a la persona que faltó"));
            List<OffsetDateTime> fechas = sesiones.listarInasistenciasEnVentana(
                    bloqueada.getId(),
                    ahora.minus(VENTANA_INASISTENCIAS),
                    ahora
            );
            if (bloqueada.aplicarBloqueoPorInasistencias(
                    fechas,
                    ahora,
                    UMBRAL_INASISTENCIAS,
                    VENTANA_INASISTENCIAS,
                    BLOQUEO_INASISTENCIAS
            )) {
                usuarios.guardarPersona(bloqueada);
            }
            return guardada;
        });
    }

    @Override
    public List<Sesion> consultarDisponibilidadPrioritaria(Long personaId) {
        if (personaId == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La persona es obligatoria");
        }
        buscarPersona(personaId);
        return sesiones.listarDisponibilidadPrioritaria(reloj.ahora(), personaId);
    }

    @Override
    public Reporte revisarReporte(RevisionReporte solicitud) {
        if (solicitud == null || solicitud.administradorId() == null
                || solicitud.reporteId() == null || solicitud.resolucion() == null
                || solicitud.motivo() == null || solicitud.motivo().isBlank()) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El administrador, reporte, decisión y motivo son obligatorios");
        }
        ResolucionReporte resultado = unidadDeTrabajo.ejecutar(() -> {
            Administrador administrador = buscarAdministrador(solicitud.administradorId());
            Reporte reporte = reportes.buscarPorId(solicitud.reporteId())
                    .orElseThrow(() -> noEncontrado("No se encontró el reporte"));
            if (reporte.estado() == Reporte.EstadoReporte.ABIERTO) {
                reporte = reporte.iniciarRevision(administrador);
            }
            Sesion sesion = buscarSesion(reporte.sesion().id());
            if (sesion.estado() != Sesion.EstadoSesion.DISPUTADA) {
                throw conflicto("La sesión ya no está en disputa");
            }
            if (solicitud.resolucion() == Reporte.Resolucion.DESCARTAR_REANUDAR
                    && sesion.estadoPrevioDisputa() == Sesion.EstadoSesion.EXPIRADA) {
                throw conflicto(
                        "Una sesión expirada debe cerrarse con una decisión administrativa");
            }
            OffsetDateTime ahora = reloj.ahora();
            Sesion resuelta;
            Reporte cerrado;
            ExcedentePendiente excedente = null;
            switch (solicitud.resolucion()) {
                case DESCARTAR_REANUDAR -> {
                    resuelta = sesion.restaurarEstadoPrevioDisputa();
                    cerrado = reporte.descartar(
                            administrador,
                            solicitud.motivo(),
                            ahora,
                            resuelta
                    );
                }
                case COMPLETAR -> {
                    resuelta = sesion.completarPorAdministrador(administrador.getId());
                    cerrado = reporte.resolver(
                            administrador,
                            solicitud.resolucion(),
                            null,
                            solicitud.motivo(),
                            ahora,
                            resuelta
                    );
                    excedente = liquidarPorResolucion(
                            sesion,
                            reporte,
                            administrador,
                            sesion.oferta().duracionHoras(),
                            solicitud.motivo(),
                            ahora
                    );
                }
                case CANCELAR_LIBERAR -> {
                    resuelta = sesion.cancelarPorAdministrador(administrador.getId(), ahora);
                    cerrado = reporte.resolver(
                            administrador,
                            solicitud.resolucion(),
                            null,
                            solicitud.motivo(),
                            ahora,
                            resuelta
                    );
                    liquidarPorResolucion(
                            sesion,
                            reporte,
                            administrador,
                            BigDecimal.ZERO,
                            solicitud.motivo(),
                            ahora
                    );
                }
                case AJUSTAR_HORAS -> {
                    resuelta = sesion.resolverParcialmente(administrador.getId());
                    cerrado = reporte.resolver(
                            administrador,
                            solicitud.resolucion(),
                            solicitud.horasReconocidas(),
                            solicitud.motivo(),
                            ahora,
                            resuelta
                    );
                    liquidarPorResolucion(
                            sesion,
                            reporte,
                            administrador,
                            solicitud.horasReconocidas(),
                            solicitud.motivo(),
                            ahora
                    );
                }
                default -> throw new IllegalStateException(
                        "Decisión de reporte no soportada");
            }
            resuelta = sesiones.guardar(resuelta);
            cerrado = reportes.guardar(cerrado);
            if (solicitud.resolucion() == Reporte.Resolucion.COMPLETAR) {
                pasaporte.actualizarCredencialPorSesion(resuelta);
            } else if (solicitud.resolucion() == Reporte.Resolucion.AJUSTAR_HORAS
                    && solicitud.horasReconocidas().signum() > 0) {
                pasaporte.actualizarCredencialPorResolucion(
                        resuelta,
                        solicitud.horasReconocidas()
                );
            }
            return new ResolucionReporte(cerrado, excedente);
        });
        if (resultado.excedente() != null) {
            notificadorTope.notificarExcedente(
                    resultado.excedente().personaId(),
                    resultado.excedente().horas()
            );
        }
        return resultado.reporte();
    }

    private ExcedentePendiente liquidar(Sesion sesion) {
        Oferta oferta = sesion.oferta();
        Billetera aprendizCandidata =
                billeteras.buscarPorPersona(sesion.aprendiz().getId())
                .orElseThrow(() -> noEncontrado("No se encontró la billetera del aprendiz"));
        Billetera destinoCandidato;
        Transaccion.TipoTransaccion tipo;
        switch (oferta.destinoHoras()) {
            case BILLETERA_PROPIA -> {
                tipo = Transaccion.TipoTransaccion.GANADA;
                destinoCandidato = billeteras.buscarPorPersona(oferta.tutor().getId())
                        .orElseThrow(() -> noEncontrado(
                                "No se encontró la billetera del tutor"));
            }
            case FONDO -> {
                tipo = Transaccion.TipoTransaccion.DONADA;
                destinoCandidato = billeteras.buscarSistema(Billetera.TipoBilletera.FONDO)
                        .orElseThrow(() -> noEncontrado(
                                "No está configurada la billetera FONDO"));
            }
            case REGALO -> {
                tipo = Transaccion.TipoTransaccion.DONADA;
                destinoCandidato = billeteras.buscarPorPersona(oferta.receptorRegalo().getId())
                        .orElseThrow(() -> noEncontrado(
                                "No se encontró la billetera del receptor del regalo"));
            }
            default -> throw new IllegalStateException("Destino de horas no soportado");
        }

        Billetera fondoCandidato = tipo == Transaccion.TipoTransaccion.GANADA
                ? billeteras.buscarSistema(Billetera.TipoBilletera.FONDO)
                .orElseThrow(() -> noEncontrado("No está configurada la billetera FONDO"))
                : null;
        List<Billetera> candidatas = new ArrayList<>(
                List.of(aprendizCandidata, destinoCandidato));
        if (fondoCandidato != null) {
            candidatas.add(fondoCandidato);
        }
        Map<Long, Billetera> bloqueadas = bloquearBilleteras(candidatas);
        Billetera aprendiz = bloqueadas.get(aprendizCandidata.getId());
        Billetera destino = bloqueadas.get(destinoCandidato.getId());
        Billetera fondo = fondoCandidato == null
                ? null
                : bloqueadas.get(fondoCandidato.getId());

        String clave = Transaccion.claveLiquidacion(sesion.id());
        Optional<Transaccion> existente = transacciones.buscarPorClaveIdempotencia(clave);
        boolean liquidacionNueva = existente.isEmpty();
        if (liquidacionNueva) {
            Transaccion liquidacion = new Transaccion(
                    null,
                    tipo,
                    oferta.duracionHoras(),
                    aprendiz,
                    destino,
                    sesion,
                    clave,
                    reloj.ahora()
            );
            liquidacion.aplicar();
            billeteras.guardar(aprendiz);
            billeteras.guardar(destino);
            transacciones.guardar(liquidacion);
        } else if (!esMismaTransaccionSesion(
                existente.get(), tipo, sesion, aprendiz, destino)) {
            throw conflicto("La clave de liquidación ya fue utilizada");
        }

        if (tipo == Transaccion.TipoTransaccion.GANADA && liquidacionNueva) {
            return aplicarTope(sesion, destino, fondo);
        }
        return null;
    }

    private ExcedentePendiente liquidarPorResolucion(
            Sesion sesion,
            Reporte reporte,
            Administrador administrador,
            BigDecimal horasReconocidas,
            String motivo,
            OffsetDateTime ahora
    ) {
        if (reporte.id() == null) {
            throw new IllegalStateException(
                    "La resolución financiera requiere un reporte persistido");
        }
        BigDecimal horasLiberadas =
                sesion.oferta().duracionHoras().subtract(horasReconocidas);
        Billetera aprendizCandidata = billeteras.buscarPorPersona(
                        sesion.aprendiz().getId())
                .orElseThrow(() -> noEncontrado(
                        "No se encontró la billetera del aprendiz"));
        Transaccion.TipoTransaccion tipoPago = null;
        Billetera destinoCandidato = null;
        Billetera fondoCandidato = null;
        if (horasReconocidas.signum() > 0) {
            switch (sesion.oferta().destinoHoras()) {
                case BILLETERA_PROPIA -> {
                    tipoPago = Transaccion.TipoTransaccion.GANADA;
                    destinoCandidato = billeteras.buscarPorPersona(
                                    sesion.oferta().tutor().getId())
                            .orElseThrow(() -> noEncontrado(
                                    "No se encontró la billetera del tutor"));
                    fondoCandidato = billeteras.buscarSistema(Billetera.TipoBilletera.FONDO)
                            .orElseThrow(() -> noEncontrado(
                                    "No está configurada la billetera FONDO"));
                }
                case FONDO -> {
                    tipoPago = Transaccion.TipoTransaccion.DONADA;
                    destinoCandidato = billeteras.buscarSistema(Billetera.TipoBilletera.FONDO)
                            .orElseThrow(() -> noEncontrado(
                                    "No está configurada la billetera FONDO"));
                }
                case REGALO -> {
                    tipoPago = Transaccion.TipoTransaccion.DONADA;
                    destinoCandidato = billeteras.buscarPorPersona(
                                    sesion.oferta().receptorRegalo().getId())
                            .orElseThrow(() -> noEncontrado(
                                    "No se encontró la billetera del receptor del regalo"));
                }
                default -> throw new IllegalStateException(
                        "Destino de horas no soportado");
            }
        }
        List<Billetera> candidatas = new ArrayList<>();
        candidatas.add(aprendizCandidata);
        if (destinoCandidato != null) {
            candidatas.add(destinoCandidato);
        }
        if (fondoCandidato != null) {
            candidatas.add(fondoCandidato);
        }
        Map<Long, Billetera> bloqueadas = bloquearBilleteras(candidatas);
        Billetera aprendiz = bloqueadas.get(aprendizCandidata.getId());
        if (horasReconocidas.signum() > 0) {
            Billetera destino = bloqueadas.get(destinoCandidato.getId());
            Transaccion pago = new Transaccion(
                    null,
                    tipoPago,
                    horasReconocidas,
                    aprendiz,
                    destino,
                    sesion,
                    Transaccion.claveResolucionReporte(reporte.id(), tipoPago),
                    ahora,
                    reporte.id(),
                    administrador.getId(),
                    motivo
            );
            pago.aplicar();
            billeteras.guardar(aprendiz);
            billeteras.guardar(destino);
            transacciones.guardar(pago);
            if (tipoPago == Transaccion.TipoTransaccion.GANADA) {
                ExcedentePendiente excedente = aplicarTope(
                        sesion,
                        destino,
                        bloqueadas.get(fondoCandidato.getId()),
                        reporte,
                        administrador,
                        motivo
                );
                if (horasLiberadas.signum() <= 0) {
                    return excedente;
                }
            }
        }
        if (horasLiberadas.signum() > 0) {
            Transaccion liberacion = new Transaccion(
                    null,
                    Transaccion.TipoTransaccion.LIBERACION,
                    horasLiberadas,
                    aprendiz,
                    aprendiz,
                    sesion,
                    Transaccion.claveResolucionReporte(
                            reporte.id(),
                            Transaccion.TipoTransaccion.LIBERACION
                    ),
                    ahora,
                    reporte.id(),
                    administrador.getId(),
                    motivo
            );
            liberacion.aplicar();
            billeteras.guardar(aprendiz);
            transacciones.guardar(liberacion);
        }
        return null;
    }

    private ExcedentePendiente aplicarTope(
            Sesion sesion,
            Billetera tutor,
            Billetera fondo
    ) {
        return aplicarTope(sesion, tutor, fondo, null, null, null);
    }

    private ExcedentePendiente aplicarTope(
            Sesion sesion,
            Billetera tutor,
            Billetera fondo,
            Reporte reporte,
            Administrador administrador,
            String motivo
    ) {
        BigDecimal limite = politicaTope.maximoSaldoDisponible();
        if (limite == null || limite.signum() <= 0) {
            throw new IllegalStateException("El tope de saldo no está configurado");
        }
        BigDecimal excedente = tutor.getSaldoDisponible().subtract(limite);
        if (excedente.signum() <= 0) {
            return null;
        }
        String clave = reporte == null
                ? Transaccion.claveExcedente(sesion.id(), tutor.getId())
                : Transaccion.claveResolucionReporte(
                        reporte.id(),
                        Transaccion.TipoTransaccion.EXCEDENTE
                );
        if (transacciones.buscarPorClaveIdempotencia(clave).isEmpty()) {
            Transaccion transaccion = new Transaccion(
                    null,
                    Transaccion.TipoTransaccion.EXCEDENTE,
                    excedente,
                    tutor,
                    fondo,
                    sesion,
                    clave,
                    reloj.ahora(),
                    reporte == null ? null : reporte.id(),
                    administrador == null ? null : administrador.getId(),
                    motivo
            );
            transaccion.aplicar();
            billeteras.guardar(tutor);
            billeteras.guardar(fondo);
            transacciones.guardar(transaccion);
            return new ExcedentePendiente(tutor.getPersona().getId(), excedente);
        }
        return null;
    }

    private Sesion buscarSesion(Long id) {
        return sesiones.bloquearPorId(id)
                .orElseThrow(() -> noEncontrado("No se encontró la sesión"));
    }

    private SesionResumen resumenSesion(Sesion sesion) {
        return new SesionResumen(
                sesion.id(),
                sesion.oferta().id(),
                sesion.oferta().tutor().getId(),
                sesion.oferta().tutor().getNombre(),
                sesion.aprendiz() == null ? null : sesion.aprendiz().getId(),
                sesion.aprendiz() == null ? null : sesion.aprendiz().getNombre(),
                sesion.oferta().habilidad().nombre(),
                sesion.oferta().duracionHoras(),
                sesion.iniciaEn(),
                sesion.lugarOEnlace(),
                sesion.estado(),
                sesion.prioritaria(),
                sesion.enlaceMeet()
        );
    }

    private static void validarInicioAlcanzado(Sesion sesion, OffsetDateTime ahora) {
        if (sesion.iniciaEn() == null || ahora.isBefore(sesion.iniciaEn())) {
            throw conflicto("La sesión solo puede iniciarse o cerrarse desde la hora acordada");
        }
    }

    private Map<Long, Persona> bloquearParticipantes(Long aprendizId, Long tutorId) {
        validarPersonaId(aprendizId);
        validarPersonaId(tutorId);
        Map<Long, Persona> porId = new HashMap<>();
        List.of(aprendizId, tutorId).stream()
                .distinct()
                .sorted()
                .forEach(id -> porId.put(
                        id,
                        usuarios.bloquearPersonaPorId(id)
                                .orElseThrow(() -> noEncontrado(
                                        "No se encontró la persona participante"))
                ));
        return porId;
    }

    private static void validarPersonaId(Long personaId) {
        if (personaId == null || personaId <= 0) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La persona es obligatoria");
        }
    }

    private Map<Long, Billetera> bloquearBilleteras(List<Billetera> candidatas) {
        List<Long> ids = candidatas.stream()
                .map(Billetera::getId)
                .distinct()
                .sorted()
                .toList();
        List<Billetera> bloqueadas = billeteras.bloquearPorIds(ids);
        if (bloqueadas.size() != ids.size()) {
            throw new IllegalStateException(
                    "No se pudieron bloquear todas las billeteras requeridas");
        }
        Map<Long, Billetera> porId = new HashMap<>();
        for (Billetera billetera : bloqueadas) {
            porId.put(billetera.getId(), billetera);
        }
        return porId;
    }

    private Persona buscarPersona(Long id) {
        return usuarios.buscarPorId(id)
                .filter(Persona.class::isInstance)
                .map(Persona.class::cast)
                .orElseThrow(() -> noEncontrado("No se encontró la persona"));
    }

    private Administrador buscarAdministrador(Long id) {
        return usuarios.buscarPorId(id)
                .filter(Administrador.class::isInstance)
                .map(Administrador.class::cast)
                .orElseThrow(() -> noAutorizado(
                        "El usuario no es administrador"));
    }

    private static boolean actorPresenteQueReporta(
            Persona actor,
            Sesion sesion,
            Sesion.Inasistente inasistente
    ) {
        return mismaPersona(actor, sesion.oferta().tutor())
                && inasistente == Sesion.Inasistente.APRENDIZ
                || mismaPersona(actor, sesion.aprendiz())
                && inasistente == Sesion.Inasistente.TUTOR;
    }

    private static void validarHandshake(ConfirmarHandshake solicitud) {
        if (solicitud == null || solicitud.aprendizId() == null
                || solicitud.sesionId() == null
                || (solicitud.token() == null) == (solicitud.codigoCorto() == null)) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "Indica sesión, aprendiz y exactamente un token o código");
        }
        if (solicitud.token() != null && solicitud.token().isBlank()
                || solicitud.codigoCorto() != null
                && !solicitud.codigoCorto().matches("[0-9]{6}")) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El token o código tiene un formato inválido");
        }
        boolean aportaEvidencia = solicitud.foto() != null || solicitud.latitud() != null
                || solicitud.longitud() != null;
        if (aportaEvidencia && !solicitud.consienteEvidencia()) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La foto o ubicación requiere consentimiento");
        }
        if (solicitud.foto() != null && (solicitud.tipoContenidoFoto() == null
                || solicitud.tipoContenidoFoto().isBlank())) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La foto requiere un tipo de contenido");
        }
        if (solicitud.foto() != null && solicitud.foto().length == 0) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La foto no puede estar vacía");
        }
        if (solicitud.foto() == null && solicitud.tipoContenidoFoto() != null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El tipo de contenido solo se informa junto con una foto");
        }
    }

    private static boolean esMismaTransaccionSesion(
            Transaccion transaccion,
            Transaccion.TipoTransaccion tipo,
            Sesion sesion,
            Billetera origen,
            Billetera destino
    ) {
        return transaccion.tipo() == tipo
                && transaccion.sesion() != null
                && Objects.equals(transaccion.sesion().id(), sesion.id())
                && transaccion.horas().compareTo(sesion.oferta().duracionHoras()) == 0
                && mismaBilletera(transaccion.billeteraOrigen(), origen)
                && mismaBilletera(transaccion.billeteraDestino(), destino);
    }

    private static boolean mismaBilletera(Billetera primera, Billetera segunda) {
        return primera == segunda
                || primera != null && segunda != null
                && primera.getId() != null && primera.getId().equals(segunda.getId());
    }

    private static String sha256(String valor) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(valor.getBytes(StandardCharsets.UTF_8))
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
    }

    private static boolean mismaPersona(Persona primera, Persona segunda) {
        return primera == segunda
                || primera != null && segunda != null
                && primera.getId() != null && primera.getId().equals(segunda.getId());
    }

    private static ErrorAplicacionException noEncontrado(String mensaje) {
        return error(ErrorAplicacionException.Codigo.NO_ENCONTRADO, mensaje);
    }

    private static ErrorAplicacionException noAutorizado(String mensaje) {
        return error(ErrorAplicacionException.Codigo.NO_AUTORIZADO, mensaje);
    }

    private static ErrorAplicacionException conflicto(String mensaje) {
        return error(ErrorAplicacionException.Codigo.CONFLICTO, mensaje);
    }

    private static ErrorAplicacionException error(
            ErrorAplicacionException.Codigo codigo,
            String mensaje
    ) {
        return new ErrorAplicacionException(codigo, mensaje);
    }

    private record ConfirmacionFin(Sesion sesion, ExcedentePendiente excedente) {
    }

    private record ResolucionReporte(Reporte reporte, ExcedentePendiente excedente) {
    }

    private record ExcedentePendiente(Long personaId, BigDecimal horas) {
    }
}
