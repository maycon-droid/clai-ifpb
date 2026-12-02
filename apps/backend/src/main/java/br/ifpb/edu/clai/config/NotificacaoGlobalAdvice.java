package br.ifpb.edu.clai.config;

import java.util.List;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import br.ifpb.edu.clai.model.NotificacaoClai;
import br.ifpb.edu.clai.service.NotificacaoClaiService;

@ControllerAdvice
public class NotificacaoGlobalAdvice {

    private final NotificacaoClaiService notificacaoService;

    public NotificacaoGlobalAdvice(NotificacaoClaiService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @ModelAttribute("notificacoesClai")
    public List<NotificacaoClai> notificacoesClai() {
        return notificacaoService.listarRecentes();
    }

    @ModelAttribute("totalNotificacoesNaoLidas")
    public long totalNotificacoesNaoLidas() {
        return notificacaoService.contarNaoLidas();
    }
}
