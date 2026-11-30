package br.ifpb.edu.clai.controller;

import java.security.Principal;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.ifpb.edu.clai.model.RelatorioPeriodo;
import br.ifpb.edu.clai.service.RelatorioPeriodoService;

@Controller
@RequestMapping("/relatorios-periodo")
public class RelatorioPeriodoController {

    private final RelatorioPeriodoService service;

    public RelatorioPeriodoController(RelatorioPeriodoService service) {
        this.service = service;
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> gerarNovoPdf(
            @RequestParam(defaultValue = "MENSAL") String periodicidade,
            @RequestParam(defaultValue = "2026") int ano,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) Integer semestre,
            @RequestParam(defaultValue = "false") boolean anonimizado,
            Principal principal) {
        String usuario = principal != null ? principal.getName() : "Equipe CLAI";
        RelatorioPeriodo salvo = service.registrarEmissao(periodicidade, ano, mes, semestre, anonimizado, "PDF", usuario);
        byte[] pdf = service.gerarPdf(salvo.getPeriodicidade(), salvo.getAno(), salvo.getMes(), salvo.getSemestre(), salvo.isAnonimizado(), salvo.getGeradoPor());
        String filename = "relatorio-clai-" + salvo.getPeriodicidade().toLowerCase() + "-" + salvo.getAno() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/slides")
    public ResponseEntity<byte[]> gerarNovosSlides(
            @RequestParam(defaultValue = "MENSAL") String periodicidade,
            @RequestParam(defaultValue = "2026") int ano,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) Integer semestre,
            @RequestParam(defaultValue = "false") boolean anonimizado,
            Principal principal) {
        String usuario = principal != null ? principal.getName() : "Equipe CLAI";
        RelatorioPeriodo salvo = service.registrarEmissao(periodicidade, ano, mes, semestre, anonimizado, "SLIDES", usuario);
        byte[] pptx = service.gerarSlides(salvo.getPeriodicidade(), salvo.getAno(), salvo.getMes(), salvo.getSemestre(), salvo.isAnonimizado(), salvo.getGeradoPor());
        String filename = "apresentacao-clai-" + salvo.getPeriodicidade().toLowerCase() + "-" + salvo.getAno() + ".pptx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.presentationml.presentation"))
                .body(pptx);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> baixarPdfExistente(@PathVariable String id) {
        RelatorioPeriodo salvo = service.buscarPorId(id);
        byte[] pdf = service.gerarPdf(salvo.getPeriodicidade(), salvo.getAno(), salvo.getMes(), salvo.getSemestre(), salvo.isAnonimizado(), salvo.getGeradoPor());
        String filename = "relatorio-clai-" + salvo.getPeriodicidade().toLowerCase() + "-" + salvo.getAno() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/{id}/slides")
    public ResponseEntity<byte[]> baixarSlidesExistente(@PathVariable String id) {
        RelatorioPeriodo salvo = service.buscarPorId(id);
        byte[] pptx = service.gerarSlides(salvo.getPeriodicidade(), salvo.getAno(), salvo.getMes(), salvo.getSemestre(), salvo.isAnonimizado(), salvo.getGeradoPor());
        String filename = "apresentacao-clai-" + salvo.getPeriodicidade().toLowerCase() + "-" + salvo.getAno() + ".pptx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.presentationml.presentation"))
                .body(pptx);
    }
}
