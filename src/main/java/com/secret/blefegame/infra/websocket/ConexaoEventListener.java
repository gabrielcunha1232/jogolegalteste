package com.secret.blefegame.infra.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

@Component
public class ConexaoEventListener {

    private static final Logger log = LoggerFactory.getLogger(ConexaoEventListener.class);

    @EventListener
    public void aoConectar(SessionConnectedEvent evento) {
        StompHeaderAccessor stomp = StompHeaderAccessor.wrap(evento.getMessage());
        Principal principal = stomp.getUser();

        if (principal != null) {
            log.info("Jogador conectado: {}", principal.getName());
        } else {
            log.debug("Sessão conectada sem principal associado (sessionId={})", stomp.getSessionId());
        }
    }

    @EventListener
    public void aoDesconectar(SessionDisconnectEvent evento) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(evento.getMessage());
        Principal principal = accessor.getUser();

        if (principal != null) {
            log.info("Jogador desconectado: {} (motivo={})", principal.getName(), evento.getCloseStatus());
        } else {
            log.debug("Sessão desconectada sem principal associado (sessionId={})", accessor.getSessionId());
        }
    }
}