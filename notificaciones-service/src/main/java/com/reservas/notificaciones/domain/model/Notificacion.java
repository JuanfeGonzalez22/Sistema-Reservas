package com.reservas.notificaciones.domain.model;

import java.time.LocalDateTime;

public class Notificacion {

    private Long id;
    private Long reservaId;
    private Long clienteId;
    private TipoNotificacion tipo;
    private String mensaje;
    private LocalDateTime fechaCreacion;

    public Notificacion(Long reservaId, Long clienteId,
                        TipoNotificacion tipo, String mensaje) {
        this.reservaId = reservaId;
        this.clienteId = clienteId;
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getReservaId() {
        return reservaId;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public TipoNotificacion getTipo() {
        return tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}