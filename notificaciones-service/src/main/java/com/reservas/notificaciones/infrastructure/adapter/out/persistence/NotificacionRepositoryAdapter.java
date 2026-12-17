package com.reservas.notificaciones.infrastructure.adapter.out.persistence;

import com.reservas.notificaciones.domain.model.Notificacion;
import com.reservas.notificaciones.domain.port.out.NotificacionRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class NotificacionRepositoryAdapter implements NotificacionRepositoryPort {

    private final NotificacionJpaRepository notificacionJpaRepository;

    public NotificacionRepositoryAdapter(NotificacionJpaRepository notificacionJpaRepository) {
        this.notificacionJpaRepository = notificacionJpaRepository;
    }

    @Override
    public Notificacion guardar(Notificacion notificacion) {
        NotificacionEntity entity = toEntity(notificacion);
        NotificacionEntity guardada = notificacionJpaRepository.save(entity);
        return toDomain(guardada);
    }

    @Override
    public Optional<Long> buscarClientesPorReservaId(Long reservaId) {
        return notificacionJpaRepository.findFirstByReservaIdOrderByIdAsc(reservaId)
                .map(NotificacionEntity::getClienteId);
    }

    @Override
    public List<Notificacion> listarPorClienteId(Long clienteId) {
        return notificacionJpaRepository.findByClienteIdOrderByIdDesc(clienteId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private NotificacionEntity toEntity(Notificacion notificacion) {
        NotificacionEntity entity = new NotificacionEntity();
        entity.setId(notificacion.getId());
        entity.setReservaId(notificacion.getReservaId());
        entity.setClienteId(notificacion.getClienteId());
        entity.setTipo(notificacion.getTipo());
        entity.setMensaje(notificacion.getMensaje());
        entity.setFechaCreacion(notificacion.getFechaCreacion());
        return entity;
    }

    private Notificacion toDomain(NotificacionEntity entity) {
        Notificacion notificacion = new Notificacion(
                entity.getReservaId(),
                entity.getClienteId(),
                entity.getTipo(),
                entity.getMensaje());
        notificacion.setId(entity.getId());
        notificacion.setFechaCreacion(entity.getFechaCreacion());
        return notificacion;
    }
}
