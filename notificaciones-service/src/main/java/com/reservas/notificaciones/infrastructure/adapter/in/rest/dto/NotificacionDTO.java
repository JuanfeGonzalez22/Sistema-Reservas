package com.reservas.notificaciones.infrastructure.adapter.in.rest.dto;

import java.time.LocalDateTime;

public class NotificacionDTO {
    public record NotificacionResponse(Long id,
                                       Long reservaId,
                                       String tipo,
                                       String mensaje,
                                       LocalDateTime fechaCreacion) {
    }
}
