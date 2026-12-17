package com.reservas.notificaciones.domain.port.out;

import com.reservas.notificaciones.domain.model.Notificacion;

import java.util.List;
import java.util.Optional;

public interface NotificacionRepositoryPort {

    Notificacion guardar(Notificacion notificacion);

    Optional<Long> buscarClientesPorReservaId(Long reservaId);

    List<Notificacion> listarPorClienteId(Long clienteId);
}
