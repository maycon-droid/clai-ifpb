package br.ifpb.edu.clai.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;
import br.ifpb.edu.clai.service.*;

@Controller
public class PortalDocenteController {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final VinculoAcompanhamentoService vinculoService;
    private final UsuarioRepository usuarioRepository;
    private final AlunoRepository alunoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final RaiRepository raiRepository;
    private final PlanoAcaoRepository planoAcaoRepository;
    private final RelatorioObservacaoRepository relatorioObservacaoRepository;
    private final DisciplinaService disciplinaService;
    private final NotificacaoClaiService notificacaoService;

    public PortalDocenteController(
            VinculoAcompanhamentoService vinculoService,
            UsuarioRepository usuarioRepository,
            AlunoRepository alunoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            RaiRepository raiRepository,
            PlanoAcaoRepository planoAcaoRepository,
            RelatorioObservacaoRepository relatorioObservacaoRepository,
            DisciplinaService disciplinaService,
            NotificacaoClaiService notificacaoService) {
        this.vinculoService = vinculoService;
        this.usuarioRepository = usuarioRepository;
        this.alunoRepository = alunoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.planoAcaoRepository = planoAcaoRepository;
        this.relatorioObservacaoRepository = relatorioObservacaoRepository;
        this.disciplinaService = disciplinaService;
        this.notificacaoService = notificacaoService;
    }

