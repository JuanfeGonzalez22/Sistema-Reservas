package com.reservas.notificaciones.infrastructure.adapter.in.messaging;

import com.reservas.notificaciones.domain.port.in.NotificacionUseCase;
import com.reservas.notificaciones.infrastructure.adapter.in.messaging.event.ReservaCreadaEvent;
import com.reservas.notificaciones.infrastructure.config.RabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReservaCreadaListener {

    private final NotificacionUseCase notificacionUseCase;

    public ReservaCreadaListener(NotificacionUseCase notificacionUseCase) {
        this.notificacionUseCase = notificacionUseCase;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_RESERVA_CREADA)
    public void recibir(ReservaCreadaEvent evento){
        notificacionUseCase.notificarReservaCreada(
                evento.reservaId(),
                evento.clienteId()
        );
    }

}
