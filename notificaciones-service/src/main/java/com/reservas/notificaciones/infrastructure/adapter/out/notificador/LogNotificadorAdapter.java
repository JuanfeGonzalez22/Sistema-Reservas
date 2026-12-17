package com.reservas.notificaciones.infrastructure.adapter.out.notificador;

import com.reservas.notificaciones.domain.model.Notificacion;
import com.reservas.notificaciones.domain.port.out.NotificadoPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogNotificadorAdapter implements NotificadoPort {

    private static final Logger log = LoggerFactory.getLogger(LogNotificadorAdapter.class);

    @Override
    public void enviar(Notificacion notificacion) {
        log.info("[NOTIFICACION #{}] cliente={} tipo={} :: {}",
                notificacion.getId(),
                notificacion.getClienteId(),
                notificacion.getTipo(),
                notificacion.getMensaje());
    }
}
