package br.ifpb.edu.clai.controller;

import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;
import br.ifpb.edu.clai.service.*;

@Controller
public class PortalAlunoController {

    private final VinculoAcompanhamentoService vinculoService;
    private final AlunoRepository alunoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final RaiRepository raiRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final NotificacaoClaiService notificacaoService;

    public PortalAlunoController(
            VinculoAcompanhamentoService vinculoService,
            AlunoRepository alunoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            RaiRepository raiRepository,
            AgendamentoRepository agendamentoRepository,
            NotificacaoClaiService notificacaoService) {
        this.vinculoService = vinculoService;
        this.alunoRepository = alunoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.notificacaoService = notificacaoService;
    }

    private Optional<Aluno> resolverAlunoLogado(Usuario user) {
        if (user == null) return Optional.empty();
        String login = user.getLogin() != null ? user.getLogin().trim().toLowerCase() : "";
        String nome = user.getNome() != null ? user.getNome().trim().toLowerCase() : "";
        return alunoRepository.findAll().stream()
            .filter(a -> {
                String email = (a.getContatoAluno() != null && a.getContatoAluno().getEmail() != null)
                    ? a.getContatoAluno().getEmail().trim().toLowerCase() : "";
                String mat = (a.getMatricula() != null && a.getMatricula().getNumeroMatricula() != null)
                    ? a.getMatricula().getNumeroMatricula().trim().toLowerCase() : "";
                String aNome = a.getNome() != null ? a.getNome().trim().toLowerCase() : "";
                return (!login.isEmpty() && (login.equals(email) || login.equals(mat) || login.startsWith(mat + "@")))
                    || (!nome.isEmpty() && aNome.equals(nome));
            })
            .findFirst();
    }

    @GetMapping("/inicio-aluno")
    public String exibirPortalAluno(Model model) {
        Usuario user = vinculoService.obterUsuarioLogado().orElse(null);
        if (user == null) return "redirect:/login";

        Aluno aluno = resolverAlunoLogado(user).orElse(null);
        model.addAttribute("usuario", user);
        model.addAttribute("aluno", aluno);

        if (aluno == null) {
            model.addAttribute("semVinculoAluno", true);
            model.addAttribute("atendimentos", List.of());
            model.addAttribute("peas", List.of());
            model.addAttribute("raisConcluidos", List.of());
            model.addAttribute("notificacoesAluno", List.of());
            model.addAttribute("naoLidasCount", 0);
            return "portal-aluno";
        }

        model.addAttribute("semVinculoAluno", false);
        Pei pei = peiRepository.findAll().stream()
            .filter(p -> aluno.getId().equals(p.getAlunoId()))
            .findFirst().orElse(null);
        model.addAttribute("pei", pei);

        List<Pea> peas = (pei != null)
            ? peaRepository.findAll().stream().filter(p -> pei.getId().equals(p.getPeiId())).toList()
            : List.of();
        Set<String> peaIds = peas.stream().map(Pea::getId).collect(java.util.stream.Collectors.toSet());
        Map<String, Pea> peaPorId = new HashMap<>();
        for (Pea p : peas) peaPorId.put(p.getId(), p);

        // Apenas RAIs concluídos (nunca rascunhos ou etapas em análise)
        List<Rai> raisConcluidos = raiRepository.findAll().stream()
            .filter(r -> peaIds.contains(r.getPeaId()) && "CONCLUIDO".equalsIgnoreCase(r.getEstadoColaboracao()))
            .toList();

        List<Agendamento> atendimentos = agendamentoRepository.findAll().stream()
            .filter(ag -> aluno.getId().equals(ag.getAlunoId()))
            .sorted(Comparator.comparing(Agendamento::getData, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
            .toList();

        List<NotificacaoClai> notifs = notificacaoService.listarRecentes().stream()
            .filter(n -> !n.isConcluida() && aluno.getId().equals(n.getAlunoId()))
            .limit(12)
            .toList();
        long naoLidas = notifs.stream().filter(n -> !n.isLida()).count();

        model.addAttribute("peas", peas);
        model.addAttribute("peaPorId", peaPorId);
        model.addAttribute("raisConcluidos", raisConcluidos);
        model.addAttribute("atendimentos", atendimentos);
        model.addAttribute("notificacoesAluno", notifs);
        model.addAttribute("naoLidasCount", naoLidas);
        return "portal-aluno";
    }

    @PostMapping("/aluno/atendimentos/{id}/confirmar")
    public String confirmarAtendimento(@PathVariable String id, RedirectAttributes ra) {
        Usuario user = vinculoService.obterUsuarioLogado().orElse(null);
        if (user == null) return "redirect:/login";
        Aluno aluno = resolverAlunoLogado(user).orElse(null);
        if (aluno == null) return "redirect:/inicio-aluno";

        agendamentoRepository.findById(id).ifPresent(ag -> {
            if (aluno.getId().equals(ag.getAlunoId())) {
                String obs = ag.getObservacoes() != null ? ag.getObservacoes() : "";
                if (!obs.contains("[Presença confirmada pelo estudante]")) {
                    ag.setObservacoes((obs + " [Presença confirmada pelo estudante]").trim());
                }
                agendamentoRepository.save(ag);
                notificacaoService.registrar("ATENDIMENTO_CONFIRMADO", "Presença confirmada pelo estudante",
                    aluno.getNome() + " confirmou presença no atendimento de " + ag.getData() + ".",
                    aluno.getNome(), "Aluno", aluno.getId(), aluno.getNome(), "/agendamentos");
            }
        });
        ra.addFlashAttribute("mensagemSucesso", "Presença confirmada junto à equipe CLAI!");
        return "redirect:/inicio-aluno";
    }

    @PostMapping("/aluno/solicitar-apoio")
    public String solicitarApoioClai(
            @RequestParam String assunto,
            @RequestParam String mensagem,
            RedirectAttributes ra) {
        Usuario user = vinculoService.obterUsuarioLogado().orElse(null);
        if (user == null) return "redirect:/login";
        Aluno aluno = resolverAlunoLogado(user).orElse(null);
        String nomeAluno = aluno != null ? aluno.getNome() : user.getNome();
        String alunoId = aluno != null ? aluno.getId() : null;

        notificacaoService.registrar("SOLICITACAO_ALUNO", "Solicitação do estudante: " + assunto,
            nomeAluno + " enviou mensagem à CLAI: " + mensagem,
            nomeAluno, "Aluno", alunoId, nomeAluno, alunoId != null ? "/alunos/" + alunoId : "/alunos");
        ra.addFlashAttribute("mensagemSucesso", "Sua solicitação foi enviada para a equipe CLAI!");
        return "redirect:/inicio-aluno";
    }
}
