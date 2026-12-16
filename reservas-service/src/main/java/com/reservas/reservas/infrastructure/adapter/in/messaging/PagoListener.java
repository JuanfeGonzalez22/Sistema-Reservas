package com.reservas.reservas.infrastructure.adapter.in.messaging;

import com.reservas.reservas.domain.port.in.ReservaUseCase;
import com.reservas.reservas.infrastructure.adapter.in.messaging.event.PagoAprobadoEvent;
import com.reservas.reservas.infrastructure.adapter.in.messaging.event.PagoRechazadoEvent;
import com.reservas.reservas.infrastructure.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PagoListener {

    private static final Logger log = LoggerFactory.getLogger(PagoListener.class);

    private final ReservaUseCase reservaUseCase;

    public PagoListener(ReservaUseCase reservaUseCase) {
        this.reservaUseCase = reservaUseCase;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_PAGO_APROBADO)
    public void recibirAprobado(PagoAprobadoEvent evento) {
        log.info("Pago aprobado para reserva {} (pagoId={})",
                evento.reservaId(), evento.pagoId());

        reservaUseCase.confirmarPorPago(evento.reservaId());
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_PAGO_RECHAZADO)
    public void pagoRechazado(PagoRechazadoEvent evento){
        log.info("Pago rechazado para reserva {}: {}",
                evento.reservaId(), evento.motivo());

        reservaUseCase.rechazarPorPago(evento.reservaId(), evento.motivo());
    }
}

