package br.ifpb.edu.clai.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.ifpb.edu.clai.exception.AlunoNaoEncontradoException;
import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.Pea;
import br.ifpb.edu.clai.model.Pei;
import br.ifpb.edu.clai.model.Rai;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import br.ifpb.edu.clai.service.AlunoService;
import br.ifpb.edu.clai.service.NotificacaoClaiService;
import br.ifpb.edu.clai.service.PeaService;
import br.ifpb.edu.clai.service.PeiService;
import br.ifpb.edu.clai.service.RaiService;
import br.ifpb.edu.clai.service.VinculoAcompanhamentoService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/rais")
public class RaiController {

    @Autowired private VinculoAcompanhamentoService vinculoAcompanhamentoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private NotificacaoClaiService notificacaoService;

    private static final String VIEW_LISTA = "rais/lista-rais";
    private static final String VIEW_DETALHES = "rais/detalhes-rai";
    private static final String VIEW_FORMULARIO = "rais/formulario-rai";

    private final RaiService raiService;
    private final PeaService peaService;
    private final PeiService peiService;
    private final AlunoService alunoService;

    public RaiController(
            RaiService raiService,
            PeaService peaService,
            PeiService peiService,
            AlunoService alunoService) {
        this.raiService = raiService;
        this.peaService = peaService;
        this.peiService = peiService;
        this.alunoService = alunoService;
    }

    @InitBinder
    public void configurarBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    @GetMapping
    public String listar(Model model) {
        List<Rai> rais = raiService.listarTodos();
        Map<String, Pea> peasPorRai = new HashMap<>();
        Map<String, Pei> peisPorRai = new HashMap<>();
        Map<String, Aluno> alunosPorRai = new HashMap<>();

        for (Rai rai : rais) {
            Pea pea = peaService.buscarPorId(rai.getPeaId());
            Pei pei = peiService.buscarPorId(pea.getPeiId());
            peasPorRai.put(rai.getId(), pea);
            peisPorRai.put(rai.getId(), pei);
            alunosPorRai.put(rai.getId(), buscarAluno(pei.getAlunoId()));
        }

        model.addAttribute("rais", rais);
        model.addAttribute("peasPorRai", peasPorRai);
        model.addAttribute("peisPorRai", peisPorRai);
        model.addAttribute("alunosPorRai", alunosPorRai);

        return VIEW_LISTA;
    }

    @GetMapping("/{id}")
    public String visualizar(@PathVariable String id,
            @RequestParam(name = "origem", required = false) String origem,
            Model model) {
        vinculoAcompanhamentoService.resolverAlunoIdDoDocumento("rais", id)
            .ifPresent(aid -> model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioLogadoTemVinculoComAlunoId(aid)));
        Rai rai = raiService.buscarPorId(id);
        Pea pea = peaService.buscarPorId(rai.getPeaId());
        Pei pei = peiService.buscarPorId(pea.getPeiId());

        model.addAttribute("rai", rai);
        model.addAttribute("pea", pea);
        model.addAttribute("pei", pei);
        model.addAttribute("aluno", buscarAluno(pei.getAlunoId()));
        model.addAttribute("voltarHistorico", "historico".equalsIgnoreCase(origem));
        marcarPerfilDocente(model);

