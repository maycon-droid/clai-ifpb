package br.ifpb.edu.clai.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.ifpb.edu.clai.model.Agendamento;
import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.AtividadeRecente;
import br.ifpb.edu.clai.model.EstudoDeCaso;
import br.ifpb.edu.clai.model.Pea;
import br.ifpb.edu.clai.model.Pei;
import br.ifpb.edu.clai.model.PlanoAcao;
import br.ifpb.edu.clai.model.Rai;
import br.ifpb.edu.clai.model.RelatorioAtendimento;
import br.ifpb.edu.clai.model.RelatorioObservacao;
import br.ifpb.edu.clai.model.StatusAgendamento;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.AgendamentoRepository;
import br.ifpb.edu.clai.repository.AlunoRepository;
import br.ifpb.edu.clai.repository.AtividadeRecenteRepository;
import br.ifpb.edu.clai.repository.EstudoDeCasoRepository;
import br.ifpb.edu.clai.repository.PeaRepository;
import br.ifpb.edu.clai.repository.PeiRepository;
import br.ifpb.edu.clai.repository.PlanoAcaoRepository;
import br.ifpb.edu.clai.repository.RaiRepository;
import br.ifpb.edu.clai.repository.RelatorioAtendimentoRepository;
import br.ifpb.edu.clai.repository.RelatorioObservacaoRepository;
import br.ifpb.edu.clai.repository.RelatorioPeriodoRepository;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import br.ifpb.edu.clai.service.UsuarioService;

@Controller
public class HomeController {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final AlunoRepository alunoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final RelatorioAtendimentoRepository relatorioAtendimentoRepository;
    private final EstudoDeCasoRepository estudoDeCasoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final RaiRepository raiRepository;
    private final PlanoAcaoRepository planoAcaoRepository;
    private final RelatorioObservacaoRepository relatorioObservacaoRepository;
    private final RelatorioPeriodoRepository relatorioPeriodoRepository;
    private final AtividadeRecenteRepository atividadeRecenteRepository;
    private final br.ifpb.edu.clai.service.PresencaEquipeService presencaEquipeService;

    public HomeController(
            UsuarioRepository usuarioRepository,
            UsuarioService usuarioService,
            AlunoRepository alunoRepository,
            AgendamentoRepository agendamentoRepository,
            RelatorioAtendimentoRepository relatorioAtendimentoRepository,
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            RaiRepository raiRepository,
            PlanoAcaoRepository planoAcaoRepository,
            RelatorioObservacaoRepository relatorioObservacaoRepository,
            AtividadeRecenteRepository atividadeRecenteRepository,
            RelatorioPeriodoRepository relatorioPeriodoRepository, br.ifpb.edu.clai.service.PresencaEquipeService presencaEquipeService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.alunoRepository = alunoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.relatorioAtendimentoRepository = relatorioAtendimentoRepository;
        this.estudoDeCasoRepository = estudoDeCasoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.planoAcaoRepository = planoAcaoRepository;
        this.relatorioObservacaoRepository = relatorioObservacaoRepository;
        this.atividadeRecenteRepository = atividadeRecenteRepository;
        this.relatorioPeriodoRepository = relatorioPeriodoRepository;
        this.presencaEquipeService = presencaEquipeService;
    }

