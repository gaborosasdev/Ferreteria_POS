
package com.ferreteria.chat.model;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "message", schema = "hardware_store")
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false)
    private Long conversacionId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false,
            columnDefinition = "hardware_store.message_role")
    private RolMensaje rol;

    @Column(name = "sender_user_id")
    private Long remitenteId;

    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String contenido;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadatos = new HashMap<>();

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime fechaEnvio;

    public Mensaje() {
    }

    @PrePersist
    public void antesDeGuardar() {
        if (fechaEnvio == null) {
            fechaEnvio = OffsetDateTime.now();
        }

        if (metadatos == null) {
            metadatos = new HashMap<>();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getConversacionId() {
        return conversacionId;
    }

    public void setConversacionId(Long conversacionId) {
        this.conversacionId = conversacionId;
    }

    public RolMensaje getRol() {
        return rol;
    }

    public void setRol(RolMensaje rol) {
        this.rol = rol;
    }

    public Long getRemitenteId() {
        return remitenteId;
    }

    public void setRemitenteId(Long remitenteId) {
        this.remitenteId = remitenteId;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public Map<String, Object> getMetadatos() {
        return metadatos;
    }

    public void setMetadatos(Map<String, Object> metadatos) {
        this.metadatos = metadatos;
    }

    public OffsetDateTime getFechaEnvio() {
        return fechaEnvio;
    }
}
