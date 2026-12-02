package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.CatalogoUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.Reloj;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioHabilidad;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioOferta;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioQuererAprender;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioSesion;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioUsuario;
import com.bancotiempo.pasaportesaberes.application.port.out.UnidadDeTrabajo;
import com.bancotiempo.pasaportesaberes.domain.model.Habilidad;
import com.bancotiempo.pasaportesaberes.domain.model.Oferta;
import com.bancotiempo.pasaportesaberes.domain.model.Persona;
import com.bancotiempo.pasaportesaberes.domain.model.QuererAprender;
import com.bancotiempo.pasaportesaberes.domain.model.QuererAprenderId;
import com.bancotiempo.pasaportesaberes.domain.model.Sesion;

import java.util.List;
import java.util.Objects;

public final class CatalogoService implements CatalogoUseCases {
    private final RepositorioUsuario usuarios;
    private final RepositorioHabilidad habilidades;
    private final RepositorioOferta ofertas;
    private final RepositorioSesion sesiones;
    private final RepositorioQuererAprender intereses;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Reloj reloj;

    public CatalogoService(
            RepositorioUsuario usuarios,
            RepositorioHabilidad habilidades,
            RepositorioOferta ofertas,
            RepositorioSesion sesiones,
            RepositorioQuererAprender intereses,
            UnidadDeTrabajo unidadDeTrabajo,
            Reloj reloj
    ) {
        this.usuarios = Objects.requireNonNull(usuarios);
        this.habilidades = Objects.requireNonNull(habilidades);
        this.ofertas = Objects.requireNonNull(ofertas);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.intereses = Objects.requireNonNull(intereses);
        this.unidadDeTrabajo = Objects.requireNonNull(unidadDeTrabajo);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public Oferta publicarOferta(PublicarOferta solicitud) {
        if (solicitud == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "Los datos de la oferta son obligatorios");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            Persona tutor = buscarPersona(solicitud.tutorId());
            tutor.validarPuedeParticipar(reloj.ahora());
            Habilidad habilidad = habilidades.buscarPorId(solicitud.habilidadId())
                    .orElseThrow(() -> noEncontrado("No se encontró la habilidad"));
            Persona receptor = solicitud.receptorRegaloId() == null
                    ? null
                    : buscarPersona(solicitud.receptorRegaloId());
            Oferta oferta = new Oferta(
                    null,
                    tutor,
                    habilidad,
                    solicitud.descripcion(),
                    solicitud.duracionHoras(),
                    solicitud.modalidad(),
                    solicitud.barrio(),
                    solicitud.destinoHoras(),
                    receptor,
                    true,
                    reloj.ahora()
            );
            return ofertas.guardar(oferta);
        });
    }

    @Override
    public List<CatalogoUseCases.HabilidadPublica> listarHabilidades() {
        return habilidades.listarTodas().stream()
                .map(habilidad -> new CatalogoUseCases.HabilidadPublica(
                        habilidad.id(),
                        habilidad.nombre(),
                        habilidad.categoria()))
                .toList();
    }

    @Override
    public CatalogoUseCases.HabilidadPublica registrarHabilidad(
            CatalogoUseCases.NuevaHabilidad solicitud
    ) {
        if (solicitud == null
                || solicitud.nombre() == null
                || solicitud.nombre().isBlank()
                || solicitud.categoria() == null
                || solicitud.categoria().isBlank()) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El nombre y la categoría del saber son obligatorios");
        }
        String nombre = solicitud.nombre().trim();
        if (habilidades.existePorNombreIgnorandoMayusculas(nombre)) {
            throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                    "Ya existe una habilidad con ese nombre");
        }
        Habilidad guardada = habilidades.guardar(
                new Habilidad(
                        null,
                        nombre,
                        solicitud.categoria().trim()));
        return new CatalogoUseCases.HabilidadPublica(
                guardada.id(),
                guardada.nombre(),
                guardada.categoria());
    }

    @Override
    public Sesion crearSesion(CrearSesion solicitud) {
        if (solicitud == null || solicitud.iniciaEn() == null
                || !solicitud.iniciaEn().isAfter(reloj.ahora())) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La sesión debe programarse para una fecha futura");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            Persona actor = usuarios.bloquearPersonaPorId(solicitud.tutorId())
                    .orElseThrow(() -> noEncontrado("No se encontró la persona"));
            actor.validarPuedeParticipar(reloj.ahora());
            Oferta oferta = ofertas.buscarPorId(solicitud.ofertaId())
                    .orElseThrow(() -> noEncontrado("No se encontró la oferta"));
            if (!mismaPersona(actor, oferta.tutor())) {
                throw error(ErrorAplicacionException.Codigo.NO_AUTORIZADO,
                        "Solo el tutor dueño puede crear sesiones para su oferta");
            }
            if (!oferta.activa()) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "No se pueden crear sesiones desde una oferta inactiva");
            }
            ValidadorAgenda.validarSinCruce(
                    sesiones.listarPorPersona(actor.getId()),
                    null,
                    solicitud.iniciaEn(),
                    oferta.duracionHoras()
            );
            return sesiones.guardar(new Sesion(
                    null,
                    oferta,
                    null,
                    solicitud.iniciaEn(),
                    solicitud.lugarOEnlace(),
                    Sesion.EstadoSesion.PROGRAMADA,
                    null,
                    null,
                    null,
                    0,
                    reloj.ahora()
            ));
        });
    }

    @Override
    public Sesion solicitarTutoria(SolicitarTutoria solicitud) {
        if (solicitud == null || solicitud.ofertaId() == null
                || solicitud.ofertaId() <= 0) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La oferta que quieres solicitar es obligatoria");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            if (solicitud.personaId() == null || solicitud.personaId() <= 0) {
                throw error(ErrorAplicacionException.Codigo.VALIDACION,
                        "El aprendiz de la solicitud es obligatorio");
            }
            Persona aprendiz = usuarios.bloquearPersonaPorId(solicitud.personaId())
                    .orElseThrow(() -> noEncontrado("No se encontró la persona"));
            aprendiz.validarPuedeParticipar(reloj.ahora());
            Oferta oferta = ofertas.buscarPorId(solicitud.ofertaId())
                    .orElseThrow(() -> noEncontrado("No se encontró la oferta"));
            if (!oferta.activa()) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "No se pueden solicitar tutorías desde una oferta inactiva");
            }
            if (mismaPersona(aprendiz, oferta.tutor())) {
                throw error(ErrorAplicacionException.Codigo.VALIDACION,
                        "No puedes solicitar tu propia tutoría");
            }
            oferta.tutor().validarPuedeParticipar(reloj.ahora());
            boolean solicitudPendiente = sesiones.listarPorPersona(aprendiz.getId()).stream()
                    .anyMatch(sesion -> Objects.equals(sesion.oferta().id(), oferta.id())
                            && (sesion.estado() == Sesion.EstadoSesion.SOLICITADA
                            || sesion.estado() == Sesion.EstadoSesion.HORARIO_PROPUESTO));
            if (solicitudPendiente) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "Ya tienes una solicitud pendiente para esta tutoría");
            }
            return sesiones.guardar(new Sesion(
                    null,
                    oferta,
                    aprendiz,
                    null,
                    null,
                    Sesion.EstadoSesion.SOLICITADA,
                    null,
                    null,
                    null,
                    0,
                    reloj.ahora()
            ));
        });
    }

    @Override
    public QuererAprender registrarSolicitudAprendizaje(
            RegistrarSolicitudAprendizaje solicitud
    ) {
        if (solicitud == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "Los datos de la solicitud son obligatorios");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            Persona persona = buscarPersona(solicitud.personaId());
            persona.validarPuedeParticipar(reloj.ahora());
            Habilidad habilidad = habilidades.buscarPorId(solicitud.habilidadId())
                    .orElseThrow(() -> noEncontrado("No se encontró la habilidad"));
            QuererAprenderId id = new QuererAprenderId(persona.getId(), habilidad.id());
            if (intereses.buscarPorId(id).isPresent()) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "La persona ya registró que quiere aprender esta habilidad");
            }
            return intereses.guardar(QuererAprender.crear(persona, habilidad, reloj.ahora()));
        });
    }

    private Persona buscarPersona(Long id) {
        return usuarios.buscarPorId(id)
                .filter(Persona.class::isInstance)
                .map(Persona.class::cast)
                .orElseThrow(() -> noEncontrado("No se encontró la persona"));
    }

    private static boolean mismaPersona(Persona primera, Persona segunda) {
        return primera == segunda
                || primera != null && segunda != null
                && primera.getId() != null && primera.getId().equals(segunda.getId());
    }

    private static ErrorAplicacionException noEncontrado(String mensaje) {
        return error(ErrorAplicacionException.Codigo.NO_ENCONTRADO, mensaje);
    }

    private static ErrorAplicacionException error(
            ErrorAplicacionException.Codigo codigo,
            String mensaje
    ) {
        return new ErrorAplicacionException(codigo, mensaje);
    }
}