        return VIEW_DETALHES;
    }

    @GetMapping("/novo")
    public String exibirFormularioNovo(
            @RequestParam(required = false) String peaId,
            Model model) {

        Rai rai = new Rai();
        rai.setPeaId(peaId);
        rai.setEstadoColaboracao("AGUARDANDO_DOCENTE");

        model.addAttribute("rai", rai);
        marcarPerfilDocente(model);
        prepararSelecaoPeas(model);

        if (peaId != null && !peaId.isBlank()) {
            prepararIdentificacaoPea(peaId, model);
        }

        return VIEW_FORMULARIO;
    }

    @PostMapping("/salvar")
    public String salvar(
            @Valid @ModelAttribute("rai") Rai rai,
            @RequestParam(defaultValue = "enviar_docente") String acaoFluxo,
            BindingResult resultado,
            Model model) {

        if (!resultado.hasErrors()) {
            Pea peaV = peaService.buscarPorId(rai.getPeaId());
            Pei peiV = peiService.buscarPorId(peaV.getPeiId());
            Aluno al = buscarAluno(peiV.getAlunoId());

            String docNome = (rai.getAssinaturaDocente() != null && !rai.getAssinaturaDocente().isBlank())
                ? rai.getAssinaturaDocente()
                : peaV.getDocente();

            String autorClai = vinculoAcompanhamentoService.obterUsuarioLogado().map(Usuario::getNome).orElse("Equipe CLAI");
            boolean rascunho = "rascunho".equalsIgnoreCase(acaoFluxo);
            rai.setEstadoColaboracao(rascunho ? "RASCUNHO" : "AGUARDANDO_DOCENTE");
            rai.registrarAuditoria(autorClai, rascunho ? "Abriu RAI como rascunho" : "Abriu RAI e enviou para avaliação pedagógica do docente");

            Rai criado = raiService.criar(rai.getPeaId(), rai);

            if (!rascunho && docNome != null && !docNome.isBlank()) {
                notificacaoService.registrar("RAI_ATRIBUIDO",
                    "RAI aguardando sua avaliação pedagógica",
                    "A equipe CLAI abriu o RAI de " + al.getNome() + " (" + peaV.getComponenteCurricular() + ") para Prof. " + docNome + " preencher a avaliação pedagógica.",
                    autorClai, "Servidor CLAI", al.getId(), al.getNome(), "/docente/rais/" + criado.getId() + "/editar");
            }
            return "redirect:/rais";
        }

        marcarPerfilDocente(model);
        prepararSelecaoPeas(model);
        if (rai.getPeaId() != null && !rai.getPeaId().isBlank()) {
            prepararIdentificacaoPea(rai.getPeaId(), model);
        }
        return VIEW_FORMULARIO;
    }

    @GetMapping("/{id}/editar")
    public String exibirFormularioEdicao(
            @PathVariable String id,
            Model model) {

        Rai rai = raiService.buscarPorId(id);
        model.addAttribute("rai", rai);
        marcarPerfilDocente(model);
        prepararSelecaoPeas(model);
        prepararIdentificacaoPea(rai.getPeaId(), model);

        return VIEW_FORMULARIO;
    }

    @PostMapping("/{id}/editar")
    public String atualizar(
            @PathVariable String id,
            @Valid @ModelAttribute("rai") Rai rai,
            @RequestParam(defaultValue = "avancar") String acaoFluxo,
            BindingResult resultado,
            Model model) {

        Rai existente = raiService.buscarPorId(id);
        rai.setId(id);
        rai.setPeaId(existente.getPeaId());
        rai.setHistoricoAlteracoes(existente.getHistoricoAlteracoes());

        if (resultado.hasErrors()) {
            model.addAttribute("rai", rai);
            marcarPerfilDocente(model);
            prepararSelecaoPeas(model);
            prepararIdentificacaoPea(existente.getPeaId(), model);
            return VIEW_FORMULARIO;
        }

        Usuario usuario = vinculoAcompanhamentoService.obterUsuarioLogado().orElse(null);
        boolean ehDocente = usuario != null && ("DOCENTE".equalsIgnoreCase(usuario.getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(usuario.getTipoVinculo()));
        String nomeAutor = usuario != null ? usuario.getNome() : "Equipe CLAI";

        Pea peaV = peaService.buscarPorId(existente.getPeaId());
        Pei peiV = peiService.buscarPorId(peaV.getPeiId());
        Aluno al = buscarAluno(peiV.getAlunoId());

        if (ehDocente) {
            // Preserva campos exclusivos da CLAI (proteção de integridade no backend)
            rai.setPeriodoAvaliado(existente.getPeriodoAvaliado());
            rai.setSituacaoFatoresExternos(existente.getSituacaoFatoresExternos());
            rai.setFatoresExternos(existente.getFatoresExternos());
            rai.setConsideracoesInstitucionaisClai(existente.getConsideracoesInstitucionaisClai());
            rai.setConferidoPorClai(existente.getConferidoPorClai());
            rai.setDataConferenciaClai(existente.getDataConferenciaClai());

            if ("rascunho".equalsIgnoreCase(acaoFluxo)) {
                rai.setEstadoColaboracao(existente.getEstadoColaboracao() != null ? existente.getEstadoColaboracao() : "AGUARDANDO_DOCENTE");
                rai.registrarAuditoria(nomeAutor, "Salvou rascunho da avaliação pedagógica");
                raiService.atualizar(id, rai);
                return "redirect:/rais/" + id + "/editar";
            }

            if ("solicitar_ajustes_clai".equalsIgnoreCase(acaoFluxo)) {
                rai.setEstadoColaboracao("DEVOLVIDO_AJUSTES");
                rai.registrarAuditoria(nomeAutor, "Solicitou ajustes à equipe CLAI");
                raiService.atualizar(id, rai);
                notificacaoService.registrar("RAI_ENVIADO", "Docente solicitou ajustes no RAI",
                    "Prof. " + nomeAutor + " solicitou revisão/ajustes no RAI de " + al.getNome() + ".",
                    nomeAutor, "Docente", al.getId(), al.getNome(), "/rais/" + id + "/editar");
                return "redirect:/inicio-docente";
            }

            if ("concluir_assinatura".equalsIgnoreCase(acaoFluxo) || "AGUARDANDO_REVISAO_DOCENTE".equalsIgnoreCase(existente.getEstadoColaboracao())) {
                if (rai.getDataElaboracao() == null) rai.setDataElaboracao(LocalDate.now());
                if (rai.getAssinaturaDocente() == null || rai.getAssinaturaDocente().isBlank()) rai.setAssinaturaDocente(nomeAutor);
                rai.setEstadoColaboracao("CONCLUIDO");
                rai.registrarAuditoria(nomeAutor, "Revisou a complementação institucional, confirmou e assinou o parecer pedagógico");
                raiService.atualizar(id, rai);
                notificacaoService.registrar("RAI_ENVIADO", "RAI revisado e assinado pelo Docente",
                    "Prof. " + nomeAutor + " confirmou e assinou o RAI de " + al.getNome() + " (" + peaV.getComponenteCurricular() + ").",
                    nomeAutor, "Docente", al.getId(), al.getNome(), "/rais/" + id + "/editar");
                return "redirect:/inicio-docente";
            }

            // Etapa 2 concluída: envia avaliação pedagógica para complementação institucional da CLAI
            rai.setEstadoColaboracao("AGUARDANDO_CLAI");
            rai.registrarAuditoria(nomeAutor, "Enviou avaliação pedagógica (Seções 2–6) para complementação institucional da CLAI");
            raiService.atualizar(id, rai);
            notificacaoService.registrar("RAI_ENVIADO", "RAI enviado pelo Docente para complementação da CLAI",
                "Prof. " + nomeAutor + " concluiu sua avaliação pedagógica no RAI de " + al.getNome() + " (" + peaV.getComponenteCurricular() + "). Aguardando complementação institucional da CLAI.",
                nomeAutor, "Docente", al.getId(), al.getNome(), "/rais/" + id + "/editar");
            return "redirect:/inicio-docente";

        } else {
            // Equipe CLAI atuando: preserva estritamente os campos pedagógicos do professor
            rai.setRelacionamento(existente.getRelacionamento());
            rai.setOutrosRelacionamento(existente.getOutrosRelacionamento());
            rai.setComentarioRelacionamento(existente.getComentarioRelacionamento());
            rai.setHabilidadesCognitivas(existente.getHabilidadesCognitivas());
            rai.setOutrasHabilidadesCognitivas(existente.getOutrasHabilidadesCognitivas());
            rai.setComentarioHabilidadesCognitivas(existente.getComentarioHabilidadesCognitivas());
            rai.setHabilidadesSocioemocionais(existente.getHabilidadesSocioemocionais());
            rai.setOutrasHabilidadesSocioemocionais(existente.getOutrasHabilidadesSocioemocionais());
            rai.setComentarioHabilidadesSocioemocionais(existente.getComentarioHabilidadesSocioemocionais());
            rai.setAvancosGerais(existente.getAvancosGerais());
            rai.setDificuldadesAprendizagem(existente.getDificuldadesAprendizagem());
            rai.setHabilidadesDesenvolvidas(existente.getHabilidadesDesenvolvidas());
            rai.setParecer(existente.getParecer());
            rai.setDataElaboracao(existente.getDataElaboracao());
            rai.setAssinaturaDocente(existente.getAssinaturaDocente());

            String docDestino = (existente.getAssinaturaDocente() != null && !existente.getAssinaturaDocente().isBlank())
                ? existente.getAssinaturaDocente() : peaV.getDocente();

            if ("finalizar_clai".equalsIgnoreCase(acaoFluxo)) {
                rai.setEstadoColaboracao("CONCLUIDO");
                rai.setConferidoPorClai(nomeAutor);
                rai.setDataConferenciaClai(LocalDate.now());
                rai.registrarAuditoria(nomeAutor, "Realizou a finalização institucional do RAI");
                raiService.atualizar(id, rai);
                return "redirect:/rais";
            }

            // Etapa 3 concluída: complementa fatores externos / considerações institucionais e envia para revisão do docente
            rai.setEstadoColaboracao("AGUARDANDO_REVISAO_DOCENTE");
            rai.setConferidoPorClai(nomeAutor);
            rai.setDataConferenciaClai(LocalDate.now());
            rai.registrarAuditoria(nomeAutor, "Complementou fatores externos / considerações institucionais e enviou para revisão final do docente");
            raiService.atualizar(id, rai);

            if (docDestino != null && !docDestino.isBlank()) {
                notificacaoService.registrar("RAI_ATRIBUIDO",
                    "RAI complementado pela CLAI — Revisão e assinatura",
                    "A equipe CLAI registrou as considerações institucionais no RAI de " + al.getNome() + " (" + peaV.getComponenteCurricular() + ") para Prof. " + docDestino + " revisar e assinar.",
                    nomeAutor, "Servidor CLAI", al.getId(), al.getNome(), "/docente/rais/" + id + "/editar");
            }
            return "redirect:/rais";
        }
    }

    private void prepararSelecaoPeas(Model model) {
        List<Pea> peas = peaService.listarTodos();
        Map<String, Pei> peisPorPea = new HashMap<>();
        Map<String, Aluno> alunosPorPea = new HashMap<>();

        for (Pea pea : peas) {
            Pei pei = peiService.buscarPorId(pea.getPeiId());
            peisPorPea.put(pea.getId(), pei);
            alunosPorPea.put(pea.getId(), buscarAluno(pei.getAlunoId()));
        }

        model.addAttribute("peas", peas);
        model.addAttribute("peisPorPea", peisPorPea);
        model.addAttribute("alunosPorPea", alunosPorPea);
        model.addAttribute("docentesAtivos", usuarioRepository.findAll().stream()
            .filter(u -> u.isAtivo() && ("DOCENTE".equalsIgnoreCase(u.getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo())))
            .toList());
    }

    private void prepararIdentificacaoPea(String peaId, Model model) {
        Pea pea = peaService.buscarPorId(peaId);
        Pei pei = peiService.buscarPorId(pea.getPeiId());

        model.addAttribute("pea", pea);
        model.addAttribute("pei", pei);
        model.addAttribute("aluno", buscarAluno(pei.getAlunoId()));
    }

    private Aluno buscarAluno(String alunoId) {
        return alunoService.buscarPorId(alunoId)
            .orElseThrow(() -> new AlunoNaoEncontradoException(
                "Aluno não encontrado para o ID: " + alunoId));
    }

    private void marcarPerfilDocente(Model model) {
        boolean ehDocente = vinculoAcompanhamentoService.obterUsuarioLogado()
            .map(u -> "DOCENTE".equalsIgnoreCase(u.getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo()))
            .orElse(false);
        model.addAttribute("ehDocente", ehDocente);
    }
}
