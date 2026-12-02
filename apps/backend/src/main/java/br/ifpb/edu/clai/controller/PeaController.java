package br.ifpb.edu.clai.controller;

import java.util.HashMap;
import java.util.Map;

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
import br.ifpb.edu.clai.service.AlunoService;
import br.ifpb.edu.clai.service.PeaService;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import br.ifpb.edu.clai.service.DisciplinaService;
import br.ifpb.edu.clai.service.NotificacaoClaiService;
import br.ifpb.edu.clai.service.PeiService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/peas")
public class PeaController {
    @org.springframework.beans.factory.annotation.Autowired private br.ifpb.edu.clai.service.VinculoAcompanhamentoService vinculoAcompanhamentoService;
    @org.springframework.beans.factory.annotation.Autowired private UsuarioRepository usuarioRepository;
    @org.springframework.beans.factory.annotation.Autowired private DisciplinaService disciplinaService;
    @org.springframework.beans.factory.annotation.Autowired private NotificacaoClaiService notificacaoService;

    private static final String VIEW_LISTA = "peas/lista-peas";
    private static final String VIEW_DETALHES = "peas/detalhes-pea";
    private static final String VIEW_FORMULARIO = "peas/formulario-pea";

    private final PeaService peaService;
    private final PeiService peiService;
    private final AlunoService alunoService;

    public PeaController(
            PeaService peaService,
            PeiService peiService,
            AlunoService alunoService) {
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
        Map<String, Pei> peisPorId = new HashMap<>();
        Map<String, Aluno> alunosPorPei = new HashMap<>();

        for (Pei pei : peiService.listarTodos()) {
            peisPorId.put(pei.getId(), pei);
            alunosPorPei.put(pei.getId(), buscarAluno(pei.getAlunoId()));
        }

        model.addAttribute("peas", peaService.listarTodos());
        model.addAttribute("peisPorId", peisPorId);
        model.addAttribute("alunosPorPei", alunosPorPei);

        return VIEW_LISTA;
    }

    @GetMapping("/{id}")
    public String visualizar(@PathVariable String id,
            @RequestParam(name = "origem", required = false) String origem,
            Model model) {
        vinculoAcompanhamentoService.resolverAlunoIdDoDocumento("peas", id).ifPresent(aid -> model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioLogadoTemVinculoComAlunoId(aid)));
        Pea pea = peaService.buscarPorId(id);
        Pei pei = peiService.buscarPorId(pea.getPeiId());

        model.addAttribute("pea", pea);
        marcarPerfilDocente(model);
        model.addAttribute("pei", pei);
        model.addAttribute("aluno", buscarAluno(pei.getAlunoId()));
        marcarPerfilDocente(model);
        model.addAttribute("voltarHistorico", "historico".equalsIgnoreCase(origem));

