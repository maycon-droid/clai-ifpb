package br.ifpb.edu.clai.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import br.ifpb.edu.clai.service.NotificacaoClaiService;
import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/notificacoes")
public class NotificacaoClaiController {

    private final NotificacaoClaiService notificacaoService;

    public NotificacaoClaiController(NotificacaoClaiService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @PostMapping("/ler-todas")
    public String marcarTodasComoLidas(HttpServletRequest request) {
        notificacaoService.marcarTodasComoLidas();
        String ref = request.getHeader("Referer");
        return "redirect:" + (ref != null && !ref.isBlank() ? ref : "/");
    }

    @PostMapping("/{id}/concluir")
    public String marcarComoLidaEConcluida(@PathVariable String id, HttpServletRequest request) {
        notificacaoService.marcarComoLidaEConcluida(id);
        String ref = request.getHeader("Referer");
        return "redirect:" + (ref != null && !ref.isBlank() ? ref : "/");
    }

    @PostMapping("/{id}/ler")
    public String marcarUmaComoLida(@PathVariable String id, HttpServletRequest request) {
        notificacaoService.marcarComoLida(id);
        String ref = request.getHeader("Referer");
        return "redirect:" + (ref != null && !ref.isBlank() ? ref : "/");
    }
}
