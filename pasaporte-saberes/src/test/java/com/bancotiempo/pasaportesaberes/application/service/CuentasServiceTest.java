package com.bancotiempo.pasaportesaberes.application.service;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.bancotiempo.pasaportesaberes.application.port.in.CuentasUseCases;
import com.bancotiempo.pasaportesaberes.application.port.out.AlmacenFotosPerfil;
import com.bancotiempo.pasaportesaberes.application.port.out.GeneradorHmacDocumento;
import com.bancotiempo.pasaportesaberes.application.port.out.GeneradorToken;
import com.bancotiempo.pasaportesaberes.application.port.out.HasheadorContrasena;
import com.bancotiempo.pasaportesaberes.application.port.out.Reloj;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioBilletera;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioTransaccion;
import com.bancotiempo.pasaportesaberes.application.port.out.RepositorioUsuario;
import com.bancotiempo.pasaportesaberes.application.port.out.UnidadDeTrabajo;
import com.bancotiempo.pasaportesaberes.domain.model.Administrador;
import com.bancotiempo.pasaportesaberes.domain.model.AvatarPerfil;
import com.bancotiempo.pasaportesaberes.domain.model.EntidadAliada;
import com.bancotiempo.pasaportesaberes.domain.model.Persona;
import com.bancotiempo.pasaportesaberes.domain.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CuentasServiceTest {
    private final RepositorioUsuario usuarios = mock(RepositorioUsuario.class);
    private final AlmacenFotosPerfil almacenFotosPerfil = mock(AlmacenFotosPerfil.class);
    private final GeneradorToken tokens = mock(GeneradorToken.class);
    private final HasheadorContrasena contrasenas = mock(HasheadorContrasena.class);
    private CuentasService servicio;

    @BeforeEach
    void setUp() {
        servicio = new CuentasService(
                usuarios,
                mock(RepositorioBilletera.class),
                mock(RepositorioTransaccion.class),
                almacenFotosPerfil,
                contrasenas,
                mock(GeneradorHmacDocumento.class),
                tokens,
                new UnidadDeTrabajo() {
                    @Override
                    public <T> T ejecutar(Supplier<T> operacion) {
                        return operacion.get();
                    }
                },
                mock(Reloj.class),
                BigDecimal.ONE
        );
    }

    @Test
    void permiteIniciarSesionAUnaEntidadYDevuelveSuTipoDeCuenta() {
        EntidadAliada entidad = new EntidadAliada(
                17L,
                "Fundación",
                "fundacion@example.com",
                "hash",
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                "EDUCATIVA",
                "INST-17"
        );
        prepararInicioSesion(entidad);

        CuentasUseCases.SesionAutenticada sesion = servicio.iniciarSesion(
                new CuentasUseCases.CredencialesInicioSesion(
                        "fundacion@example.com",
                        "secreto"
                )
        );

        assertThat(sesion.token()).isEqualTo("jwt-17");
        assertThat(sesion.perfil().tipoCuenta()).isEqualTo(CuentasUseCases.TipoCuenta.ENTIDAD);
        assertThat(sesion.perfil().tipoEntidad()).isEqualTo("EDUCATIVA");
        assertThat(sesion.perfil().codigoInstitucional()).isEqualTo("INST-17");
    }

    @Test
    void permiteIniciarSesionAUnAdministradorYDevuelveSuNivelDeAcceso() {
        Administrador administrador = new Administrador(
                23L,
                "Administración",
                "admin@example.com",
                "hash",
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                (short) 2
        );
        prepararInicioSesion(administrador);

        CuentasUseCases.SesionAutenticada sesion = servicio.iniciarSesion(
                new CuentasUseCases.CredencialesInicioSesion(
                        "admin@example.com",
                        "secreto"
                )
        );

        assertThat(sesion.token()).isEqualTo("jwt-23");
        assertThat(sesion.perfil().tipoCuenta()).isEqualTo(CuentasUseCases.TipoCuenta.ADMIN);
        assertThat(sesion.perfil().nivelAcceso()).isEqualTo((short) 2);
    }

    @Test
    void permiteConsultarElPerfilAutenticadoDeUnaEntidad() {
        EntidadAliada entidad = new EntidadAliada(
                17L,
                "Fundación",
                "fundacion@example.com",
                "hash",
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                "EDUCATIVA",
                "INST-17"
        );
        when(usuarios.buscarPorId(17L)).thenReturn(Optional.of(entidad));

        CuentasUseCases.Perfil perfil = servicio.obtenerMiPerfil(17L);

        assertThat(perfil.tipoCuenta()).isEqualTo(CuentasUseCases.TipoCuenta.ENTIDAD);
        assertThat(perfil.correo()).isEqualTo("fundacion@example.com");
    }

    @Test
    void actualizaNombreZonaYEstratoDeUnaPersona() {
        Persona persona = persona();
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(usuarios.guardarPersona(persona)).thenReturn(persona);

        CuentasUseCases.Perfil actualizada = servicio.actualizarMiPerfil(
                42L,
                new CuentasUseCases.ActualizarPerfil(
                        " Ada Lovelace ",
                        Persona.Zona.RURAL,
                        (short) 3
                )
        );

        assertThat(actualizada.nombre()).isEqualTo("Ada Lovelace");
        assertThat(actualizada.zona()).isEqualTo(Persona.Zona.RURAL);
        assertThat(actualizada.estrato()).isEqualTo((short) 3);
    }

    @Test
    void permiteElegirAvatarGenericoSinSubirFoto() {
        Persona persona = persona();
        String rutaAnterior =
                "perfiles/42/11111111-1111-4111-8111-111111111111.png";
        persona.setRutaFotoPerfil(rutaAnterior);
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(usuarios.guardarPersona(persona)).thenReturn(persona);

        CuentasUseCases.Perfil actualizada = servicio.actualizarAvatar(
                42L,
                null,
                null,
                AvatarPerfil.MUJER
        );

        assertThat(actualizada.avatarPerfil()).isEqualTo(AvatarPerfil.MUJER);
        assertThat(actualizada.fotoPerfilUrl()).isNull();
        verify(almacenFotosPerfil, never())
                .guardarFotoPerfil(any(), any(), any());
        verify(almacenFotosPerfil).eliminarFotoPerfil(42L, rutaAnterior);
    }

    @Test
    void guardaLaFotoYDevuelveUnaUrlFirmada() {
        Persona persona = persona();
        String rutaAnterior =
                "perfiles/42/11111111-1111-4111-8111-111111111111.png";
        persona.setRutaFotoPerfil(rutaAnterior);
        byte[] foto = {1, 2, 3};
        String ruta = "perfiles/42/22222222-2222-4222-8222-222222222222.png";
        String url = "https://example.supabase.co/storage/v1/object/sign/evidencias/" + ruta;
        when(usuarios.buscarPorId(42L)).thenReturn(Optional.of(persona));
        when(almacenFotosPerfil.guardarFotoPerfil(42L, foto, "image/png")).thenReturn(ruta);
        when(almacenFotosPerfil.crearUrlFirmada(ruta)).thenReturn(url);
        when(usuarios.guardarPersona(persona)).thenReturn(persona);

        CuentasUseCases.Perfil actualizada = servicio.actualizarAvatar(
                42L,
                foto,
                "image/png",
                AvatarPerfil.HOMBRE
        );

        assertThat(actualizada.avatarPerfil()).isEqualTo(AvatarPerfil.HOMBRE);
        assertThat(actualizada.fotoPerfilUrl()).isEqualTo(url);
        verify(almacenFotosPerfil).guardarFotoPerfil(42L, foto, "image/png");
        verify(almacenFotosPerfil).crearUrlFirmada(ruta);
        var orden = inOrder(usuarios, almacenFotosPerfil);
        orden.verify(usuarios).guardarPersona(persona);
        orden.verify(almacenFotosPerfil).crearUrlFirmada(ruta);
        orden.verify(almacenFotosPerfil).eliminarFotoPerfil(42L, rutaAnterior);
    }

    @Test
    void noPermiteActualizarElPerfilDeUnaEntidadComoPersona() {
        EntidadAliada entidad = new EntidadAliada(
                17L,
                "Fundación",
                "fundacion@example.com",
                "hash",
                OffsetDateTime.parse("2026-01-01T00:00:00Z"),
                "EDUCATIVA",
                "INST-17"
        );
        when(usuarios.buscarPorId(17L)).thenReturn(Optional.of(entidad));

        assertThatThrownBy(() -> servicio.actualizarMiPerfil(
                17L,
                new CuentasUseCases.ActualizarPerfil("Fundación", null, null)
        ))
                .isInstanceOf(ErrorAplicacionException.class)
                .hasMessage("Solo las cuentas de persona pueden actualizar este perfil");
    }

    @Test
    void conservaMensajeGenericoParaCredencialesIncorrectas() {
        when(usuarios.buscarPorCorreo("admin@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.iniciarSesion(
                new CuentasUseCases.CredencialesInicioSesion(
                        "admin@example.com",
                        "incorrecta"
                )
        ))
                .isInstanceOf(ErrorAplicacionException.class)
                .hasMessage("Correo o contraseña incorrectos");
    }

    private void prepararInicioSesion(Usuario usuario) {
        when(usuarios.buscarPorCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(contrasenas.coincide("secreto", "hash")).thenReturn(true);
        when(tokens.generarTokenAcceso(usuario.getId())).thenReturn("jwt-" + usuario.getId());
    }

    private static Persona persona() {
        Persona persona = new Persona();
        persona.setId(42L);
        persona.setNombre("Ada");
        persona.setCorreo("ada@example.com");
        persona.setContrasenaHash("hash");
        persona.setHabeasDataEn(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        persona.setDocHmac("a".repeat(64));
        persona.registrarFechaNacimiento(
                LocalDate.of(1990, 1, 1),
                LocalDate.of(2026, 1, 1)
        );
        return persona;
    }
}
