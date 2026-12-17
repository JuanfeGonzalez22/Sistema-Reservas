package com.reservas.notificaciones.infrastructure.adapter.in.rest;

import com.reservas.notificaciones.domain.model.Notificacion;
import com.reservas.notificaciones.domain.port.in.NotificacionUseCase;
import com.reservas.notificaciones.infrastructure.adapter.in.rest.dto.NotificacionDTO.NotificacionResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notificaciones")
public class NotificacionController {

    private final NotificacionUseCase notificacionUseCase;

    public NotificacionController(NotificacionUseCase notificacionUseCase) {
        this.notificacionUseCase = notificacionUseCase;
    }

    @GetMapping("/mis-notificaciones")
    public List<NotificacionResponse> misNotificaciones(@AuthenticationPrincipal Jwt jwt) {
        Long usuarioId = ((Number) jwt.getClaim("id")).longValue();

        return notificacionUseCase.listarPorClienteId(usuarioId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private NotificacionResponse toResponse(Notificacion notificacion) {
        return new NotificacionResponse(
                notificacion.getId(),
                notificacion.getReservaId(),
                notificacion.getTipo().name(),
                notificacion.getMensaje(),
                notificacion.getFechaCreacion()
        );
    }

}
