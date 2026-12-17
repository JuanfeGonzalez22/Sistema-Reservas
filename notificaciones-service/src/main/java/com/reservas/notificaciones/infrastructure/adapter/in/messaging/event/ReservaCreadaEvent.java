package com.reservas.notificaciones.infrastructure.adapter.in.messaging.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservaCreadaEvent(Long reservaId, Long clienteId) {
}
