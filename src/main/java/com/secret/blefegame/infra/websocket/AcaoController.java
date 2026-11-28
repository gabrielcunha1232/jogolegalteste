package com.secret.blefegame.infra.websocket;

import com.secret.blefegame.application.PartidaCommandHandler;
import com.secret.blefegame.application.command.Comando;
import com.secret.blefegame.infra.websocket.dto.AcaoMensagem;
import com.secret.blefegame.projector.dto.EstadoJogadorDTO;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Objects;
import java.util.UUID;

@Controller
public class AcaoController {

    private final PartidaCommandHandler handler;

    public AcaoController(PartidaCommandHandler handler) {
        this.handler = Objects.requireNonNull(handler, "handler nao pode ser nulo");
    }

    @MessageMapping("/sala/{codigoSala}/acao")
    public void receberAcao(@DestinationVariable String codigoSala,
                            @Payload @Valid AcaoMensagem mensagem,
                            Principal principal) {
        if (principal == null) {
            throw new IllegalStateException("usuario nao autenticado na sessao websocket");
        }

        UUID jogadorId = UUID.fromString(principal.getName());

        Comando comando = montarComando(codigoSala, jogadorId, mensagem);
        handler.tratar(comando);
    }

    @MessageMapping("/sala/{codigoSala}/estado")
    @SendToUser("/queue/estado")
    public EstadoJogadorDTO sincronizar(@DestinationVariable String codigoSala, Principal principal) {
        if (principal == null) {
            throw new IllegalStateException("conexao do usuario nao ativa");
        }
        UUID jogadorId = UUID.fromString(principal.getName());

        return handler.consultarEstado(codigoSala, jogadorId);
    }

    private Comando montarComando(String codigoSala, UUID jogadorId, AcaoMensagem mensagem) {
        return switch (mensagem.tipo()) {
            case INICIAR -> new Comando.Iniciar(codigoSala, jogadorId);
            case NOMEAR_CHANCELER -> new Comando.NomearChanceler(
                    codigoSala, jogadorId, exigirCampo(mensagem.alvoId(), "alvoId"));
            case VOTAR -> new Comando.Votar(
                    codigoSala, jogadorId, exigirCampo(mensagem.voto(), "voto"));
            case DESCARTAR -> new Comando.PresidenteDescarta(
                    codigoSala, jogadorId, exigirCampo(mensagem.indice(), "indice"));
            case PROMULGAR -> new Comando.ChancelerPromulga(
                    codigoSala, jogadorId, exigirCampo(mensagem.indice(), "indice"));
            case PROPOR_VETO -> new Comando.ChancelerPropoeVeto(codigoSala, jogadorId);
            case DECIDIR_VETO -> new Comando.PresidenteDecideVeto(
                    codigoSala, jogadorId, exigirCampo(mensagem.aceitar(), "aceitar"));
            case INVESTIGAR -> new Comando.InvestigarLealdade(
                    codigoSala, jogadorId, exigirCampo(mensagem.alvoId(), "alvoId"));
            case ELEICAO_ESPECIAL -> new Comando.ConvocarEleicaoEspecial(
                    codigoSala, jogadorId, exigirCampo(mensagem.alvoId(), "alvoId"));
            case ESPIAR -> new Comando.EspiarBaralho(codigoSala, jogadorId);
            case EXECUTAR -> new Comando.Executar(
                    codigoSala, jogadorId, exigirCampo(mensagem.alvoId(), "alvoId"));
        };
    }

    private <T> T exigirCampo(T valor, String nomeCampo) {
        if (valor == null) {
            throw new IllegalArgumentException("Campo obrigatório ausente para a ação: " + nomeCampo);
        }
        return valor;
    }

}