package com.reservas.notificaciones.infrastructure.adapter.out.persistence;

import com.reservas.notificaciones.domain.model.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificacionJpaRepository extends JpaRepository<NotificacionEntity, Long> {

    Optional<NotificacionEntity> findFirstByReservaIdOrderByIdAsc(Long reservaId);

    List<NotificacionEntity> findByClienteIdOrderByIdDesc(Long clienteId);
}
