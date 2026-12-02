package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.persistence;

import com.bancotiempo.pasaportesaberes.domain.model.AvatarPerfil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "usuario")
public class UsuarioJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo", nullable = false, length = 10)
    private String tipo;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "correo", nullable = false, length = 160)
    private String correo;

    @Column(name = "contrasena_hash", nullable = false, length = 100)
    private String contrasenaHash;

    @Column(name = "habeas_data_en", nullable = false)
    private OffsetDateTime habeasDataEn;

    @Column(name = "foto_perfil_ruta", length = 255)
    private String fotoPerfilRuta;

    @Column(name = "avatar_perfil", length = 12)
    @Enumerated(EnumType.STRING)
    private AvatarPerfil avatarPerfil;

    protected UsuarioJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasenaHash() {
        return contrasenaHash;
    }

    public void setContrasenaHash(String contrasenaHash) {
        this.contrasenaHash = contrasenaHash;
    }

    public OffsetDateTime getHabeasDataEn() {
        return habeasDataEn;
    }

    public void setHabeasDataEn(OffsetDateTime habeasDataEn) {
        this.habeasDataEn = habeasDataEn;
    }

    public String getFotoPerfilRuta() {
        return fotoPerfilRuta;
    }

    public void setFotoPerfilRuta(String fotoPerfilRuta) {
        this.fotoPerfilRuta = fotoPerfilRuta;
    }

    public AvatarPerfil getAvatarPerfil() {
        return avatarPerfil;
    }

    public void setAvatarPerfil(AvatarPerfil avatarPerfil) {
        this.avatarPerfil = avatarPerfil;
    }
}
