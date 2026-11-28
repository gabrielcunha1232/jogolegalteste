package com.secret.blefegame.infra.websocket;

import com.secret.blefegame.application.EventPublisher;
import com.secret.blefegame.application.ResultadoComando;
import com.secret.blefegame.domain.evento.EventoDominio;
import com.secret.blefegame.domain.evento.EventoPrivado;
import com.secret.blefegame.domain.evento.EventoPublico;
import com.secret.blefegame.infra.websocket.dto.EventoMensagem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class StompEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(StompEventPublisher.class);

    private final SimpMessagingTemplate template;

    public StompEventPublisher(SimpMessagingTemplate template) {
        this.template = Objects.requireNonNull(template, "template nao pode ser nulo");
    }

    @Override
    public void publicar(ResultadoComando resultado) {
        Objects.requireNonNull(resultado, "resultado nao pode ser nulo");

        try {
            String topicoPublico = "/topic/sala/" + resultado.codigoSala() + "/publico";

            for (EventoDominio evento : resultado.eventos()) {
                EventoMensagem envelope = EventoMensagem.de(evento);

                switch (evento) {
                    case EventoPublico pub -> this.template.convertAndSend(topicoPublico, envelope);
                    case EventoPrivado priv -> this.template.convertAndSendToUser(
                            priv.destinatarioId().toString(),
                            "/queue/eventos",
                            envelope
                    );
                }
            }

            resultado.estados().forEach((jogadorId, estado) ->
                    this.template.convertAndSendToUser(
                            jogadorId.toString(),
                            "/queue/estado",
                            estado
                    )
            );
        } catch (Exception e) {
            log.error("Falha ao publicar eventos e estados para a sala {}", resultado.codigoSala(), e);
        }
    }
}
