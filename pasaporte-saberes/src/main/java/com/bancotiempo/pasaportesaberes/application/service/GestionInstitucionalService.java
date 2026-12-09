package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.GestionInstitucionalUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.HasheadorContrasena;
import com.bancotiempo.pasaportesaberes.application.port.out.Reloj;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioAval;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioCredencial;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioUsuario;
import com.bancotiempo.pasaportesaberes.application.port.out.UnidadDeTrabajo;
import com.bancotiempo.pasaportesaberes.domain.model.Administrador;
import com.bancotiempo.pasaportesaberes.domain.model.Aval;
import com.bancotiempo.pasaportesaberes.domain.model.Credencial;
import com.bancotiempo.pasaportesaberes.domain.model.EntidadAliada;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class GestionInstitucionalService implements GestionInstitucionalUseCases {
    private static final int LONGITUD_MINIMA_CONTRASENA = 8;

    private final RepositorioUsuario usuarios;
    private final RepositorioCredencial credenciales;
    private final RepositorioAval avales;
    private final HasheadorContrasena contrasenas;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Reloj reloj;

    public GestionInstitucionalService(
            RepositorioUsuario usuarios,
            RepositorioCredencial credenciales,
            RepositorioAval avales,
            HasheadorContrasena contrasenas,
            UnidadDeTrabajo unidadDeTrabajo,
            Reloj reloj
    ) {
        this.usuarios = Objects.requireNonNull(usuarios);
        this.credenciales = Objects.requireNonNull(credenciales);
        this.avales = Objects.requireNonNull(avales);
        this.contrasenas = Objects.requireNonNull(contrasenas);
        this.unidadDeTrabajo = Objects.requireNonNull(unidadDeTrabajo);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public EntidadAliada crearEntidad(NuevaEntidad solicitud) {
        if (solicitud == null || solicitud.administradorId() == null
                || vacio(solicitud.nombre()) || vacio(solicitud.correo())
                || vacio(solicitud.contrasena()) || vacio(solicitud.tipoEntidad())
                || vacio(solicitud.codigoInstitucional())) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "Todos los datos de la entidad son obligatorios");
        }
        if (solicitud.contrasena().length() < LONGITUD_MINIMA_CONTRASENA) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La contraseña debe tener al menos "
                            + LONGITUD_MINIMA_CONTRASENA + " caracteres");
        }
        String correo = solicitud.correo().trim();
        String codigo = solicitud.codigoInstitucional().trim();
        return unidadDeTrabajo.ejecutar(() -> {
            buscarAdministrador(solicitud.administradorId());
            if (usuarios.existeCorreo(correo)) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "Ya existe una cuenta con ese correo");
            }
            if (usuarios.existeCodigoInstitucional(codigo)) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "Ya existe una entidad con ese código institucional");
            }
            EntidadAliada entidad = new EntidadAliada(
                    null,
                    solicitud.nombre().trim(),
                    correo,
                    contrasenas.hashear(solicitud.contrasena()),
                    reloj.ahora(),
                    solicitud.tipoEntidad().trim(),
                    codigo
            );
            return usuarios.guardarEntidad(entidad);
        });
    }

    @Override
    public List<EntidadAliada> listarEntidades(Long administradorId) {
        validarAdministradorId(administradorId);
        buscarAdministrador(administradorId);
        return usuarios.listarEntidades().stream()
                .sorted(Comparator.comparing(EntidadAliada::getNombre,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public int eliminarEntidad(Long administradorId, Long entidadId) {
        validarAdministradorId(administradorId);
        if (entidadId == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "La entidad es obligatoria");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            buscarAdministrador(administradorId);
            usuarios.buscarPorId(entidadId)
                    .filter(EntidadAliada.class::isInstance)
                    .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_ENCONTRADO,
                            "No se encontró la entidad aliada"));
            // Los avales dependen de la entidad: se eliminan primero.
            int avalesEliminados = avales.eliminarPorEntidad(entidadId);
            usuarios.eliminarEntidad(entidadId);
            return avalesEliminados;
        });
    }

    @Override
    public CredencialConAvales consultarCredencial(
            Long administradorId,
            String codigoVerificacion
    ) {
        validarAdministradorId(administradorId);
        if (vacio(codigoVerificacion)) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El código de verificación es obligatorio");
        }
        buscarAdministrador(administradorId);
        Credencial credencial = credenciales.buscarPorCodigo(codigoVerificacion.trim())
                .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_ENCONTRADO,
                        "No se encontró una credencial con ese código"));
        return new CredencialConAvales(
                credencial,
                avales.listarPorCredencial(credencial.id())
        );
    }

    @Override
    public Aval emitirAval(EmitirAval solicitud) {
        if (solicitud == null || solicitud.administradorId() == null
                || solicitud.entidadId() == null || solicitud.credencialId() == null
                || solicitud.fecha() == null || solicitud.vigenciaHasta() == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "Los datos del aval están incompletos");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            buscarAdministrador(solicitud.administradorId());
            EntidadAliada entidad = usuarios.buscarPorId(solicitud.entidadId())
                    .filter(EntidadAliada.class::isInstance)
                    .map(EntidadAliada.class::cast)
                    .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_ENCONTRADO,
                            "No se encontró la entidad aliada"));
            Credencial credencial = credenciales.buscarPorId(solicitud.credencialId())
                    .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_ENCONTRADO,
                            "No se encontró la credencial"));
            LocalDate hoy = reloj.hoy();
            if (solicitud.fecha().isAfter(hoy)) {
                throw error(ErrorAplicacionException.Codigo.VALIDACION,
                        "La fecha de emisión del aval no puede ser futura");
            }
            if (solicitud.vigenciaHasta().isBefore(hoy)) {
                throw error(ErrorAplicacionException.Codigo.VALIDACION,
                        "La vigencia del aval debe llegar al menos hasta hoy");
            }
            Aval existente = avales.buscarPorEntidadYCredencial(
                    entidad.getId(), credencial.id()).orElse(null);
            if (existente != null && existente.estado() == Aval.EstadoAval.VIGENTE
                    && existente.estaVigenteEn(hoy)) {
                throw error(ErrorAplicacionException.Codigo.CONFLICTO,
                        "La entidad ya emitió un aval vigente para esta credencial");
            }
            // La base de datos admite un solo aval por entidad y credencial:
            // si ya existe uno revocado o vencido, se renueva ese mismo registro.
            Aval aval = new Aval(
                    existente == null ? null : existente.id(),
                    entidad,
                    credencial,
                    solicitud.fecha(),
                    solicitud.vigenciaHasta(),
                    Aval.EstadoAval.VIGENTE
            );
            return avales.guardar(aval);
        });
    }

    @Override
    public Aval revocarAval(Long administradorId, Long avalId) {
        validarAdministradorId(administradorId);
        if (avalId == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El aval es obligatorio");
        }
        return unidadDeTrabajo.ejecutar(() -> {
            buscarAdministrador(administradorId);
            Aval aval = avales.buscarPorId(avalId)
                    .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_ENCONTRADO,
                            "No se encontró el aval"));
            if (aval.estado() == Aval.EstadoAval.REVOCADO) {
                return aval;
            }
            return avales.guardar(aval.revocar());
        });
    }

    private Administrador buscarAdministrador(Long id) {
        return usuarios.buscarPorId(id)
                .filter(Administrador.class::isInstance)
                .map(Administrador.class::cast)
                .orElseThrow(() -> error(ErrorAplicacionException.Codigo.NO_AUTORIZADO,
                        "El usuario no es administrador"));
    }

    private static void validarAdministradorId(Long administradorId) {
        if (administradorId == null) {
            throw error(ErrorAplicacionException.Codigo.VALIDACION,
                    "El administrador es obligatorio");
        }
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static ErrorAplicacionException error(
            ErrorAplicacionException.Codigo codigo,
            String mensaje
    ) {
        return new ErrorAplicacionException(codigo, mensaje);
    }
}
