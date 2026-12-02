package br.ifpb.edu.clai.controller;

import java.time.*;
import java.time.format.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;
import br.ifpb.edu.clai.service.*;

@Controller
public class InicioController {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FMT_EXTENSO = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", PT_BR);
    private static final DateTimeFormatter FMT_DIA_MES = DateTimeFormatter.ofPattern("dd/MM", PT_BR);
    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);
    private static final DateTimeFormatter FMT_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", PT_BR);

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
    private final AtividadeRecenteRepository atividadeRecenteRepository;
    private final VinculoAcompanhamentoService vinculoService;

    public InicioController(
            UsuarioRepository usuarioRepository, UsuarioService usuarioService,
            AlunoRepository alunoRepository, AgendamentoRepository agendamentoRepository,
            RelatorioAtendimentoRepository relatorioAtendimentoRepository,
            EstudoDeCasoRepository estudoDeCasoRepository, PeiRepository peiRepository,
            PeaRepository peaRepository, RaiRepository raiRepository,
            PlanoAcaoRepository planoAcaoRepository, RelatorioObservacaoRepository relatorioObservacaoRepository,
            AtividadeRecenteRepository atividadeRecenteRepository, VinculoAcompanhamentoService vinculoService) {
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
        this.vinculoService = vinculoService;
    }

    @GetMapping("/")
    public String exibirInicio(Model model) {
        ZoneId zona = ZoneId.of("America/Sao_Paulo");
        LocalDate hoje = LocalDate.now(zona);
        int hora = LocalTime.now(zona).getHour();
        String saudacao = hora < 12 ? "Bom dia" : (hora < 18 ? "Boa tarde" : "Boa noite");

        Usuario usuarioAtual = vinculoService.obterUsuarioLogado().orElse(null);
        String nomeCompleto = usuarioAtual != null && usuarioAtual.getNome() != null ? usuarioAtual.getNome().trim() : "Servidor CLAI";
        String primeiroNome = nomeCompleto.split("\s+")[0];
        String uidAtual = usuarioAtual != null ? usuarioAtual.getId() : null;
        String statusAtual = (usuarioAtual != null && usuarioAtual.getStatusPresenca() != null && !usuarioAtual.getStatusPresenca().isBlank())
                ? usuarioAtual.getStatusPresenca() : "DISPONIVEL";
        String matriculaSuap = (usuarioAtual != null && usuarioAtual.getMatriculaSiape() != null && !usuarioAtual.getMatriculaSiape().isBlank())
                ? usuarioAtual.getMatriculaSiape() : "—";

        List<Aluno> todosAlunos = alunoRepository.findAll();
        Map<String, Aluno> mapaAlunos = new HashMap<>();
        for (Aluno a : todosAlunos) if (a.getId() != null) mapaAlunos.put(a.getId(), a);

        List<Pei> todosPeis = peiRepository.findAll();
        Set<String> alunosComPei = new HashSet<>();
        Map<String, String> peiParaAluno = new HashMap<>();
        for (Pei p : todosPeis) {
            if (p.getAlunoId() != null) {
                alunosComPei.add(p.getAlunoId());
                if (p.getId() != null) peiParaAluno.put(p.getId(), p.getAlunoId());
            }
        }
        Map<String, String> peaParaAluno = new HashMap<>();
        for (Pea pea : peaRepository.findAll()) {
            String alId = pea.getPeiId() != null ? peiParaAluno.get(pea.getPeiId()) : null;
            if (pea.getId() != null && alId != null) peaParaAluno.put(pea.getId(), alId);
        }

        // 1. Carteira do servidor: Referência Principal vs Acesso Compartilhado
        Set<String> idsMinhaCarteira = new LinkedHashSet<>();
        List<AlunoCarteiraItem> meusAlunosLista = new ArrayList<>();
        int totalCompartilhados = 0;

        for (Aluno al : todosAlunos) {
            if (al.getId() == null) continue;
            boolean ehRefId = uidAtual != null && uidAtual.equals(al.getProfissionalReferenciaId());
            boolean ehRefNome = al.getProfissionalReferencia() != null && al.getProfissionalReferencia().trim().equalsIgnoreCase(nomeCompleto);
            boolean ehVincId = uidAtual != null && al.getProfissionaisVinculadosIds() != null && al.getProfissionaisVinculadosIds().contains(uidAtual);

            if (ehRefId || ehRefNome || ehVincId) {
                boolean compartilhado = !(ehRefId || ehRefNome) && ehVincId;
                if (compartilhado) totalCompartilhados++;
                idsMinhaCarteira.add(al.getId());
                String mat = al.getMatricula() != null && al.getMatricula().getNumeroMatricula() != null ? al.getMatricula().getNumeroMatricula() : "—";
                String curso = al.getMatricula() != null && al.getMatricula().getCurso() != null ? al.getMatricula().getCurso() : "Curso não informado";
                meusAlunosLista.add(new AlunoCarteiraItem(
                        al.getId(), al.getNome(), gerarIniciais(al.getNome()), mat, curso,
                        compartilhado ? "Compartilhado" : "Referência Principal", compartilhado, alunosComPei.contains(al.getId())));
            }
        }

        // 2. Documentos vinculados aos alunos da carteira
        List<DocCarteiraItem> docsLista = new ArrayList<>();
        for (EstudoDeCaso e : estudoDeCasoRepository.findAll()) {
            if (idsMinhaCarteira.contains(e.getAlunoId())) {
                Aluno a = mapaAlunos.get(e.getAlunoId());
                docsLista.add(new DocCarteiraItem("Estudo de Caso", a != null ? a.getNome() : "Estudante", "/estudos-de-caso/" + e.getId()));
            }
        }
        for (Pei p : todosPeis) {
            if (idsMinhaCarteira.contains(p.getAlunoId())) {
                Aluno a = mapaAlunos.get(p.getAlunoId());
                docsLista.add(new DocCarteiraItem("PEI", a != null ? a.getNome() : "Estudante", "/peis/" + p.getId()));
            }
        }
        for (Pea pea : peaRepository.findAll()) {
            String alId = pea.getPeiId() != null ? peiParaAluno.get(pea.getPeiId()) : null;
            if (alId != null && idsMinhaCarteira.contains(alId)) {
                Aluno a = mapaAlunos.get(alId);
                docsLista.add(new DocCarteiraItem("PEA", a != null ? a.getNome() : "Estudante", "/peas/" + pea.getId()));
            }
        }
        for (Rai r : raiRepository.findAll()) {
            String alId = r.getPeaId() != null ? peaParaAluno.get(r.getPeaId()) : null;
            if (alId != null && idsMinhaCarteira.contains(alId)) {
                Aluno a = mapaAlunos.get(alId);
                docsLista.add(new DocCarteiraItem("RAI", a != null ? a.getNome() : "Estudante", "/rais/" + r.getId()));
            }
        }
        for (PlanoAcao pa : planoAcaoRepository.findAll()) {
            if (idsMinhaCarteira.contains(pa.getAlunoId())) {
                Aluno a = mapaAlunos.get(pa.getAlunoId());
                docsLista.add(new DocCarteiraItem("Plano de Ação", a != null ? a.getNome() : "Estudante", "/planos-acao/" + pa.getId()));
            }
        }
        for (RelatorioObservacao ro : relatorioObservacaoRepository.findAll()) {
            if (idsMinhaCarteira.contains(ro.getAlunoId())) {
                Aluno a = mapaAlunos.get(ro.getAlunoId());
                docsLista.add(new DocCarteiraItem("Relatório de Observação", a != null ? a.getNome() : "Estudante", "/relatorios-observacao/" + ro.getId()));
            }
        }

        // 3. Agendamentos (4 status + agenda diária + grade semanal 7 dias)
        List<Agendamento> todosAg = agendamentoRepository.findAll();
        long countAgendados = 0, countPendentes = 0, countFinalizados = 0, countCancelados = 0, atendimentosMes = 0;
        YearMonth mesAtual = YearMonth.from(hoje);
        List<AgendaLinhaItem> agendaDiaria = new ArrayList<>();
        List<AgendaLinhaItem> meusAtendimentosModal = new ArrayList<>();

        LocalDate inicioSemana = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<DiaSemanaColuna> semanaCols = new ArrayList<>();
        Map<LocalDate, List<AgendaLinhaItem>> mapaSemana = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = inicioSemana.plusDays(i);
            mapaSemana.put(d, new ArrayList<>());
        }

        for (Agendamento ag : todosAg) {
            boolean meu = (ag.getProfissionalResponsavel() != null && ag.getProfissionalResponsavel().trim().equalsIgnoreCase(nomeCompleto))
                    || (ag.getAlunoId() != null && idsMinhaCarteira.contains(ag.getAlunoId()));
            if (!meu) continue;

            Aluno al = ag.getAlunoId() != null ? mapaAlunos.get(ag.getAlunoId()) : null;
            String nomeAl = al != null ? al.getNome() : "Estudante CLAI";
            String cursoAl = (al != null && al.getMatricula() != null && al.getMatricula().getCurso() != null) ? al.getMatricula().getCurso() : "IFPB";
            String horaIni = ag.getHoraInicio() != null ? ag.getHoraInicio().toString() : "08:00";
            String horaFim = ag.getHoraFim() != null ? ag.getHoraFim().toString() : "";
            String mod = ag.getModalidade() != null ? ag.getModalidade() : "Presencial";
            String dataStr = ag.getData() != null ? ag.getData().format(FMT_DATA) : "—";
            StatusAgendamento st = ag.getStatus() != null ? ag.getStatus() : StatusAgendamento.AGENDADO;

            if (st == StatusAgendamento.CANCELADO) countCancelados++;
            else if (st == StatusAgendamento.REALIZADO) {
                countFinalizados++;
                if (ag.getData() != null && YearMonth.from(ag.getData()).equals(mesAtual)) atendimentosMes++;
            } else {
                if (ag.getData() != null && ag.getData().isBefore(hoje)) countPendentes++;
                else countAgendados++;
            }

            AgendaLinhaItem linha = new AgendaLinhaItem(ag.getId(), ag.getAlunoId(), nomeAl, cursoAl, dataStr, horaIni, horaFim, mod, st.name(), ag.getData() != null && ag.getData().equals(hoje));
            meusAtendimentosModal.add(linha);

            if (ag.getData() != null && st != StatusAgendamento.CANCELADO) {
                if (ag.getData().equals(hoje)) agendaDiaria.add(linha);
                if (mapaSemana.containsKey(ag.getData())) mapaSemana.get(ag.getData()).add(linha);
            }
        }
        // Contar também relatórios emitidos diretamente no mês
        for (RelatorioAtendimento ra : relatorioAtendimentoRepository.findAll()) {
            if (ra.getDataAtendimento() != null && YearMonth.from(ra.getDataAtendimento()).equals(mesAtual)) {
                boolean meuRel = (ra.getProfissionalResponsavel() != null && ra.getProfissionalResponsavel().trim().equalsIgnoreCase(nomeCompleto))
                        || idsMinhaCarteira.contains(ra.getAlunoId());
                if (meuRel && countFinalizados == 0) atendimentosMes++;
            }
        }

        String[] nomesDias = {"Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"};
        int idxDia = 0;
        for (Map.Entry<LocalDate, List<AgendaLinhaItem>> ent : mapaSemana.entrySet()) {
            LocalDate d = ent.getKey();
            semanaCols.add(new DiaSemanaColuna(nomesDias[idxDia++], d.format(FMT_DIA_MES), d.equals(hoje), ent.getValue()));
        }

        // 4. Pendências Prioritárias
        List<PendenciaItem> pendencias = new ArrayList<>();
        for (AlunoCarteiraItem ac : meusAlunosLista) {
            if (!ac.possuiPei()) {
                pendencias.add(new PendenciaItem("Sem PEI", ac.nome() + " sem Plano Educacional", "Atrasado", "/peis/novo?alunoId=" + ac.id()));
            }
        }
        if (countPendentes > 0) {
            pendencias.add(new PendenciaItem("Atendimento", countPendentes + " atendimento(s) aguardando finalização", "Pendente", "/agendamentos"));
        }

        // 5. Histórico Individual de Atividades
        String primeiroNomeNorm = primeiroNome.toLowerCase(PT_BR);
        String nomeCompletoNorm = nomeCompleto.toLowerCase(PT_BR);
        List<HistoricoIndivItem> historicoIndividual = atividadeRecenteRepository.findAll().stream()
                .filter(at -> {
                    String desc = (at.getDescricao() != null ? at.getDescricao() : "").toLowerCase(PT_BR);
                    String tit = (at.getTitulo() != null ? at.getTitulo() : "").toLowerCase(PT_BR);
                    return desc.contains(nomeCompletoNorm) || desc.contains(primeiroNomeNorm) || tit.contains(primeiroNomeNorm);
                })
                .sorted(Comparator.comparing(AtividadeRecente::getDataHora, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(at -> new HistoricoIndivItem(
                        at.getTitulo() != null ? at.getTitulo() : "Atividade registrada",
                        at.getDescricao() != null ? at.getDescricao() : "",
                        at.getDataHora() != null ? at.getDataHora().format(FMT_DATA_HORA) : "Recente",
                        (at.getLink() != null && !at.getLink().isBlank()) ? at.getLink() : "/alunos"))
                .toList();

        // 6. Solicitações Pendentes e Servidores para o Modal Gerir Acessos
        List<Usuario> todosUsuarios = usuarioRepository.findAll();
        List<Usuario> solicitacoesPendentes = todosUsuarios.stream()
                .filter(u -> "PENDENTE".equalsIgnoreCase(u.getStatusAprovacao()) || (!u.isAtivo() && !"INDEFERIDO".equalsIgnoreCase(u.getStatusAprovacao())))
                .toList();
        List<Usuario> equipeClai = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && (u.getTipoVinculo() == null || "SERVIDOR_CLAI".equalsIgnoreCase(u.getTipoVinculo())))
                .toList();

        String textoExt = hoje.format(FMT_EXTENSO);
        textoExt = textoExt.substring(0, 1).toUpperCase(PT_BR) + textoExt.substring(1);

        model.addAttribute("saudacao", saudacao);
        model.addAttribute("nomeCompleto", nomeCompleto);
        model.addAttribute("dataExtenso", textoExt);
        model.addAttribute("statusPresencaAtual", statusAtual);
        model.addAttribute("matriculaSuap", matriculaSuap);

        model.addAttribute("atendimentosMes", atendimentosMes);
        model.addAttribute("totalMinhaCarteira", idsMinhaCarteira.size());
        model.addAttribute("totalCompartilhados", totalCompartilhados);
        model.addAttribute("totalPendencias", pendencias.size());
        model.addAttribute("totalDocumentosCarteira", docsLista.size());

        model.addAttribute("countAgendados", countAgendados);
        model.addAttribute("countPendentes", countPendentes);
        model.addAttribute("countFinalizados", countFinalizados);
        model.addAttribute("countCancelados", countCancelados);

        model.addAttribute("meusAlunosLista", meusAlunosLista);
        model.addAttribute("meusAtendimentosModal", meusAtendimentosModal);
        model.addAttribute("docsLista", docsLista);
        model.addAttribute("pendencias", pendencias);
        model.addAttribute("semanaCols", semanaCols);
        model.addAttribute("agendaDiaria", agendaDiaria);
        model.addAttribute("historicoIndividual", historicoIndividual);
        model.addAttribute("solicitacoesPendentes", solicitacoesPendentes);
        List<Usuario> docentesAtivos = todosUsuarios.stream()
                .filter(u -> u.isAtivo() && ("DOCENTE".equalsIgnoreCase(u.getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo())))
                .toList();
        model.addAttribute("docentesAtivos", docentesAtivos);
        model.addAttribute("equipeClai", equipeClai);
        return "inicio";
    }

    @PostMapping("/inicio/status-presenca")
    public String atualizarStatusPresenca(@RequestParam String statusPresenca) {
        vinculoService.obterUsuarioLogado().ifPresent(u -> { u.setStatusPresenca(statusPresenca); usuarioRepository.save(u); });
        return "redirect:/";
    }

    @PostMapping("/inicio/acessos/{id}/deferir")
    public String deferirAcessoInicio(@PathVariable String id,
            @RequestParam(defaultValue = "false") boolean definirCoordenador,
            @RequestParam(required = false) String cursoCoordenado,
            @RequestParam(required = false) String profissionalReferenciaId) {
        usuarioService.aceitarSolicitacaoCompleta(id, definirCoordenador, cursoCoordenado, profissionalReferenciaId);
        return "redirect:/";
    }

    
    @PostMapping("/inicio/docentes/{id}/atribuir-coordenador")
    public String atribuirCoordenadorInicio(@PathVariable String id, @RequestParam String cursoCoordenado) {
        usuarioService.aceitarSolicitacaoComCoordenacao(id, true, cursoCoordenado);
        return "redirect:/";
    }

    @PostMapping("/inicio/docentes/{id}/remover-coordenador")
    public String removerCoordenadorInicio(@PathVariable String id) {
        usuarioService.removerCoordenacao(id);
        return "redirect:/";
    }

    @PostMapping("/inicio/acessos/{id}/indeferir")
    public String indeferirAcessoInicio(@PathVariable String id, @RequestParam String motivo) {
        usuarioService.recusarComMotivo(id, motivo);
        return "redirect:/";
    }

    private String gerarIniciais(String nome) {
        if (nome == null || nome.isBlank()) return "CL";
        String[] p = nome.trim().split("\s+");
        return p.length == 1 ? p[0].substring(0, Math.min(2, p[0].length())).toUpperCase(PT_BR)
                : (p[0].substring(0, 1) + p[p.length - 1].substring(0, 1)).toUpperCase(PT_BR);
    }

    public record AlunoCarteiraItem(String id, String nome, String iniciais, String matricula, String curso, String papel, boolean compartilhado, boolean possuiPei) {}
    public record DocCarteiraItem(String tipo, String nomeAluno, String link) {}
    public record AgendaLinhaItem(String id, String alunoId, String nomeAluno, String curso, String data, String horaInicio, String horaFim, String modalidade, String status, boolean hoje) {}
    public record DiaSemanaColuna(String diaCurto, String dataCurta, boolean hoje, List<AgendaLinhaItem> eventos) {}
    public record PendenciaItem(String categoria, String titulo, String tag, String link) {}
    public record HistoricoIndivItem(String titulo, String descricao, String dataHora, String link) {}
}
