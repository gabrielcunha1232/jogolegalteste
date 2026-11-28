package com.secret.blefegame.infra.websocket;

import com.secret.blefegame.infra.auth.Credencial;
import com.secret.blefegame.infra.auth.RegistroDeTokens;
import com.secret.blefegame.infra.auth.StompPrincipal;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class AuthChannelInterceptor implements ChannelInterceptor {

    private final RegistroDeTokens registroDeTokens;
    private static final String ATTR_CODIGO_SALA = "codigoSala";
    private static final Set<String> FILAS_PRIVADAS_PERMITIDAS = Set.of(
            "/user/queue/estado",
            "/user/queue/eventos",
            "/user/queue/erros"
    );

    public AuthChannelInterceptor(RegistroDeTokens registroDeTokens) {
        this.registroDeTokens = Objects.requireNonNull(registroDeTokens, "registro de token nao é nulo");
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor acessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (acessor == null || acessor.getCommand() == null) {
            return message;
        }

        StompCommand command = acessor.getCommand();

        if (StompCommand.CONNECTED.equals(command)) {
            authenticarConexao(acessor);
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            validarInscricao(acessor);
        } else if (StompCommand.SEND.equals(command)) {
            validarEnvio(acessor);
        }

        return message;
    }

    private void authenticarConexao(StompHeaderAccessor accessor) {
        String token = accessor.getFirstNativeHeader("token");
        Credencial credencial = registroDeTokens.validar(token)
                .orElseThrow(() -> new MessageDeliveryException("Token ausente ou inválido"));

        accessor.setUser(new StompPrincipal(credencial.jogadorId()));
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes != null) {
            sessionAttributes.put(ATTR_CODIGO_SALA, credencial.codigoSala());
        }
    }

    private void validarInscricao(StompHeaderAccessor accessor) {
        String codigoSala = obterSalaDaSessao(accessor);
        String destino = accessor.getDestination();

        if (destino == null) {
            throw new MessageDeliveryException("Destino de inscrição ausente");
        }

        boolean filaPrivadaValida = FILAS_PRIVADAS_PERMITIDAS.contains(destino);
        boolean topicoPublicoValido = destino.equals("/topic/sala/" + codigoSala + "/publico");

        if (!filaPrivadaValida && !topicoPublicoValido) {
            throw new MessageDeliveryException("Inscrição não autorizada para o destino: " + destino);
        }
    }

    private void validarEnvio(StompHeaderAccessor accessor) {
        String codigoSala = obterSalaDaSessao(accessor);
        String destino = accessor.getDestination();

        String prefixoPermitido = "/app/sala/" + codigoSala + "/";
        if (destino == null || !destino.startsWith(prefixoPermitido)) {
            throw new MessageDeliveryException("Envio não autorizado para o destino: " + destino);
        }
    }

    private String obterSalaDaSessao(StompHeaderAccessor accessor) {
        if (accessor.getUser() == null || accessor.getSessionAttributes() == null) {
            throw new MessageDeliveryException("Sessão não autenticada");
        }
        Object codigoSala = accessor.getSessionAttributes().get(ATTR_CODIGO_SALA);
        if (!(codigoSala instanceof String sala) || sala.isBlank()) {
            throw new MessageDeliveryException("Código da sala não encontrado na sessão");
        }
        return sala;
    }
}