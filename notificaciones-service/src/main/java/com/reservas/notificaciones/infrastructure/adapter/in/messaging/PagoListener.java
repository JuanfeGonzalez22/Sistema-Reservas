package com.reservas.notificaciones.infrastructure.adapter.in.messaging;

import com.reservas.notificaciones.domain.port.in.NotificacionUseCase;
import com.reservas.notificaciones.infrastructure.adapter.in.messaging.event.PagoAprobadoEvent;
import com.reservas.notificaciones.infrastructure.adapter.in.messaging.event.PagoRechazadoEvent;
import com.reservas.notificaciones.infrastructure.config.RabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PagoListener {

    private final NotificacionUseCase notificacionUseCase;

    public PagoListener(NotificacionUseCase notificacionUseCase) {
        this.notificacionUseCase = notificacionUseCase;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_PAGO_APROBADO)
    public void recibirAprobado(PagoAprobadoEvent event) {
        notificacionUseCase.notificarPagoAprobado(event.reservaId());
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_PAGO_RECHAZADO)
    public void recibirRechazado(PagoRechazadoEvent event) {
        notificacionUseCase.notificarPagoRechazado(
                event.reservaId(),
                event.motivo()
        );
    }
}