        return VIEW_DETALHES;
    }

    @GetMapping("/novo")
    public String exibirFormularioNovo(
            @RequestParam(required = false) String peiId,
            Model model) {

        Pea pea = new Pea();
        pea.setPeiId(peiId);

        model.addAttribute("pea", pea);
        marcarPerfilDocente(model);
        prepararSelecaoPeis(model);

        return VIEW_FORMULARIO;
    }

    @PostMapping("/salvar")
    public String salvar(
            @Valid @ModelAttribute("pea") Pea pea,
            BindingResult resultado,
            Model model) {

        if (!resultado.hasErrors()) {
            Pea criado = peaService.criar(pea.getPeiId(), pea);
            Pei peiVinculado = peiService.buscarPorId(pea.getPeiId());
            Aluno al = buscarAluno(peiVinculado.getAlunoId());
            if (criado.getDocente() != null && !criado.getDocente().isBlank()) {
                notificacaoService.registrar("PEA_ATRIBUIDO", "Colaboração solicitada no PEA",
                    "A equipe CLAI selecionou Prof. " + criado.getDocente() + " para colaborar no PEA de " + criado.getComponenteCurricular() + " do(a) estudante " + al.getNome() + ".",
                    "Equipe CLAI", "Servidor CLAI", al.getId(), al.getNome(), "/docente/peas/" + criado.getId() + "/editar");
            }
            return "redirect:/peas";
        }

        prepararSelecaoPeis(model);
        return VIEW_FORMULARIO;
    }

    @GetMapping("/{id}/editar")
    public String exibirFormularioEdicao(
            @PathVariable String id,
            Model model) {

        Pea pea = peaService.buscarPorId(id);
        Pei pei = peiService.buscarPorId(pea.getPeiId());

        model.addAttribute("pea", pea);
        marcarPerfilDocente(model);
        model.addAttribute("pei", pei);
        model.addAttribute("aluno", buscarAluno(pei.getAlunoId()));
        carregarDocentesEDisciplinas(model);

        return VIEW_FORMULARIO;
    }

    @PostMapping("/{id}/editar")
    public String atualizar(
            @PathVariable String id,
            @Valid @ModelAttribute("pea") Pea pea,
            BindingResult resultado,
            Model model) {

        Pea existente = peaService.buscarPorId(id);
        pea.setId(id);
        pea.setPeiId(existente.getPeiId());
        if (pea.getComponenteCurricular() == null || pea.getComponenteCurricular().isBlank()) pea.setComponenteCurricular(existente.getComponenteCurricular());
        if (pea.getSemestreAno() == null || pea.getSemestreAno().isBlank()) pea.setSemestreAno(existente.getSemestreAno());
        if (pea.getDocente() == null || pea.getDocente().isBlank()) pea.setDocente(existente.getDocente());

        if (resultado.hasErrors()) {
            Pei pei = peiService.buscarPorId(existente.getPeiId());

            model.addAttribute("pei", pei);
            model.addAttribute("aluno", buscarAluno(pei.getAlunoId()));

            return VIEW_FORMULARIO;
        }

        if (pea.getDataElaboracao() == null) pea.setDataElaboracao(java.time.LocalDate.now());
        peaService.atualizar(id, pea);

        var usuarioOpt = vinculoAcompanhamentoService.obterUsuarioLogado();
        if (usuarioOpt.isPresent() && ("DOCENTE".equalsIgnoreCase(usuarioOpt.get().getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(usuarioOpt.get().getTipoVinculo()))) {
            Pei peiV = peiService.buscarPorId(existente.getPeiId());
            Aluno al = buscarAluno(peiV.getAlunoId());
            notificacaoService.registrar("PEA_ENVIADO", "PEA preenchido pelo Docente",
                "Prof. " + usuarioOpt.get().getNome() + " concluiu o preenchimento do PEA de " + existente.getComponenteCurricular() + " para " + al.getNome() + ".",
                usuarioOpt.get().getNome(), "Docente", al.getId(), al.getNome(), "/peas/" + id + "/editar");
            return "redirect:/inicio-docente";
        }

        return "redirect:/peas";
    }

    private void carregarDocentesEDisciplinas(Model model) {
        java.util.List<Usuario> docentes = usuarioRepository.findAll().stream()
            .filter(u -> u.isAtivo() && ("DOCENTE".equalsIgnoreCase(u.getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo())))
            .toList();
        model.addAttribute("docentesAtivos", docentes);
        model.addAttribute("disciplinasCatalogo", disciplinaService.listarTodasOrdenadas());
    }

    private void prepararSelecaoPeis(Model model) {
        Map<String, Aluno> alunosPorPei = new HashMap<>();

        for (Pei pei : peiService.listarTodos()) {
            alunosPorPei.put(pei.getId(), buscarAluno(pei.getAlunoId()));
        }

        model.addAttribute("peis", peiService.listarTodos().stream().filter(p -> vinculoAcompanhamentoService.usuarioLogadoTemVinculoComAlunoId(p.getAlunoId())).toList());
        model.addAttribute("alunosPorPei", alunosPorPei);
        carregarDocentesEDisciplinas(model);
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
