package com.secret.blefegame.infra.websocket.dto;

import com.secret.blefegame.domain.Voto;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AcaoMensagem(
        @NotNull TipoAcao tipo,
        UUID alvoId,
        Integer indice,
        Voto voto,
        Boolean aceitar) {
}