package com.reservas.notificaciones.application.service;

import com.reservas.notificaciones.domain.model.Notificacion;
import com.reservas.notificaciones.domain.model.TipoNotificacion;
import com.reservas.notificaciones.domain.port.in.NotificacionUseCase;
import com.reservas.notificaciones.domain.port.out.NotificacionRepositoryPort;
import com.reservas.notificaciones.domain.port.out.NotificadoPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class NotificacionService implements NotificacionUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);
    private final NotificacionRepositoryPort notificacionRepositoryPort;
    private final NotificadoPort notificadoPort;

    public NotificacionService(NotificacionRepositoryPort notificacionRepositoryPort,  NotificadoPort notificadoPort) {
        this.notificacionRepositoryPort = notificacionRepositoryPort;
        this.notificadoPort = notificadoPort;
    }

    @Override
    @Transactional
    public void notificarReservaCreada(Long reservaId, Long clienteId) {
        crear(reservaId, clienteId, TipoNotificacion.RESERVA_CREADA,
                "Tu reserva #" + reservaId + " fue creada. Estamos procesando el pago.");
    }

    private void crear(Long reservaId, Long clienteId, TipoNotificacion tipoNotificacion, String mensaje){
        Notificacion notificacion = new Notificacion(reservaId, clienteId, tipoNotificacion,  mensaje);
        Notificacion guardada = notificacionRepositoryPort.guardar(notificacion);
        notificadoPort.enviar(guardada);
    }

    @Override
    @Transactional
    public void notificarPagoAprobado(Long reservaId) {
        Optional<Long> clienteId = notificacionRepositoryPort.buscarClientesPorReservaId(reservaId);

        if(clienteId.isEmpty()){
            log.warn("PagoAprobado de la reserva {} sin registro previo del cliente. Se ignora.", reservaId);
            return;
        }

        crear(reservaId, clienteId.get(), TipoNotificacion.PAGO_APROBADO,
                "Tu reserva #" + reservaId + " fue confirmada. El pago se proceso correctamente.");
    }

    @Override
    @Transactional
    public void notificarPagoRechazado(Long reservaId, String motivo) {
        Optional<Long> clienteId = notificacionRepositoryPort.buscarClientesPorReservaId(reservaId);

        if(clienteId.isEmpty()){
            log.warn("PagoRechazado de la reserva {} sin registro previo del cliente. Se ignora.", reservaId);
            return;
        }
         crear(reservaId, clienteId.get(), TipoNotificacion.PAGO_RECHAZADO,
                 "Tu reserva #" + reservaId + " fue rechazada. Motivo del pago: " +  motivo);

    }

    @Override
    @Transactional
    public List<Notificacion> listarPorClienteId(Long clienteId) {
        return notificacionRepositoryPort.listarPorClienteId(clienteId);
    }
}
