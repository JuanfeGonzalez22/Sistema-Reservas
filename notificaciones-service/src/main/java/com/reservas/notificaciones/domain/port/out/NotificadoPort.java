package com.reservas.notificaciones.domain.port.out;

import com.reservas.notificaciones.domain.model.Notificacion;

public interface NotificadoPort {
    void enviar(Notificacion notificacion);
}