    @GetMapping("/visao-geral")
    public String inicio(Model model) {
        ZoneId zona = ZoneId.systemDefault();
        LocalDate hoje = LocalDate.now(zona);
        LocalDate limiteProximosDias = hoje.plusDays(7);
        DateTimeFormatter fmtData = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fmtDataHora = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");
        DateTimeFormatter fmtHora = DateTimeFormatter.ofPattern("HH:mm");

        List<Aluno> alunos = alunoRepository.findAll();
        List<Agendamento> agendamentos = agendamentoRepository.findAll();
        List<RelatorioAtendimento> relatorios = relatorioAtendimentoRepository.findAll();
        List<EstudoDeCaso> estudosCaso = estudoDeCasoRepository.findAll();
        List<Pei> peis = peiRepository.findAll();
        List<Pea> peas = peaRepository.findAll();
        List<Rai> rais = raiRepository.findAll();
        List<PlanoAcao> planosAcao = planoAcaoRepository.findAll();
        List<RelatorioObservacao> relatoriosObs = relatorioObservacaoRepository.findAll();

        long totalAlunos = alunos.size();

        Map<String, String> nomesPorAlunoId = alunos.stream()
                .filter(a -> a.getId() != null)
                .collect(Collectors.toMap(
                        Aluno::getId,
                        a -> a.getNome() != null ? a.getNome() : "Estudante sem nome",
                        (existente, novo) -> existente));

        List<AlunoModalItem> listaAlunosModal = alunos.stream()
                .filter(a -> a.getId() != null)
                .sorted(Comparator.comparing(
                        a -> a.getNome() != null ? a.getNome().toLowerCase(Locale.ROOT) : ""))
                .map(a -> {
                    String matricula = (a.getMatricula() != null && a.getMatricula().getNumeroMatricula() != null)
                            ? a.getMatricula().getNumeroMatricula()
                            : "Sem matrícula";
                    String curso = (a.getMatricula() != null && a.getMatricula().getCurso() != null
                            && !a.getMatricula().getCurso().isBlank())
                            ? a.getMatricula().getCurso()
                            : "Curso não informado";
                    return new AlunoModalItem(
                            a.getId(),
                            a.getNome() != null ? a.getNome() : "Estudante",
                            matricula,
                            curso);
                })
                .toList();

        long atendimentosAgendados = agendamentos.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.AGENDADO)
                .count();
        long atendimentosRealizados = agendamentos.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.REALIZADO)
                .count();
        long atendimentosCancelados = agendamentos.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.CANCELADO)
                .count();

        List<AgendamentoModalItem> listaAgendamentosModal = agendamentos.stream()
                .filter(ag -> ag.getId() != null)
                .sorted(Comparator.comparing(
                        Agendamento::getData,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(20)
                .map(ag -> {
                    String nomeAluno = nomesPorAlunoId.getOrDefault(ag.getAlunoId(), "Estudante");
                    String dataFmt = ag.getData() != null ? ag.getData().format(fmtData) : "Sem data";
                    String horario = "";
                    if (ag.getHoraInicio() != null) {
                        horario = ag.getHoraInicio().format(fmtHora);
                        if (ag.getHoraFim() != null) {
                            horario += " - " + ag.getHoraFim().format(fmtHora);
                        }
                    }
                    String modalidade = (ag.getModalidade() != null && !ag.getModalidade().isBlank())
                            ? ag.getModalidade()
                            : "Não informada";
                    String statusCodigo = ag.getStatus() != null ? ag.getStatus().name() : "AGENDADO";
                    String statusLabel = switch (statusCodigo) {
                        case "REALIZADO" -> "Realizado";
                        case "CANCELADO" -> "Cancelado";
                        default -> "Agendado";
                    };
                    return new AgendamentoModalItem(
                            ag.getId(),
                            nomeAluno,
                            dataFmt,
                            horario,
                            modalidade,
                            statusCodigo,
                            statusLabel);
                })
                .toList();

        long totalEstudosCaso = estudosCaso.size();
        long totalPeis = peis.size();
        long totalPeas = peas.size();
        long totalRais = rais.size();
        long totalPlanosAcao = planosAcao.size();
        long totalRelatoriosObs = relatoriosObs.size();
        long totalDocumentosPedagogicos = totalEstudosCaso + totalPeis + totalPeas
                + totalRais + totalPlanosAcao + totalRelatoriosObs;

        Set<String> alunosComPei = peis.stream()
                .map(Pei::getAlunoId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());

        List<PendenciaAlunoPeiItem> listaAlunosSemPei = alunos.stream()
                .filter(a -> a.getId() != null && !alunosComPei.contains(a.getId()))
                .map(a -> {
                    String matricula = (a.getMatricula() != null && a.getMatricula().getNumeroMatricula() != null)
                            ? a.getMatricula().getNumeroMatricula()
                            : "Sem matrícula";
                    String curso = (a.getMatricula() != null && a.getMatricula().getCurso() != null
                            && !a.getMatricula().getCurso().isBlank())
                            ? a.getMatricula().getCurso()
                            : "Curso não informado";
                    return new PendenciaAlunoPeiItem(
                            a.getId(),
                            a.getNome() != null ? a.getNome() : "Estudante",
                            matricula,
                            curso);
                })
                .toList();

        List<PendenciaRetornoItem> listaRetornosProximos = relatorios.stream()
                .filter(r -> Boolean.TRUE.equals(r.getNecessitaAcompanhamento()))
                .filter(r -> r.getDataProximoAcompanhamento() != null
                        && !r.getDataProximoAcompanhamento().isAfter(limiteProximosDias))
                .sorted(Comparator.comparing(RelatorioAtendimento::getDataProximoAcompanhamento))
                .map(r -> {
                    String nomeAluno = nomesPorAlunoId.getOrDefault(r.getAlunoId(), "Estudante");
                    String titulo = (r.getTitulo() != null && !r.getTitulo().isBlank())
                            ? r.getTitulo()
                            : "Atendimento sem título";
                    boolean atrasado = r.getDataProximoAcompanhamento().isBefore(hoje);
                    return new PendenciaRetornoItem(
                            r.getId(),
                            nomeAluno,
                            titulo,
                            r.getDataProximoAcompanhamento().format(fmtData),
                            atrasado);
                })
                .toList();

        long alunosSemPei = listaAlunosSemPei.size();
        long retornosProximosOuVencidos = listaRetornosProximos.size();
        long totalPendenciasUrgentes = alunosSemPei + retornosProximosOuVencidos;

        List<AtividadeRecente> historicoBruto = atividadeRecenteRepository.findTop50ByOrderByDataHoraDesc();
        List<AtividadeRecenteItem> historicoCompleto = historicoBruto.stream()
                .map(a -> new AtividadeRecenteItem(
                        a.getTitulo(),
                        a.getDescricao(),
                        a.getDataHora() != null ? a.getDataHora().format(fmtDataHora) : "",
                        a.getTipo() != null ? a.getTipo() : "agendamento",
                        a.getIcone() != null ? a.getIcone() : "/icons/calendar-clock.svg",
                        a.getLink() != null ? a.getLink() : "/"))
                .toList();

        List<AtividadeRecenteItem> atividadesRecentes = historicoCompleto.stream()
                .limit(6)
                .toList();

        Map<String, Long> alunosPorCurso = new LinkedHashMap<>();
        Map<String, Long> motivosBuscaClai = new LinkedHashMap<>();
        for (Aluno a : alunos) {
            String curso = (a.getMatricula() != null
                    && a.getMatricula().getCurso() != null
                    && !a.getMatricula().getCurso().isBlank())
                    ? a.getMatricula().getCurso().trim()
                    : "Não informado";
            alunosPorCurso.merge(curso, 1L, Long::sum);

            String mot = (a.getMotivoBuscaClai() != null && !a.getMotivoBuscaClai().isBlank())
                    ? a.getMotivoBuscaClai().trim()
                    : "Não informado / Cadastro anterior";
            motivosBuscaClai.merge(mot, 1L, Long::sum);
        }

        Map<String, Long> documentosPorTipo = new LinkedHashMap<>();
        documentosPorTipo.put("Estudos de Caso", totalEstudosCaso);
        documentosPorTipo.put("PEIs", totalPeis);
        documentosPorTipo.put("PEAs", totalPeas);
        documentosPorTipo.put("RAIs", totalRais);
        documentosPorTipo.put("Planos de Ação", totalPlanosAcao);
        documentosPorTipo.put("Rel. de Observação", totalRelatoriosObs);

        Map<String, Long> atendimentosPorModalidade = new LinkedHashMap<>();
        for (Agendamento ag : agendamentos) {
            String mod = (ag.getModalidade() != null && !ag.getModalidade().isBlank())
                    ? ag.getModalidade().trim()
                    : "Não informada";
            atendimentosPorModalidade.merge(mod, 1L, Long::sum);
        }

        Map<String, Long> atendimentosPorTipo = new LinkedHashMap<>();
        for (RelatorioAtendimento r : relatorios) {
            String tipo = (r.getTipoAtendimento() != null && !r.getTipoAtendimento().isBlank())
                    ? r.getTipoAtendimento().trim()
                    : "Não informado";
            atendimentosPorTipo.merge(tipo, 1L, Long::sum);
        }

        DateTimeFormatter fmtBanner = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"));
        model.addAttribute("dataAtualFormatada", hoje.format(fmtBanner));

        model.addAttribute("totalAlunos", totalAlunos);
        model.addAttribute("listaAlunosModal", listaAlunosModal);

        model.addAttribute("atendimentosAgendados", atendimentosAgendados);
        model.addAttribute("atendimentosRealizados", atendimentosRealizados);
        model.addAttribute("atendimentosCancelados", atendimentosCancelados);
        model.addAttribute("listaAgendamentosModal", listaAgendamentosModal);

        model.addAttribute("totalDocumentosPedagogicos", totalDocumentosPedagogicos);
        model.addAttribute("totalEstudosCaso", totalEstudosCaso);
        model.addAttribute("totalPeis", totalPeis);
        model.addAttribute("totalPeas", totalPeas);
        model.addAttribute("totalRais", totalRais);
        model.addAttribute("totalPlanosAcao", totalPlanosAcao);
        model.addAttribute("totalRelatoriosObs", totalRelatoriosObs);

        model.addAttribute("totalPendenciasUrgentes", totalPendenciasUrgentes);
        model.addAttribute("alunosSemPei", alunosSemPei);
        model.addAttribute("retornosProximosOuVencidos", retornosProximosOuVencidos);
        model.addAttribute("listaAlunosSemPei", listaAlunosSemPei);
        model.addAttribute("listaRetornosProximos", listaRetornosProximos);

        model.addAttribute("atividadesRecentes", atividadesRecentes);
        model.addAttribute("historicoCompleto", historicoCompleto);

        model.addAttribute("chartAlunosPorCurso", alunosPorCurso);
        model.addAttribute("chartMotivosBusca", motivosBuscaClai);
        model.addAttribute("chartDocumentosPorTipo", documentosPorTipo);
        model.addAttribute("chartAtendimentosModalidade", atendimentosPorModalidade);
        model.addAttribute("chartAtendimentosTipo", atendimentosPorTipo);

        model.addAttribute("relatoriosPeriodoGerados", relatorioPeriodoRepository.findTop20ByOrderByDataGeracaoDesc());

        var loginsOnline = presencaEquipeService.loginsOnlineAgora();
        List<Usuario> todosUsuarios = usuarioRepository.findAll();

        java.util.function.Function<Usuario, Map<String, String>> mapearMembro = u -> {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("id", u.getId() != null ? u.getId() : "");
            item.put("nome", u.getNome() != null ? u.getNome() : "Membro CLAI");
            item.put("cargo", u.getCargo() != null && !u.getCargo().isBlank() ? u.getCargo() : "Equipe Técnica · CLAI");
            item.put("email", u.getLogin() != null ? u.getLogin() : "");
            Map<String, String> pres = presencaEquipeService.descreverPresenca(u, loginsOnline);
            item.put("online", pres.get("online"));
            item.put("status", pres.get("label"));
            item.put("badgeBg", pres.get("bg"));
            item.put("badgeColor", pres.get("color"));
            item.put("borderColor", pres.get("border"));
            item.put("ultimoAcesso", pres.get("ultimoAcesso"));
            return item;
        };

        var equipeClai = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && (u.getTipoVinculo() == null || "SERVIDOR_CLAI".equalsIgnoreCase(u.getTipoVinculo())))
                .map(mapearMembro)
                .toList();

        var coordenadoresCurso = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo()))
                .map(mapearMembro)
                .toList();

        var docentesRede = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && "DOCENTE".equalsIgnoreCase(u.getTipoVinculo()))
                .map(mapearMembro)
                .toList();

        var especialistasRede = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && "MEDICO_ESPECIALISTA".equalsIgnoreCase(u.getTipoVinculo()))
                .map(mapearMembro)
                .toList();

        List<Usuario> solicitacoesPendentes = todosUsuarios.stream()
                .filter(u -> "PENDENTE".equalsIgnoreCase(u.getStatusAprovacao())
                        || (!u.isAtivo() && !"INDEFERIDO".equalsIgnoreCase(u.getStatusAprovacao())))
                .toList();

        model.addAttribute("equipeClai", equipeClai);
        model.addAttribute("coordenadoresCurso", coordenadoresCurso);
        model.addAttribute("docentesRede", docentesRede);
        model.addAttribute("especialistasRede", especialistasRede);
        model.addAttribute("solicitacoesPendentes", solicitacoesPendentes);
        return "home";
    }

    @PostMapping("/visao-geral/acessos/{id}/deferir")
    public String deferirAcessoModal(
            @PathVariable String id,
            @RequestParam(defaultValue = "false") boolean definirCoordenador,
            @RequestParam(required = false) String cursoCoordenado,
            @RequestParam(required = false) String profissionalReferenciaId) {
        usuarioService.aceitarSolicitacaoCompleta(id, definirCoordenador, cursoCoordenado, profissionalReferenciaId);
        return "redirect:/visao-geral";
    }

    @PostMapping("/visao-geral/acessos/{id}/indeferir")
    public String indeferirAcessoModal(@PathVariable String id, @RequestParam String motivo) {
        usuarioService.recusarComMotivo(id, motivo);
        return "redirect:/visao-geral";
    }

    @PostMapping("/visao-geral/equipe/{id}/atribuir-coordenador")
    public String atribuirCoordenadorEquipe(@PathVariable String id, @RequestParam String cursoCoordenado) {
        usuarioService.aceitarSolicitacaoComCoordenacao(id, true, cursoCoordenado);
        return "redirect:/visao-geral";
    }

    @PostMapping("/visao-geral/equipe/{id}/remover-coordenador")
    public String removerCoordenadorEquipe(@PathVariable String id) {
        usuarioService.removerCoordenacao(id);
        return "redirect:/visao-geral";
    }

    public record AtividadeRecenteItem(
            String titulo,
            String nomeAluno,
            String dataFormatada,
            String tipo,
            String icone,
            String link) {
    }

    public record AlunoModalItem(
            String id,
            String nome,
            String matricula,
            String curso) {
    }

    public record AgendamentoModalItem(
            String id,
            String nomeAluno,
            String dataFormatada,
            String horario,
            String modalidade,
            String statusCodigo,
            String statusLabel) {
    }

    public record PendenciaAlunoPeiItem(
            String alunoId,
            String nome,
            String matricula,
            String curso) {
    }

    public record PendenciaRetornoItem(
            String relatorioId,
            String nomeAluno,
            String tituloAtendimento,
            String dataPrevista,
            boolean atrasado) {
    }
}
