package com.secret.blefegame.infra.websocket;

import com.secret.blefegame.application.excecao.SalaNaoEncontradaException;
import com.secret.blefegame.domain.excecao.AcaoInvalidaException;
import com.secret.blefegame.infra.dto.ErroDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.web.bind.annotation.ControllerAdvice;

@ControllerAdvice
public class StompExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(StompExceptionHandler.class);

    @MessageExceptionHandler(AcaoInvalidaException.class)
    @SendToUser("/queue/erros")
    public ErroDTO acaoInvalida(AcaoInvalidaException e) {
        return new ErroDTO("ACAO_INVALIDA", e.getMessage());
    }

    @MessageExceptionHandler(SalaNaoEncontradaException.class)
    @SendToUser("/queue/erros")
    public ErroDTO salaNaoEncontrada(SalaNaoEncontradaException e) {
        return new ErroDTO("SALA_NAO_ENCONTRADA", e.getMessage());
    }

    @MessageExceptionHandler({MethodArgumentNotValidException.class, IllegalArgumentException.class})
    @SendToUser("/queue/erros")
    public ErroDTO mensagemInvalida(Exception e) {
        String mensagem = (e instanceof IllegalArgumentException)
                ? e.getMessage()
                : "Mensagem inválida ou campos obrigatórios ausentes";
        return new ErroDTO("REQUISICAO_INVALIDA", mensagem);
    }

    @MessageExceptionHandler(Exception.class)
    @SendToUser("/queue/erros")
    public ErroDTO erroInterno(Exception e) {
        log.error("Erro interno ao processar mensagem STOMP", e);
        return new ErroDTO("ERRO_INTERNO", "Erro interno no servidor");
    }
}
