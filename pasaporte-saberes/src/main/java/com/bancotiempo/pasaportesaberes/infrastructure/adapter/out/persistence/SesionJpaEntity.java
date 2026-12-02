package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.persistence;

import com.bancotiempo.pasaportesaberes.domain.model.Sesion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.OffsetDateTime;

@Entity
@Table(name = "sesion")
public class SesionJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "oferta_id", nullable = false)
    private Long ofertaId;

    @Column(name = "aprendiz_id")
    private Long aprendizId;

    @Column(name = "inicia_en")
    private OffsetDateTime iniciaEn;

    @Column(name = "lugar_o_enlace", length = 300)
    private String lugarOEnlace;

    @Column(name = "enlace_meet", length = 2048)
    private String enlaceMeet;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 24)
    private Sesion.EstadoSesion estado;

    @Column(name = "fin_conf_tutor_en")
    private OffsetDateTime finConfirmacionTutor;

    @Column(name = "fin_conf_apr_en")
    private OffsetDateTime finConfirmacionAprendiz;

    @Enumerated(EnumType.STRING)
    @Column(name = "inasistente", length = 10)
    private Sesion.Inasistente inasistente;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "creada_en", nullable = false)
    private OffsetDateTime creadaEn;

    @Column(name = "cancelada_en")
    private OffsetDateTime canceladaEn;

    @Column(name = "cancelada_por_id")
    private Long canceladaPorId;

    @Column(name = "inasistencia_reportada_en")
    private OffsetDateTime inasistenciaReportadaEn;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_previo_disputa", length = 24)
    private Sesion.EstadoSesion estadoPrevioDisputa;

    @Column(name = "prioritaria", nullable = false)
    private Boolean prioritaria;

    @Column(name = "sesion_origen_id")
    private Long sesionOrigenId;

    @Column(name = "resuelto_por_admin_id")
    private Long resueltoPorAdminId;

    protected SesionJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public Long getOfertaId() {
        return ofertaId;
    }

    public void setOfertaId(Long ofertaId) {
        this.ofertaId = ofertaId;
    }

    public Long getAprendizId() {
        return aprendizId;
    }

    public void setAprendizId(Long aprendizId) {
        this.aprendizId = aprendizId;
    }

    public OffsetDateTime getIniciaEn() {
        return iniciaEn;
    }

    public void setIniciaEn(OffsetDateTime iniciaEn) {
        this.iniciaEn = iniciaEn;
    }

    public String getLugarOEnlace() {
        return lugarOEnlace;
    }

    public void setLugarOEnlace(String lugarOEnlace) {
        this.lugarOEnlace = lugarOEnlace;
    }

    public String getEnlaceMeet() {
        return enlaceMeet;
    }

    public void setEnlaceMeet(String enlaceMeet) {
        this.enlaceMeet = enlaceMeet;
    }

    public Sesion.EstadoSesion getEstado() {
        return estado;
    }

    public void setEstado(Sesion.EstadoSesion estado) {
        this.estado = estado;
    }

    public OffsetDateTime getFinConfirmacionTutor() {
        return finConfirmacionTutor;
    }

    public void setFinConfirmacionTutor(OffsetDateTime finConfirmacionTutor) {
        this.finConfirmacionTutor = finConfirmacionTutor;
    }

    public OffsetDateTime getFinConfirmacionAprendiz() {
        return finConfirmacionAprendiz;
    }

    public void setFinConfirmacionAprendiz(OffsetDateTime finConfirmacionAprendiz) {
        this.finConfirmacionAprendiz = finConfirmacionAprendiz;
    }

    public Sesion.Inasistente getInasistente() {
        return inasistente;
    }

    public void setInasistente(Sesion.Inasistente inasistente) {
        this.inasistente = inasistente;
    }

    public Long getVersion() {
        return version;
    }

    public OffsetDateTime getCreadaEn() {
        return creadaEn;
    }

    public void setCreadaEn(OffsetDateTime creadaEn) {
        this.creadaEn = creadaEn;
    }

    public OffsetDateTime getCanceladaEn() {
        return canceladaEn;
    }

    public void setCanceladaEn(OffsetDateTime canceladaEn) {
        this.canceladaEn = canceladaEn;
    }

    public Long getCanceladaPorId() {
        return canceladaPorId;
    }

    public void setCanceladaPorId(Long canceladaPorId) {
        this.canceladaPorId = canceladaPorId;
    }

    public OffsetDateTime getInasistenciaReportadaEn() {
        return inasistenciaReportadaEn;
    }

    public void setInasistenciaReportadaEn(OffsetDateTime inasistenciaReportadaEn) {
        this.inasistenciaReportadaEn = inasistenciaReportadaEn;
    }

    public Sesion.EstadoSesion getEstadoPrevioDisputa() {
        return estadoPrevioDisputa;
    }

    public void setEstadoPrevioDisputa(Sesion.EstadoSesion estadoPrevioDisputa) {
        this.estadoPrevioDisputa = estadoPrevioDisputa;
    }

    public boolean isPrioritaria() {
        return Boolean.TRUE.equals(prioritaria);
    }

    public void setPrioritaria(Boolean prioritaria) {
        this.prioritaria = prioritaria;
    }

    public Long getSesionOrigenId() {
        return sesionOrigenId;
    }

    public void setSesionOrigenId(Long sesionOrigenId) {
        this.sesionOrigenId = sesionOrigenId;
    }

    public Long getResueltoPorAdminId() {
        return resueltoPorAdminId;
    }

    public void setResueltoPorAdminId(Long resueltoPorAdminId) {
        this.resueltoPorAdminId = resueltoPorAdminId;
    }
}