    @GetMapping({"/inicio-docente", "/inicio-coordenador"})
    public String exibirPortalDocente(Model model) {
        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";

        boolean ehCoordenador = "COORDENADOR_CURSO".equalsIgnoreCase(doc.getTipoVinculo());
        String cursoCoordenado = doc.getCursoCoordenado() != null ? doc.getCursoCoordenado().trim() : "";
        List<String> minhasDisciplinas = doc.getDisciplinas() != null ? doc.getDisciplinas() : List.of();
        List<String> meusCursos = doc.getCursosLecionados() != null ? doc.getCursosLecionados() : List.of();
        String nomeDocente = doc.getNome() != null ? doc.getNome().trim() : "Docente IFPB";

        List<Aluno> todosAlunos = alunoRepository.findAll();
        List<Pei> todosPeis = peiRepository.findAll();
        List<Pea> todosPeas = peaRepository.findAll();
        List<RelatorioObservacao> todasObs = relatorioObservacaoRepository.findAll();
        List<Rai> todosRais = raiRepository.findAll();
        List<PlanoAcao> todosPlanos = planoAcaoRepository.findAll();

        Map<String, Pei> peiPorAluno = new HashMap<>();
        Map<String, String> alunoPorPei = new HashMap<>();
        for (Pei p : todosPeis) {
            if (p.getAlunoId() != null) {
                peiPorAluno.put(p.getAlunoId(), p);
                if (p.getId() != null) alunoPorPei.put(p.getId(), p.getAlunoId());
            }
        }

        Map<String, List<Pea>> peasPorAluno = new HashMap<>();
        for (Pea pea : todosPeas) {
            String alId = pea.getPeiId() != null ? alunoPorPei.get(pea.getPeiId()) : null;
            if (alId != null) {
                peasPorAluno.computeIfAbsent(alId, k -> new ArrayList<>()).add(pea);
            }
        }

        Map<String, Rai> raiPorPea = new HashMap<>();
        for (Rai r : todosRais) {
            if (r.getPeaId() != null) raiPorPea.put(r.getPeaId(), r);
        }

        List<EstudanteDocenteCard> cardsEstudantes = new ArrayList<>();
        long peasPendentesCount = 0;
        long totalCursoCoordenadoCount = 0;
        long peisAtivosCursoCount = 0;

        for (Aluno al : todosAlunos) {
            if (al.getId() == null || al.isEncerrado()) continue;

            String cursoAl = (al.getMatricula() != null && al.getMatricula().getCurso() != null)
                ? al.getMatricula().getCurso().trim() : "Curso não informado";
            String matAl = (al.getMatricula() != null && al.getMatricula().getNumeroMatricula() != null)
                ? al.getMatricula().getNumeroMatricula() : "—";

            Pei pei = peiPorAluno.get(al.getId());
            List<Pea> peasDoAluno = peasPorAluno.getOrDefault(al.getId(), List.of());

            // Verifica se o docente foi marcado em algum PEA ou RAI deste estudante
            Pea meuPea = peasDoAluno.stream()
                .filter(p -> (p.getDocente() != null && p.getDocente().trim().equalsIgnoreCase(nomeDocente))
                    || (p.getId() != null && raiPorPea.containsKey(p.getId())
                        && raiPorPea.get(p.getId()).getAssinaturaDocente() != null
                        && raiPorPea.get(p.getId()).getAssinaturaDocente().toLowerCase().contains(nomeDocente.toLowerCase())))
                .findFirst()
                .orElse(null);

            boolean marcadoEmPeaOuRai = (meuPea != null);
            boolean doCursoCoordenado = ehCoordenador && !cursoCoordenado.isBlank()
                && mesmoCurso(cursoAl, cursoCoordenado);

            // REGRA DE PRIVACIDADE:
            // Professor comum vê APENAS estudantes marcados para ele em PEA ou RAI.
            // Coordenador vê seus marcados em PEA/RAI + todos acompanhados do curso coordenado.
            if (!marcadoEmPeaOuRai && !doCursoCoordenado) {
                continue;
            }

            boolean peaPendentePreenchimento = (meuPea != null && (meuPea.getObjetivoGeral() == null || meuPea.getObjetivoGeral().isBlank()));
            if (peaPendentePreenchimento) peasPendentesCount++;
            if (doCursoCoordenado) {
                totalCursoCoordenadoCount++;
                if (pei != null) peisAtivosCursoCount++;
            }

            Rai meuRai = (meuPea != null && meuPea.getId() != null) ? raiPorPea.get(meuPea.getId()) : null;

            String orientacoesPedagogicas = "Aguardando publicação das orientações pedagógicas do PEI pela equipe CLAI.";
            String avaliacaoAdaptada = "Seguir critérios gerais de acessibilidade orientados pela CLAI.";
            if (pei != null) {
                if (pei.getNecessidades() != null && !pei.getNecessidades().isBlank()) {
                    orientacoesPedagogicas = pei.getNecessidades();
                } else if (pei.getCapacidades() != null && !pei.getCapacidades().isBlank()) {
                    orientacoesPedagogicas = pei.getCapacidades();
                }
                if (pei.getAdaptacoesCurriculares() != null && !pei.getAdaptacoesCurriculares().isEmpty()) {
                    StringBuilder sbAdapt = new StringBuilder();
                    for (Pei.AdaptacaoCurricular ac : pei.getAdaptacoesCurriculares()) {
                        if (ac.getComponenteCurricular() != null && !ac.getComponenteCurricular().isBlank()) {
                            sbAdapt.append("• ").append(ac.getComponenteCurricular()).append(": ");
                        }
                        if (ac.getAdaptacao() != null && !ac.getAdaptacao().isBlank()) {
                            sbAdapt.append(ac.getAdaptacao()).append("\n");
                        }
                    }
                    if (!sbAdapt.isEmpty()) avaliacaoAdaptada = sbAdapt.toString().trim();
                } else if (pei.getDificuldades() != null && !pei.getDificuldades().isBlank()) {
                    avaliacaoAdaptada = "Pontos de atenção: " + pei.getDificuldades();
                }
            }

            cardsEstudantes.add(new EstudanteDocenteCard(
                al.getId(), al.getNome(), gerarIniciais(al.getNome()), matAl, cursoAl,
                al.getProfissionalReferencia() != null ? al.getProfissionalReferencia() : "Equipe CLAI",
                pei != null ? pei.getId() : "", pei != null, marcadoEmPeaOuRai && !peaPendentePreenchimento,
                meuPea != null ? meuPea.getId() : "",
                meuPea != null ? meuPea.getComponenteCurricular() : (!minhasDisciplinas.isEmpty() ? minhasDisciplinas.get(0) : ""),
                meuPea != null && meuPea.getSemestreAno() != null ? meuPea.getSemestreAno() : "2026.2",
                meuPea != null && meuPea.getObjetivoGeral() != null ? meuPea.getObjetivoGeral() : "",
                meuPea != null && meuPea.getObjetivosEspecificos() != null ? meuPea.getObjetivosEspecificos() : "",
                meuPea != null && meuPea.getConteudosProgramaticos() != null ? meuPea.getConteudosProgramaticos() : "",
                meuPea != null && meuPea.getMetodologia() != null ? meuPea.getMetodologia() : "",
                meuPea != null && meuPea.getAvaliacao() != null ? meuPea.getAvaliacao() : "",
                meuRai != null && meuRai.getId() != null ? meuRai.getId() : "",
                meuRai != null && meuRai.getAvancosGerais() != null ? meuRai.getAvancosGerais() : "",
                meuRai != null && meuRai.getDificuldadesAprendizagem() != null ? meuRai.getDificuldadesAprendizagem() : "",
                meuRai != null && meuRai.getParecer() != null ? meuRai.getParecer() : "",
                orientacoesPedagogicas, avaliacaoAdaptada,
                marcadoEmPeaOuRai, doCursoCoordenado, peasDoAluno.size()
            ));
        }

        List<NotificacaoClai> alertasParaDocente = notificacaoService.listarRecentes().stream()
            .filter(n -> !n.isConcluida()
                && ("PEA_ATRIBUIDO".equalsIgnoreCase(n.getTipo())
                    || "RAI_ATRIBUIDO".equalsIgnoreCase(n.getTipo())
                    || "CONVOCACAO_PEA_COORD".equalsIgnoreCase(n.getTipo()))
                && n.getMensagem() != null && n.getMensagem().toLowerCase().contains(nomeDocente.toLowerCase()))
            .peek(n -> {
                String lk = n.getLinkDestino();
                if (lk != null) {
                    if (lk.matches("^/peas/[^/]+(/editar)?$")) {
                        String pid = lk.replace("/peas/", "").replace("/editar", "");
                        n.setLinkDestino("/docente/peas/" + pid + "/editar");
                    } else if (lk.matches("^/rais/[^/]+(/editar)?$")) {
                        String rid = lk.replace("/rais/", "").replace("/editar", "");
                        n.setLinkDestino("/docente/rais/" + rid + "/editar");
                    }
                }
            })
            .limit(10)
            .toList();
        long qtdAlertasDocNaoLidas = alertasParaDocente.stream().filter(n -> !n.isLida()).count();

        List<HistoricoDocenteItem> historicoAtuacao = new ArrayList<>();
        Map<String, String> nomeAlunoPorId = new HashMap<>();
        for (Aluno a : todosAlunos) if (a.getId() != null) nomeAlunoPorId.put(a.getId(), a.getNome());

        for (Pea pea : todosPeas) {
            if (pea.getDocente() != null && pea.getDocente().trim().equalsIgnoreCase(nomeDocente)) {
                String alId = pea.getPeiId() != null ? alunoPorPei.get(pea.getPeiId()) : null;
                String alNome = alId != null ? nomeAlunoPorId.getOrDefault(alId, "Estudante") : "Estudante";
                historicoAtuacao.add(new HistoricoDocenteItem(
                    "PEA · " + pea.getComponenteCurricular(),
                    alNome + " (" + (pea.getSemestreAno() != null ? pea.getSemestreAno() : "2026.2") + ")",
                    pea.getDataElaboracao() != null ? pea.getDataElaboracao().format(FMT_DATA) : "—",
                    "Docente",
                    "/peas/" + pea.getId()
                ));
            }
        }
        for (Rai rai : todosRais) {
            if (rai.getAssinaturaDocente() != null && rai.getAssinaturaDocente().toLowerCase().contains(nomeDocente.toLowerCase())) {
                historicoAtuacao.add(new HistoricoDocenteItem(
                    "RAI · Relatório de Acompanhamento",
                    rai.getParecer() != null && !rai.getParecer().isBlank() ? rai.getParecer() : "Avaliação semestral vinculada",
                    rai.getDataElaboracao() != null ? rai.getDataElaboracao().format(FMT_DATA) : "—",
                    "Docente",
                    "/rais/" + rai.getId()
                ));
            }
        }
        for (RelatorioObservacao ro : todasObs) {
            if (ro.getAssistente() != null && ro.getAssistente().toLowerCase().contains(nomeDocente.toLowerCase())) {
                String alNome = nomeAlunoPorId.getOrDefault(ro.getAlunoId(), "Estudante");
                historicoAtuacao.add(new HistoricoDocenteItem(
                    "Observação Pedagógica",
                    alNome + (ro.getContexto() != null ? " · " + ro.getContexto() : ""),
                    ro.getDataObservacao() != null ? ro.getDataObservacao().format(FMT_DATA) : "—",
                    "Docente",
                    "/relatorios-observacao/" + ro.getId()
                ));
            }
        }
        for (PlanoAcao pa : todosPlanos) {
            if (pa.getProfissionalResponsavel() != null && pa.getProfissionalResponsavel().toLowerCase().contains(nomeDocente.toLowerCase())) {
                String alNome = nomeAlunoPorId.getOrDefault(pa.getAlunoId(), "Estudante");
                historicoAtuacao.add(new HistoricoDocenteItem(
                    "Plano de Ação (Coordenação)",
                    alNome + (pa.getDemandasDoCaso() != null ? " · " + pa.getDemandasDoCaso() : ""),
                    pa.getDataElaboracao() != null ? pa.getDataElaboracao().format(FMT_DATA) : "—",
                    "Coordenador",
                    "/planos-acao/" + pa.getId()
                ));
            }
        }

        model.addAttribute("docente", doc);
        model.addAttribute("ehCoordenador", ehCoordenador);
        model.addAttribute("cursoCoordenado", cursoCoordenado);
        model.addAttribute("minhasDisciplinas", minhasDisciplinas);
        model.addAttribute("meusCursos", meusCursos);
        model.addAttribute("disciplinasCatalogo", disciplinaService.listarTodasOrdenadas());
        model.addAttribute("estudantesCards", cardsEstudantes);
        model.addAttribute("totalEstudantes", cardsEstudantes.size());
        model.addAttribute("peasPendentesCount", peasPendentesCount);
        model.addAttribute("totalCursoCoordenadoCount", totalCursoCoordenadoCount);
        model.addAttribute("peisAtivosCursoCount", peisAtivosCursoCount);
        model.addAttribute("docentesCurso", usuarioRepository.findAll().stream()
            .filter(u -> u.isAtivo() && ("DOCENTE".equalsIgnoreCase(u.getTipoVinculo()) || "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo())))
            .toList());
        model.addAttribute("alertasParaDocente", alertasParaDocente);
        model.addAttribute("qtdAlertasDocNaoLidas", qtdAlertasDocNaoLidas);
        model.addAttribute("historicoAtuacao", historicoAtuacao);
        
        java.util.List<java.util.Map<String, String>> meusPeasModal = new ArrayList<>();
        java.util.List<java.util.Map<String, String>> meusRaisModal = new ArrayList<>();
        Map<String, Pea> mapaPeasAll = new HashMap<>();
        for (Pea pAll : peaRepository.findAll()) mapaPeasAll.put(pAll.getId(), pAll);
        Map<String, Pei> mapaPeisAll = new HashMap<>();
        for (Pei peiAll : peiRepository.findAll()) mapaPeisAll.put(peiAll.getId(), peiAll);
        Map<String, Aluno> mapaAlunosAll = new HashMap<>();
        for (Aluno aAll : alunoRepository.findAll()) mapaAlunosAll.put(aAll.getId(), aAll);

        for (Pea pItem : peaRepository.findAll()) {
            if (pItem.getDocente() != null && (pItem.getDocente().trim().equalsIgnoreCase(nomeDocente) || pItem.getDocente().toLowerCase().contains(nomeDocente.toLowerCase()))) {
                Pei peiItem = mapaPeisAll.get(pItem.getPeiId());
                Aluno alItem = peiItem != null ? mapaAlunosAll.get(peiItem.getAlunoId()) : null;
                java.util.Map<String, String> m = new java.util.HashMap<>();
                m.put("id", pItem.getId());
                m.put("disciplina", pItem.getComponenteCurricular() != null ? pItem.getComponenteCurricular() : "Disciplina");
                m.put("semestre", pItem.getSemestreAno() != null ? pItem.getSemestreAno() : "");
                m.put("aluno", alItem != null ? alItem.getNome() : "Estudante");
                m.put("status", (pItem.getObjetivoGeral() != null && !pItem.getObjetivoGeral().isBlank()) ? "Preenchido" : "Pendente");
                meusPeasModal.add(m);
            }
        }
        for (Rai rItem : raiRepository.findAll()) {
            Pea pRel = mapaPeasAll.get(rItem.getPeaId());
            boolean doDoc = (pRel != null && pRel.getDocente() != null && (pRel.getDocente().trim().equalsIgnoreCase(nomeDocente) || pRel.getDocente().toLowerCase().contains(nomeDocente.toLowerCase())))
                || (rItem.getAssinaturaDocente() != null && rItem.getAssinaturaDocente().toLowerCase().contains(nomeDocente.toLowerCase()));
            if (doDoc) {
                Pei peiItem = pRel != null ? mapaPeisAll.get(pRel.getPeiId()) : null;
                Aluno alItem = peiItem != null ? mapaAlunosAll.get(peiItem.getAlunoId()) : null;
                java.util.Map<String, String> m = new java.util.HashMap<>();
                m.put("id", rItem.getId());
                m.put("disciplina", pRel != null && pRel.getComponenteCurricular() != null ? pRel.getComponenteCurricular() : "RAI");
                m.put("periodo", rItem.getPeriodoAvaliado() != null ? rItem.getPeriodoAvaliado() : "Período vigente");
                m.put("aluno", alItem != null ? alItem.getNome() : "Estudante");
                m.put("status", rItem.getEstadoRotulo());
                meusRaisModal.add(m);
            }
        }
        model.addAttribute("meusPeasModal", meusPeasModal);
        model.addAttribute("meusRaisModal", meusRaisModal);
        return "portal-docente";

    }

    @PostMapping("/docente/pea/salvar")
    public String salvarPeaDocente(
            @RequestParam String alunoId, @RequestParam String peiId,
            @RequestParam(required = false) String peaId, @RequestParam String componenteCurricular,
            @RequestParam(required = false) String novaDisciplina, @RequestParam String semestreAno,
            @RequestParam String objetivoGeral, @RequestParam String objetivosEspecificos,
            @RequestParam String conteudosProgramaticos, @RequestParam String metodologia,
            @RequestParam String avaliacao, RedirectAttributes ra) {

        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Aluno aluno = alunoRepository.findById(alunoId).orElse(null);
        if (aluno == null || peiId == null || peiId.isBlank()) {
            ra.addFlashAttribute("mensagemErro", "Estudante ou PEI ativo não encontrado.");
            return "redirect:/inicio-docente";
        }

        String disciplinaFinal = componenteCurricular;
        if ("__NOVA__".equals(componenteCurricular) && novaDisciplina != null && !novaDisciplina.isBlank()) {
            Disciplina d = disciplinaService.registrarSeNaoExistir(novaDisciplina,
                aluno.getMatricula() != null ? aluno.getMatricula().getCurso() : "IFPB", doc.getNome());
            disciplinaFinal = d.getNome();
            if (doc.getDisciplinas() == null) doc.setDisciplinas(new ArrayList<>());
            if (!doc.getDisciplinas().contains(disciplinaFinal)) {
                doc.getDisciplinas().add(disciplinaFinal);
                usuarioRepository.save(doc);
            }
        }

        Pea pea = (peaId != null && !peaId.isBlank()) ? peaRepository.findById(peaId).orElse(new Pea()) : new Pea();
        pea.setPeiId(peiId);
        pea.setComponenteCurricular(disciplinaFinal);
        pea.setSemestreAno(semestreAno != null && !semestreAno.isBlank() ? semestreAno.trim() : "2026.2");
        pea.setDocente(doc.getNome());
        pea.setObjetivoGeral(objetivoGeral.trim());
        pea.setObjetivosEspecificos(objetivosEspecificos.trim());
        pea.setConteudosProgramaticos(conteudosProgramaticos.trim());
        pea.setMetodologia(metodologia.trim());
        pea.setAvaliacao(avaliacao.trim());
        pea.setDataElaboracao(LocalDate.now(ZONA));
        pea.setAssinaturaDocente(doc.getNome() + " (SIAPE: " + (doc.getMatriculaSiape() != null ? doc.getMatriculaSiape() : "—") + ")");
        Pea salvo = peaRepository.save(pea);

        notificacaoService.registrar("PEA_ENVIADO", "PEA enviado: " + disciplinaFinal,
            "Prof. " + doc.getNome() + " preencheu o PEA de " + disciplinaFinal + " para " + aluno.getNome() + ".",
            doc.getNome(), "Docente", aluno.getId(), aluno.getNome(), "/peas/" + salvo.getId());

        ra.addFlashAttribute("mensagemSucesso", "PEA de " + disciplinaFinal + " salvo e notificado à equipe CLAI!");
        return "redirect:/inicio-docente";
    }

    @PostMapping("/docente/rai/salvar")
    public String salvarRaiDocente(
            @RequestParam String alunoId, @RequestParam String peaId,
            @RequestParam(required = false) String raiId,
            @RequestParam String avancosGerais, @RequestParam String dificuldadesAprendizagem,
            @RequestParam String parecer, RedirectAttributes ra) {

        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Aluno aluno = alunoRepository.findById(alunoId).orElse(null);
        if (aluno == null || peaId == null || peaId.isBlank()) {
            ra.addFlashAttribute("mensagemErro", "É necessário ter um PEA vinculado para registrar o RAI.");
            return "redirect:/inicio-docente";
        }

        Rai rai = (raiId != null && !raiId.isBlank()) ? raiRepository.findById(raiId).orElse(new Rai()) : new Rai();
        rai.setPeaId(peaId);
        rai.setAvancosGerais(avancosGerais.trim());
        rai.setDificuldadesAprendizagem(dificuldadesAprendizagem.trim());
        rai.setParecer(parecer.trim());
        rai.setDataElaboracao(LocalDate.now(ZONA));
        rai.setAssinaturaDocente("Prof. " + doc.getNome());
        Rai salvo = raiRepository.save(rai);

        notificacaoService.registrar("RAI_ENVIADO", "RAI preenchido pelo Docente",
            "Prof. " + doc.getNome() + " registrou o Relatório de Acompanhamento Individual (RAI) de " + aluno.getNome() + ".",
            doc.getNome(), "Docente", aluno.getId(), aluno.getNome(), "/rais/" + salvo.getId());

        ra.addFlashAttribute("mensagemSucesso", "RAI registrado e notificado à equipe CLAI!");
        return "redirect:/inicio-docente";
    }

    @PostMapping("/docente/observacao/salvar")
    public String salvarObservacaoDocente(
            @RequestParam String alunoId, @RequestParam String contexto,
            @RequestParam String relato, @RequestParam(required = false) String comportamentosObservados,
            RedirectAttributes ra) {

        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Aluno aluno = alunoRepository.findById(alunoId).orElse(null);
        if (aluno == null) return "redirect:/inicio-docente";

        RelatorioObservacao ro = new RelatorioObservacao();
        ro.setAlunoId(aluno.getId());
        ro.setAssistente("Prof. " + doc.getNome());
        ro.setDataObservacao(LocalDate.now(ZONA));
        ro.setContexto(contexto != null && !contexto.isBlank() ? contexto.trim() : "Observação em sala de aula");
        ro.setRelato(relato.trim());
        ro.setComportamentosObservados(comportamentosObservados != null ? comportamentosObservados.trim() : "");
        ro.setObservacoesAdicionais("Registrado via Portal Docente.");
        RelatorioObservacao salvo = relatorioObservacaoRepository.save(ro);

        notificacaoService.registrar("OBSERVACAO_DOCENTE", "Observação pedagógica registrada",
            "Prof. " + doc.getNome() + " registrou observação em sala sobre " + aluno.getNome() + " (" + ro.getContexto() + ").",
            doc.getNome(), "Docente", aluno.getId(), aluno.getNome(), "/relatorios-observacao/" + salvo.getId());

        ra.addFlashAttribute("mensagemSucesso", "Observação pedagógica enviada à equipe CLAI!");
        return "redirect:/inicio-docente";
    }

    @PostMapping("/docente/sinalizar")
    public String sinalizarEstudanteClai(
            @RequestParam(defaultValue = "ACOLHIMENTO_ESTUDANTE") String tipoSolicitacao,
            @RequestParam String nomeEstudante,
            @RequestParam String cursoSelecionado,
            @RequestParam(required = false) String periodoTurma,
            @RequestParam String disciplinaContexto,
            @RequestParam String descricaoDemanda,
            RedirectAttributes ra) {

        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";

        String papel = "COORDENADOR_CURSO".equalsIgnoreCase(doc.getTipoVinculo()) ? "Coordenador(a) de Curso" : "Docente";
        String rotuloTipo = switch (tipoSolicitacao) {
            case "APOIO_ACESSIBILIDADE" -> "Solicitação de Apoio/Acessibilidade";
            case "OCORRENCIA_SALA" -> "Relato Pedagógico em Sala";
            case "REUNIAO_CLAI" -> "Solicitação de Reunião/Orientação";
            default -> "Sinalização para Acolhimento";
        };

        String turmaInfo = (periodoTurma != null && !periodoTurma.isBlank()) ? " · " + periodoTurma.trim() : "";
        String obsPreenchida = "[" + rotuloTipo + " — Prof. " + doc.getNome() + " (" + disciplinaContexto.trim() + ")] " + descricaoDemanda.trim();

        String linkDestino = "/alunos/novo?nome=" + java.net.URLEncoder.encode(nomeEstudante.trim(), java.nio.charset.StandardCharsets.UTF_8)
            + "&curso=" + java.net.URLEncoder.encode(cursoSelecionado.trim(), java.nio.charset.StandardCharsets.UTF_8)
            + "&observacao=" + java.net.URLEncoder.encode(obsPreenchida, java.nio.charset.StandardCharsets.UTF_8);

        notificacaoService.registrar(tipoSolicitacao,
            rotuloTipo + ": " + nomeEstudante.trim(),
            papel + " " + doc.getNome() + " (" + cursoSelecionado.trim() + turmaInfo + " · " + disciplinaContexto.trim() + "): " + descricaoDemanda.trim(),
            doc.getNome(), papel, null, nomeEstudante.trim(), linkDestino);

        ra.addFlashAttribute("mensagemSucesso", rotuloTipo + " enviada com sucesso! A equipe da CLAI foi notificada.");
        return "redirect:/inicio-docente";
    }

    @PostMapping("/docente/coordenacao/parecer")
    public String registrarParecerCoordenacao(
            @RequestParam String alunoId, @RequestParam String tituloAcao,
            @RequestParam String descricaoParecer, RedirectAttributes ra) {

        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null || !"COORDENADOR_CURSO".equalsIgnoreCase(doc.getTipoVinculo())) {
            ra.addFlashAttribute("mensagemErro", "Acesso restrito ao Coordenador de Curso ativo.");
            return "redirect:/inicio-docente";
        }
        Aluno aluno = alunoRepository.findById(alunoId).orElse(null);
        if (aluno == null) return "redirect:/inicio-docente";

        PlanoAcao pa = new PlanoAcao();
        pa.setAlunoId(aluno.getId());
        pa.setProfissionalResponsavel("Coord. " + doc.getNome() + " (" + (doc.getCursoCoordenado() != null ? doc.getCursoCoordenado() : "Curso") + ")");
        pa.setDataElaboracao(LocalDate.now(ZONA));
        pa.setDemandasDoCaso(tituloAcao.trim());
        pa.setPropostasIntervencao(descricaoParecer.trim());
        pa.setNecessidadesEspecificas("Articulação pedagógica da Coordenação de Curso com o colegiado docente e equipe CLAI.");
        PlanoAcao salvo = planoAcaoRepository.save(pa);

        notificacaoService.registrar("PARECER_COORDENACAO", "Parecer da Coordenação de Curso",
            "Coord. " + doc.getNome() + " registrou encaminhamento institucional para " + aluno.getNome() + ": " + tituloAcao.trim(),
            doc.getNome(), "Coordenador(a) de Curso", aluno.getId(), aluno.getNome(), "/planos-acao/" + salvo.getId());

        ra.addFlashAttribute("mensagemSucesso", "Parecer da Coordenação registrado e notificado à CLAI!");
        return "redirect:/inicio-docente";
    }

    
    private boolean mesmoCurso(String a, String b) {
        if (a == null || b == null) return false;
        String na = normalizar(a);
        String nb = normalizar(b);
        if (na.isBlank() || nb.isBlank()) return false;
        if (na.equals(nb) || na.contains(nb) || nb.contains(na)) return true;
        if ((na.contains("ads") || na.contains("analise e desenvolvimento")) && (nb.contains("ads") || nb.contains("analise e desenvolvimento"))) return true;
        if (na.contains("controle e automacao") && nb.contains("controle e automacao")) return true;
        if (na.contains("engenharia civil") && nb.contains("engenharia civil")) return true;
        if (na.contains("matematica") && nb.contains("matematica")) return true;
        if (na.contains("edificacoes") && nb.contains("edificacoes")) return true;
        if (na.contains("eletromecanica") && nb.contains("eletromecanica")) return true;
        if (na.contains("informatica") && nb.contains("informatica")) return true;
        if (na.contains("meio ambiente") && nb.contains("meio ambiente")) return true;
        return false;
    }

    private String normalizar(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
            .toLowerCase().trim();
    }

    private String gerarIniciais(String nome) {
        if (nome == null || nome.isBlank()) return "IF";
        String[] p = nome.trim().split("\\s+");
        return p.length == 1
            ? p[0].substring(0, Math.min(2, p[0].length())).toUpperCase()
            : (p[0].substring(0, 1) + p[p.length - 1].substring(0, 1)).toUpperCase();
    }

    public record EstudanteDocenteCard(
        String id, String nome, String iniciais, String matricula, String curso,
        String profissionalReferencia, String peiId, boolean possuiPei, boolean possuiMeuPea,
        String meuPeaId, String meuPeaDisciplina, String meuPeaSemestre,
        String meuPeaObjGeral, String meuPeaObjEsp, String meuPeaConteudos,
        String meuPeaMetodologia, String meuPeaAvaliacao,
        String meuRaiId, String meuRaiAvancos, String meuRaiDificuldades, String meuRaiParecer,
        String orientacoesPedagogicas, String avaliacaoAdaptada,
        boolean doCursoLecionado, boolean doCursoCoordenado, int totalPeasAluno
    ) {}

    public record HistoricoDocenteItem(String titulo, String subtitulo, String data, String papelNaEpoca, String linkDocumento) {}


    private boolean pertenceAoDocente(String nomeCampo, String nomeDocente) {
        if (nomeCampo == null || nomeDocente == null) return false;
        return nomeCampo.trim().equalsIgnoreCase(nomeDocente.trim())
            || nomeCampo.toLowerCase().contains(nomeDocente.trim().toLowerCase());
    }

    @GetMapping("/docente/peas/{id}/editar")
    public String editarPeaDocente(@PathVariable String id, Model model, RedirectAttributes ra) {
        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Pea pea = peaRepository.findById(id).orElse(null);
        if (pea == null || !pertenceAoDocente(pea.getDocente(), doc.getNome())) {
            ra.addFlashAttribute("mensagemErro", "PEA não encontrado ou não vinculado ao seu perfil docente.");
            return "redirect:/inicio-docente";
        }
        Pei pei = peiRepository.findById(pea.getPeiId()).orElse(null);
        Aluno aluno = (pei != null) ? alunoRepository.findById(pei.getAlunoId()).orElse(null) : null;

        model.addAttribute("pea", pea);
        model.addAttribute("pei", pei);
        model.addAttribute("aluno", aluno);
        model.addAttribute("ehDocente", true);
        model.addAttribute("formActionDocente", "/docente/peas/" + id + "/editar");
        return "peas/formulario-pea";
    }

    @PostMapping("/docente/peas/{id}/editar")
    public String salvarPeaDocente(@PathVariable String id, @ModelAttribute("pea") Pea dados, RedirectAttributes ra) {
        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Pea existente = peaRepository.findById(id).orElse(null);
        if (existente == null || !pertenceAoDocente(existente.getDocente(), doc.getNome())) return "redirect:/inicio-docente";

        existente.setObjetivoGeral(dados.getObjetivoGeral());
        existente.setObjetivosEspecificos(dados.getObjetivosEspecificos());
        existente.setConteudosProgramaticos(dados.getConteudosProgramaticos());
        existente.setMetodologia(dados.getMetodologia());
        existente.setAvaliacao(dados.getAvaliacao());
        existente.setBibliografiaBasica(dados.getBibliografiaBasica());
        existente.setBibliografiaComplementar(dados.getBibliografiaComplementar());
        existente.setDataElaboracao(dados.getDataElaboracao() != null ? dados.getDataElaboracao() : LocalDate.now(ZONA));
        existente.setAssinaturaDocente((dados.getAssinaturaDocente() != null && !dados.getAssinaturaDocente().isBlank()) ? dados.getAssinaturaDocente() : doc.getNome());
        peaRepository.save(existente);

        Pei pei = peiRepository.findById(existente.getPeiId()).orElse(null);
        Aluno aluno = (pei != null) ? alunoRepository.findById(pei.getAlunoId()).orElse(null) : null;
        notificacaoService.registrar("PEA_ENVIADO", "PEA preenchido pelo Docente",
            "Prof. " + doc.getNome() + " preencheu o PEA de " + existente.getComponenteCurricular() + " para " + (aluno != null ? aluno.getNome() : "Estudante") + ".",
            doc.getNome(), "Docente", aluno != null ? aluno.getId() : null, aluno != null ? aluno.getNome() : "Estudante", "/peas/" + id);
        ra.addFlashAttribute("mensagemSucesso", "PEA salvo e enviado para a equipe CLAI!");
        return "redirect:/inicio-docente";
    }

    @GetMapping("/docente/rais/{id}/editar")
    public String editarRaiDocente(@PathVariable String id, Model model, RedirectAttributes ra) {
        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Rai rai = raiRepository.findById(id).orElse(null);
        if (rai == null) return "redirect:/inicio-docente";
        Pea pea = peaRepository.findById(rai.getPeaId()).orElse(null);
        if (pea == null || (!pertenceAoDocente(pea.getDocente(), doc.getNome()) && !pertenceAoDocente(rai.getAssinaturaDocente(), doc.getNome()))) {
            ra.addFlashAttribute("mensagemErro", "RAI não vinculado ao seu perfil.");
            return "redirect:/inicio-docente";
        }
        Pei pei = peiRepository.findById(pea.getPeiId()).orElse(null);
        Aluno aluno = (pei != null) ? alunoRepository.findById(pei.getAlunoId()).orElse(null) : null;

        model.addAttribute("rai", rai);
        model.addAttribute("pea", pea);
        model.addAttribute("pei", pei);
        model.addAttribute("aluno", aluno);
        model.addAttribute("ehDocente", true);
        model.addAttribute("formActionDocente", "/docente/rais/" + id + "/editar");
        return "rais/formulario-rai";
    }

    @PostMapping("/docente/rais/{id}/editar")
    public String salvarRaiDocente(@PathVariable String id, @ModelAttribute("rai") Rai dados,
                                   @RequestParam(defaultValue = "enviar_clai") String acaoFluxo, RedirectAttributes ra) {
        Usuario doc = vinculoService.obterUsuarioLogado().orElse(null);
        if (doc == null) return "redirect:/login";
        Rai existente = raiRepository.findById(id).orElse(null);
        if (existente == null) return "redirect:/inicio-docente";
        Pea pea = peaRepository.findById(existente.getPeaId()).orElse(null);
        if (pea == null || (!pertenceAoDocente(pea.getDocente(), doc.getNome()) && !pertenceAoDocente(existente.getAssinaturaDocente(), doc.getNome()))) return "redirect:/inicio-docente";

        existente.setRelacionamento(dados.getRelacionamento());
        existente.setOutrosRelacionamento(dados.getOutrosRelacionamento());
        existente.setComentarioRelacionamento(dados.getComentarioRelacionamento());
        existente.setHabilidadesCognitivas(dados.getHabilidadesCognitivas());
        existente.setOutrasHabilidadesCognitivas(dados.getOutrasHabilidadesCognitivas());
        existente.setComentarioHabilidadesCognitivas(dados.getComentarioHabilidadesCognitivas());
        existente.setHabilidadesSocioemocionais(dados.getHabilidadesSocioemocionais());
        existente.setOutrasHabilidadesSocioemocionais(dados.getOutrasHabilidadesSocioemocionais());
        existente.setComentarioHabilidadesSocioemocionais(dados.getComentarioHabilidadesSocioemocionais());
        existente.setAvancosGerais(dados.getAvancosGerais());
        existente.setDificuldadesAprendizagem(dados.getDificuldadesAprendizagem());
        existente.setHabilidadesDesenvolvidas(dados.getHabilidadesDesenvolvidas());
        existente.setParecer(dados.getParecer());

        Pei pei = peiRepository.findById(pea.getPeiId()).orElse(null);
        Aluno aluno = (pei != null) ? alunoRepository.findById(pei.getAlunoId()).orElse(null) : null;
        String nomeAl = aluno != null ? aluno.getNome() : "Estudante";
        String alId = aluno != null ? aluno.getId() : null;

        if ("rascunho".equalsIgnoreCase(acaoFluxo)) {
            existente.registrarAuditoria(doc.getNome(), "Salvou rascunho da avaliação pedagógica");
            raiRepository.save(existente);
            ra.addFlashAttribute("mensagemSucesso", "Rascunho do RAI salvo!");
            return "redirect:/docente/rais/" + id + "/editar";
        }
        if ("concluir_assinatura".equalsIgnoreCase(acaoFluxo) || "AGUARDANDO_REVISAO_DOCENTE".equalsIgnoreCase(existente.getEstadoColaboracao())) {
            existente.setDataElaboracao(dados.getDataElaboracao() != null ? dados.getDataElaboracao() : LocalDate.now(ZONA));
            existente.setAssinaturaDocente((dados.getAssinaturaDocente() != null && !dados.getAssinaturaDocente().isBlank()) ? dados.getAssinaturaDocente() : doc.getNome());
            existente.setEstadoColaboracao("CONCLUIDO");
            existente.registrarAuditoria(doc.getNome(), "Confirmou parecer e assinou o RAI");
            raiRepository.save(existente);
            notificacaoService.registrar("RAI_ENVIADO", "RAI revisado e assinado pelo Docente",
                "Prof. " + doc.getNome() + " concluiu e assinou o RAI de " + nomeAl + " (" + pea.getComponenteCurricular() + ").",
                doc.getNome(), "Docente", alId, nomeAl, "/rais/" + id);
            ra.addFlashAttribute("mensagemSucesso", "RAI assinado e concluído!");
            return "redirect:/inicio-docente";
        }
        existente.setEstadoColaboracao("AGUARDANDO_CLAI");
        existente.registrarAuditoria(doc.getNome(), "Enviou avaliação pedagógica para complementação institucional da CLAI");
        raiRepository.save(existente);
        notificacaoService.registrar("RAI_ENVIADO", "RAI enviado pelo Docente para complementação CLAI",
            "Prof. " + doc.getNome() + " preencheu a avaliação pedagógica no RAI de " + nomeAl + " (" + pea.getComponenteCurricular() + ").",
            doc.getNome(), "Docente", alId, nomeAl, "/rais/" + id + "/editar");
        ra.addFlashAttribute("mensagemSucesso", "Avaliação pedagógica enviada para a equipe CLAI!");
        return "redirect:/inicio-docente";
    }
}
