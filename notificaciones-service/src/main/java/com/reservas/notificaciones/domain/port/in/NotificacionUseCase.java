package com.reservas.notificaciones.domain.port.in;

import com.reservas.notificaciones.domain.model.Notificacion;

import java.util.List;

public interface NotificacionUseCase {

    void notificarReservaCreada(Long reservaId, Long clienteId);

    void notificarPagoAprobado(Long reservaId);

    void notificarPagoRechazado(Long reservaId, String motivo);

    List<Notificacion> listarPorClienteId(Long clienteId);
}
