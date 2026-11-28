package com.secret.blefegame.infra.websocket.dto;

import com.secret.blefegame.domain.evento.EventoDominio;

import java.util.Objects;

public record EventoMensagem(String tipo, EventoDominio dados) {

    public static EventoMensagem de(EventoDominio evento) {
        Objects.requireNonNull(evento, "evento nao pode ser nulo");

        String tipo = evento.getClass().getSimpleName();

        return new EventoMensagem(tipo, evento);
    }
}