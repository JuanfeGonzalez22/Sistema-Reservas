package com.reservas.reservas.infrastructure.adapter.in.messaging.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PagoRechazadoEvent(Long reservaId, String motivo) {
}

