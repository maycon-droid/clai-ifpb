package br.ifpb.edu.clai.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.ifpb.edu.clai.exception.*;
import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;
import br.ifpb.edu.clai.service.*;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/alunos")
public class AlunoController {

    private final AlunoService alunoService;
    private final VinculoAcompanhamentoService vinculoService;
    private final UsuarioRepository usuarioRepository;

    @Autowired private AgendamentoRepository agendamentoRepository;
    @Autowired private EstudoDeCasoRepository estudoDeCasoRepository;
    @Autowired private PeiRepository peiRepository;
    @Autowired private PeaRepository peaRepository;
    @Autowired private RaiRepository raiRepository;
    @Autowired private PlanoAcaoRepository planoAcaoRepository;
    @Autowired private RelatorioAtendimentoRepository relatorioAtendimentoRepository;
    @Autowired private RelatorioObservacaoRepository relatorioObservacaoRepository;
    @Autowired private RelatorioEncerramentoService relatorioEncerramentoService;

    public AlunoController(AlunoService alunoService, VinculoAcompanhamentoService vinculoService, UsuarioRepository usuarioRepository) {
        this.alunoService = alunoService;
        this.vinculoService = vinculoService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String listarAlunos(Model model) {
        var alunos = alunoService.listarTodos();
        Usuario atual = vinculoService.obterUsuarioLogado().orElse(null);

        var ecMap = estudoDeCasoRepository.findAll().stream()
                .filter(e -> e.getAlunoId() != null)
                .collect(Collectors.groupingBy(EstudoDeCaso::getAlunoId));
        var peiMap = peiRepository.findAll().stream()
                .filter(p -> p.getAlunoId() != null)
                .collect(Collectors.groupingBy(Pei::getAlunoId));
        var peiToAluno = peiRepository.findAll().stream()
                .filter(p -> p.getId() != null && p.getAlunoId() != null)
                .collect(Collectors.toMap(Pei::getId, Pei::getAlunoId, (a, b) -> a));
        var peaMap = peaRepository.findAll().stream()
                .filter(p -> p.getPeiId() != null && peiToAluno.containsKey(p.getPeiId()))
                .collect(Collectors.groupingBy(p -> peiToAluno.get(p.getPeiId())));

        var peaToAluno = new HashMap<String, String>();
        peaRepository.findAll().forEach(p -> {
            if (p.getId() != null && p.getPeiId() != null && peiToAluno.containsKey(p.getPeiId())) {
                peaToAluno.put(p.getId(), peiToAluno.get(p.getPeiId()));
            }
        });
        var raiMap = raiRepository.findAll().stream()
                .filter(r -> r.getPeaId() != null && peaToAluno.containsKey(r.getPeaId()))
                .collect(Collectors.groupingBy(r -> peaToAluno.get(r.getPeaId())));
        var paMap = planoAcaoRepository.findAll().stream()
                .filter(p -> p.getAlunoId() != null)
                .collect(Collectors.groupingBy(PlanoAcao::getAlunoId));
        var raMap = relatorioAtendimentoRepository.findAll().stream()
                .filter(r -> r.getAlunoId() != null)
                .collect(Collectors.groupingBy(RelatorioAtendimento::getAlunoId));
        var roMap = relatorioObservacaoRepository.findAll().stream()
                .filter(r -> r.getAlunoId() != null)
                .collect(Collectors.groupingBy(RelatorioObservacao::getAlunoId));

        var cardsAlunos = new ArrayList();
        long qtdMinhaCarteira = 0;
        long qtdAtivos = 0;
        long qtdEncerrados = 0;

        for (Aluno a : alunos) {
            String aid = a.getId();
            boolean vinculado = vinculoService.usuarioTemVinculoComAluno(atual, a);
            boolean encerrado = a.isEncerrado();
            if (vinculado) qtdMinhaCarteira++;
            if (encerrado) qtdEncerrados++; else qtdAtivos++;

            int nEc = ecMap.getOrDefault(aid, List.of()).size();
            int nPei = peiMap.getOrDefault(aid, List.of()).size();
            int nPea = peaMap.getOrDefault(aid, List.of()).size();
            int nPa = paMap.getOrDefault(aid, List.of()).size();
            int nRai = raiMap.getOrDefault(aid, List.of()).size();
            int nRa = raMap.getOrDefault(aid, List.of()).size();
            int nRo = roMap.getOrDefault(aid, List.of()).size();

            String etapaLabel;
            String etapaCorBg;
            String etapaCorTexto;
            if (encerrado) {
                etapaLabel = "Encerrado";
                etapaCorBg = "#f1f5f9";
                etapaCorTexto = "#475569";
            } else if (nRai > 0 || nRa > 0 || nRo > 0) {
                etapaLabel = "4 · Em Acompanhamento";
                etapaCorBg = "#e0e7ff";
                etapaCorTexto = "#3730a3";
            } else if (nPei > 0 || nPea > 0 || nPa > 0) {
                etapaLabel = "3 · Planejamento Ativo";
                etapaCorBg = "#dbeafe";
                etapaCorTexto = "#1d4ed8";
            } else if (nEc > 0) {
                etapaLabel = "2 · Estudo de Caso";
                etapaCorBg = "#e0f2fe";
                etapaCorTexto = "#0369a1";
            } else {
                etapaLabel = "1 · Acolhimento";
                etapaCorBg = "#fef3c7";
                etapaCorTexto = "#92400e";
            }

            var chipsDocs = new ArrayList<String>();
            if (nEc > 0) chipsDocs.add("Estudo de Caso");
            if (nPei > 0) chipsDocs.add(nPei + " PEI");
            if (nPea > 0) chipsDocs.add(nPea + " PEA");
            if (nPa > 0) chipsDocs.add(nPa + " Plano de Ação");
            if (nRai > 0) chipsDocs.add(nRai + " RAI");
            if (nRa > 0) chipsDocs.add(nRa + " Atend.");
            if (nRo > 0) chipsDocs.add(nRo + " Obs.");

            String nome = a.getNome() != null ? a.getNome().trim() : "Estudante";
            String[] partes = nome.split("\s+");
            String iniciais = partes.length > 1
                    ? (partes[0].substring(0, 1) + partes[partes.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT)
                    : nome.substring(0, Math.min(2, nome.length())).toUpperCase(Locale.ROOT);

            var card = new LinkedHashMap<String, Object>();
            card.put("aluno", a);
            card.put("iniciais", iniciais);
            card.put("vinculado", vinculado);
            card.put("encerrado", encerrado);
            card.put("etapaLabel", etapaLabel);
            card.put("etapaCorBg", etapaCorBg);
            card.put("etapaCorTexto", etapaCorTexto);
            card.put("chipsDocs", chipsDocs);
            card.put("qtdCoAcompanhantes", Math.max(0, a.getProfissionaisVinculadosIds().size() - 1));
            cardsAlunos.add(card);
        }

        model.addAttribute("alunos", alunos);
        model.addAttribute("cardsAlunos", cardsAlunos);
        model.addAttribute("qtdMinhaCarteira", qtdMinhaCarteira);
        model.addAttribute("qtdAtivos", qtdAtivos);
        model.addAttribute("qtdEncerrados", qtdEncerrados);
        model.addAttribute("aluno", new Aluno());
        return "alunos/alunos";
    }

    @GetMapping("/novo")
    public String exibirFormularioNovoAluno(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String curso,
            @RequestParam(required = false) String observacao,
            Model model) {
        Aluno aluno = new Aluno();
        if (nome != null && !nome.isBlank()) aluno.setNome(nome.trim());
        if (curso != null && !curso.isBlank()) {
            Aluno.DadosMatricula dm = new Aluno.DadosMatricula();
            dm.setCurso(curso.trim());
            aluno.setMatricula(dm);
        }
        if (observacao != null && !observacao.isBlank()) {
            aluno.setMotivoBuscaClai(observacao.trim());
        }
        model.addAttribute("aluno", aluno);
        return "alunos/form";
    }

    @GetMapping("/{id}/editar")
    public String exibirFormularioEdicao(@PathVariable String id, Model model) {
        Aluno aluno = alunoService.buscarPorId(id).orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado: " + id));
        

        model.addAttribute("aluno", aluno);
        return "alunos/form";
    }

    @PostMapping("/cadastro-integrado")
    @ResponseBody
    public ResponseEntity<?> cadastrarAlunoIntegrado(@Valid @ModelAttribute("aluno") Aluno aluno, BindingResult resultado) {
        if (resultado.hasErrors()) {
            var erros = resultado.getFieldErrors().stream()
                    .map(e -> Map.of("campo", e.getField(), "mensagem", e.getDefaultMessage() != null ? e.getDefaultMessage() : "Valor inválido."))
                    .collect(Collectors.toList());
            return ResponseEntity.badRequest().body(Map.of("mensagem", "Verifique os campos informados.", "erros", erros));
        }
        try {
            vinculoService.vincularUsuarioLogadoComoReferencia(aluno);
            Aluno salvo = alunoService.salvar(aluno);
            var dados = new LinkedHashMap<String, Object>();
            dados.put("id", salvo.getId());
            dados.put("nome", salvo.getNome());
            dados.put("cpf", salvo.getCpf());
            dados.put("matricula", salvo.getMatricula().getNumeroMatricula());
            dados.put("curso", salvo.getMatricula().getCurso());
            dados.put("periodoIngresso", salvo.getMatricula().getPeriodoIngresso());
            dados.put("periodoLetivo", salvo.getMatricula().getPeriodoLetivo());
            return ResponseEntity.status(HttpStatus.CREATED).body(dados);
        } catch (MatriculaDuplicadaException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("mensagem", e.getMessage()));
        }
    }

    @PostMapping("/salvar")
    public String salvarAluno(@Valid @ModelAttribute("aluno") Aluno aluno, BindingResult resultado) {
        aluno.setId(null);
        if (resultado.hasErrors()) return "alunos/form";
        vinculoService.vincularUsuarioLogadoComoReferencia(aluno);
        alunoService.salvar(aluno);
        return "redirect:/alunos";
    }

    @PostMapping("/{id}/editar")
    public String atualizarAluno(@PathVariable String id, @Valid @ModelAttribute("aluno") Aluno aluno, BindingResult resultado) {
        Aluno existente = alunoService.buscarPorId(id).orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado: " + id));
        aluno.setId(id);
        aluno.setProfissionalReferencia(existente.getProfissionalReferencia());
        aluno.setProfissionalReferenciaId(existente.getProfissionalReferenciaId());
        aluno.setProfissionaisVinculadosIds(existente.getProfissionaisVinculadosIds());
        aluno.setStatusAcompanhamento(existente.getStatusAcompanhamento());
        aluno.setMotivoEncerramento(existente.getMotivoEncerramento());
        aluno.setParecerEncerramento(existente.getParecerEncerramento());
        aluno.setDataEncerramento(existente.getDataEncerramento());
        aluno.setResponsavelEncerramento(existente.getResponsavelEncerramento());
        if (resultado.hasErrors()) return "alunos/form";
        alunoService.atualizar(id, aluno);
        return "redirect:/alunos/" + id;
    }

    @PostMapping("/{id}/excluir")
    public String excluirAluno(@PathVariable String id) {
        alunoService.remover(id);
        return "redirect:/alunos";
    }

    @PostMapping("/{id}/encerrar")
    public String encerrarAcompanhamento(
            @PathVariable String id,
            @RequestParam String motivoEncerramento,
            @RequestParam String parecerEncerramento,
            RedirectAttributes ra) {
        Aluno aluno = alunoService.buscarPorId(id).orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado: " + id));
        Usuario atual = vinculoService.obterUsuarioLogado().orElse(null);
        if (!vinculoService.usuarioTemVinculoComAluno(atual, aluno)) {
            ra.addFlashAttribute("mensagemErro", "Apenas profissionais vinculados podem encerrar o acompanhamento.");
            return "redirect:/alunos/" + id;
        }
        aluno.setStatusAcompanhamento("ENCERRADO");
        aluno.setMotivoEncerramento(motivoEncerramento != null ? motivoEncerramento.trim() : "Conclusão do acompanhamento");
        aluno.setParecerEncerramento(parecerEncerramento != null ? parecerEncerramento.trim() : "");
        aluno.setDataEncerramento(LocalDate.now(ZoneId.of("America/Sao_Paulo")));
        aluno.setResponsavelEncerramento(atual != null ? atual.getNome() : "Equipe CLAI");
        alunoService.atualizar(id, aluno);
        ra.addFlashAttribute("mensagemSucesso", "Acompanhamento encerrado com sucesso. O dossiê permanece disponível para consulta.");
        return "redirect:/alunos/" + id;
    }

    
    @GetMapping("/{id}/relatorio-encerramento/pdf")
    public ResponseEntity<byte[]> baixarRelatorioEncerramento(@PathVariable String id) {
        byte[] pdf = relatorioEncerramentoService.gerarPdfEncerramento(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"relatorio-encerramento-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{id}/reabrir")
    public String reabrirAcompanhamento(@PathVariable String id, RedirectAttributes ra) {
        Aluno aluno = alunoService.buscarPorId(id).orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado: " + id));
        Usuario atual = vinculoService.obterUsuarioLogado().orElse(null);
        if (!vinculoService.usuarioTemVinculoComAluno(atual, aluno)) {
            ra.addFlashAttribute("mensagemErro", "Apenas profissionais vinculados podem reabrir o acompanhamento.");
            return "redirect:/alunos/" + id;
        }
        aluno.setStatusAcompanhamento("EM_ACOMPANHAMENTO");
        alunoService.atualizar(id, aluno);
        ra.addFlashAttribute("mensagemSucesso", "Acompanhamento reaberto! Novos registros já podem ser adicionados.");
        return "redirect:/alunos/" + id;
    }

    @PostMapping("/{id}/compartilhar")
    public String compartilharAluno(@PathVariable String id, @RequestParam String destinatarioUsuarioId, RedirectAttributes ra) {
        try {
            vinculoService.compartilharAlunoComProfissional(id, destinatarioUsuarioId);
            ra.addFlashAttribute("mensagemSucesso", "Acompanhamento compartilhado com sucesso!");
        } catch (Exception e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/alunos/" + id;
    }

    @PostMapping("/{id}/remover-vinculo")
    public String removerVinculoAluno(@PathVariable String id, @RequestParam String profissionalId, RedirectAttributes ra) {
        try {
            vinculoService.removerCompartilhamento(id, profissionalId);
            ra.addFlashAttribute("mensagemSucesso", "Vínculo atualizado com sucesso.");
        } catch (Exception e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/alunos/" + id;
    }

    @GetMapping("/{id}")
    public String exibirDetalhesAluno(@PathVariable String id, @RequestParam(required = false) String erroVinculo, Model model) {
        Aluno aluno = alunoService.buscarPorId(id).orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado: " + id));
        Usuario atual = vinculoService.obterUsuarioLogado().orElse(null);
        boolean temVinculo = vinculoService.usuarioTemVinculoComAluno(atual, aluno);
        boolean podeAlterar = temVinculo && !aluno.isEncerrado();

        var vinculados = aluno.getProfissionaisVinculadosIds().stream()
                .map(uid -> usuarioRepository.findById(uid).orElse(null)).filter(Objects::nonNull).toList();
        var disponiveis = usuarioRepository.findAll().stream()
                .filter(u -> u.isAtivo() && (u.getTipoVinculo() == null || "SERVIDOR_CLAI".equalsIgnoreCase(u.getTipoVinculo())))
                .filter(u -> u.getId() != null && !aluno.getProfissionaisVinculadosIds().contains(u.getId())).toList();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        // Atendimentos (agenda e presenças do estudante — resumo objetivo sem repetir relatórios)
        var atendimentosAluno = agendamentoRepository.findAll().stream()
                .filter(ag -> id.equals(ag.getAlunoId()) || (ag.getAlunosIdsGrupo() != null && ag.getAlunosIdsGrupo().contains(id)))
                .sorted(Comparator.comparing(Agendamento::getData, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(ag -> {
                    var m = new LinkedHashMap<String, String>();
                    m.put("id", ag.getId());
                    m.put("data", ag.getData() != null ? ag.getData().format(fmt) : "-");
                    m.put("horario", (ag.getHoraInicio() != null ? ag.getHoraInicio().toString() : "")
                            + (ag.getHoraFim() != null ? " às " + ag.getHoraFim().toString() : ""));
                    m.put("modalidade", ag.getModalidade() != null && !ag.getModalidade().isBlank() ? ag.getModalidade() : "Não informada");
                    m.put("profissional", ag.getProfissionalResponsavel() != null ? ag.getProfissionalResponsavel() : "Equipe CLAI");
                    String st = ag.getStatus() != null ? ag.getStatus().name() : "AGENDADO";
                    m.put("status", st);
                    m.put("statusLabel", switch (st) {
                        case "REALIZADO" -> "Realizado";
                        case "CANCELADO" -> "Cancelado";
                        default -> "Agendado";
                    });
                    return m;
                }).toList();
        long totalAtendimentosRealizados = atendimentosAluno.stream().filter(m -> "REALIZADO".equals(m.get("status"))).count();

        model.addAttribute("atendimentosAluno", atendimentosAluno);
        model.addAttribute("totalAtendimentosAluno", atendimentosAluno.size());
        model.addAttribute("totalAtendimentosRealizados", totalAtendimentosRealizados);
        var secoesDocumentos = new ArrayList();

        var estudos = estudoDeCasoRepository.findByAlunoId(id);
        if (!estudos.isEmpty()) {
            var itens = estudos.stream().map(e -> {
                var m = new LinkedHashMap<String, String>();
                m.put("titulo", "Estudo de Caso Psicopedagógico");
                m.put("subtitulo", e.getProfissionalResponsavel() != null && !e.getProfissionalResponsavel().isBlank()
                        ? "Responsável: " + e.getProfissionalResponsavel() : "Equipe CLAI");
                m.put("resumo", e.getEncaminhamento() != null && e.getEncaminhamento().getMotivoPrincipal() != null
                        ? e.getEncaminhamento().getMotivoPrincipal() : "Registro psicopedagógico cadastrado.");
                m.put("urlVer", "/estudos-de-caso/" + e.getId());
                m.put("urlEditar", "/estudos-de-caso/" + e.getId() + "/editar");
                return m;
            }).toList();
            secoesDocumentos.add(criarSecaoDoc("1. Estudo de Caso", "#2563eb", itens));
        }

        var peis = peiRepository.findByAlunoId(id);
        if (!peis.isEmpty()) {
            var itens = peis.stream().map(p -> {
                var m = new LinkedHashMap<String, String>();
                String per = (p.getDadosAcademicos() != null && p.getDadosAcademicos().getPeriodoLetivo() != null)
                        ? " — Período " + p.getDadosAcademicos().getPeriodoLetivo() : "";
                m.put("titulo", "Plano Educacional Individualizado (PEI)" + per);
                m.put("subtitulo", (p.getDadosAcademicos() != null && p.getDadosAcademicos().getCurso() != null)
                        ? "Curso: " + p.getDadosAcademicos().getCurso() : "Equipe CLAI");
                m.put("resumo", p.getNecessidades() != null && !p.getNecessidades().isBlank()
                        ? p.getNecessidades() : "Planejamento educacional individualizado.");
                m.put("urlVer", "/peis/" + p.getId());
                m.put("urlEditar", "/peis/" + p.getId() + "/editar");
                return m;
            }).toList();
            secoesDocumentos.add(criarSecaoDoc("2. PEI — Plano Educacional Individualizado", "#16a34a", itens));
        }

        var peiIds = peis.stream().map(Pei::getId).filter(Objects::nonNull).toList();
        var peas = peiIds.isEmpty() ? List.<Pea>of() : peaRepository.findByPeiIdIn(peiIds);
        if (!peas.isEmpty()) {
            var itens = peas.stream().map(p -> {
                var m = new LinkedHashMap<String, String>();
                String disc = p.getComponenteCurricular() != null ? p.getComponenteCurricular() : "Componente Curricular";
                m.put("titulo", "PEA — " + disc);
                m.put("subtitulo", p.getDocente() != null && !p.getDocente().isBlank()
                        ? "Docente: " + p.getDocente() + (p.getSemestreAno() != null ? " · " + p.getSemestreAno() : "")
                        : "Plano de Ensino Adaptado");
                m.put("resumo", p.getObjetivoGeral() != null ? p.getObjetivoGeral() : "Adaptação curricular e metodológica.");
                m.put("urlVer", "/peas/" + p.getId());
                m.put("urlEditar", "/peas/" + p.getId() + "/editar");
                return m;
            }).toList();
            secoesDocumentos.add(criarSecaoDoc("3. PEA — Plano de Ensino Adaptado", "#0d9488", itens));
        }

        var planos = planoAcaoRepository.findByAlunoId(id);
        if (!planos.isEmpty()) {
            var itens = planos.stream().map(pa -> {
                var m = new LinkedHashMap<String, String>();
                m.put("titulo", "Plano de Ação Institucional");
                m.put("subtitulo", pa.getProfissionalResponsavel() != null && !pa.getProfissionalResponsavel().isBlank()
                        ? "Responsável: " + pa.getProfissionalResponsavel() : "Equipe CLAI");
                m.put("resumo", pa.getDemandasDoCaso() != null ? pa.getDemandasDoCaso() : "Ações e estratégias de intervenção pedagógica.");
                m.put("urlVer", "/planos-acao/" + pa.getId());
                m.put("urlEditar", "/planos-acao/" + pa.getId() + "/editar");
                return m;
            }).toList();
            secoesDocumentos.add(criarSecaoDoc("4. Plano de Ação", "#7c3aed", itens));
        }

        var peaIds = peas.stream().map(Pea::getId).filter(Objects::nonNull).toList();
        var rais = peaIds.isEmpty() ? List.<Rai>of() : raiRepository.findByPeaIdIn(peaIds);
        if (!rais.isEmpty()) {
            var itens = rais.stream().map(r -> {
                var m = new LinkedHashMap<String, String>();
                m.put("titulo", "Relatório de Acompanhamento Individual (RAI)");
                m.put("subtitulo", "Avaliação periódica do Plano de Ensino Adaptado");
                m.put("resumo", r.getComentarioRelacionamento() != null && !r.getComentarioRelacionamento().isBlank()
                        ? r.getComentarioRelacionamento() : "Registro de evolução e acompanhamento do estudante.");
                m.put("urlVer", "/rais/" + r.getId());
                m.put("urlEditar", "/rais/" + r.getId() + "/editar");
                return m;
            }).toList();
            secoesDocumentos.add(criarSecaoDoc("5. RAI — Relatório de Acompanhamento Individual", "#4f46e5", itens));
        }

        var relAtend = relatorioAtendimentoRepository.findByAlunoId(id);
        if (!relAtend.isEmpty()) {
            var itens = relAtend.stream()
                    .sorted(Comparator.comparing(RelatorioAtendimento::getDataAtendimento, Comparator.nullsLast(Comparator.reverseOrder())))
                    .map(r -> {
                        var m = new LinkedHashMap<String, String>();
                        String dt = r.getDataAtendimento() != null ? " (" + r.getDataAtendimento().format(fmt) + ")" : "";
                        m.put("titulo", (r.getTitulo() != null && !r.getTitulo().isBlank() ? r.getTitulo() : "Atendimento") + dt);
                        m.put("subtitulo", (r.getProfissionalResponsavel() != null ? r.getProfissionalResponsavel() : "Equipe CLAI")
                                + (r.getModalidade() != null ? " · " + r.getModalidade() : ""));
                        m.put("resumo", r.getAtividadesRealizadas() != null ? r.getAtividadesRealizadas() : "");
                        m.put("urlVer", "/relatorios-atendimento/" + r.getId());
                        m.put("urlEditar", "/relatorios-atendimento/" + r.getId() + "/editar");
                        return m;
                    }).toList();
            secoesDocumentos.add(criarSecaoDoc("6. Relatórios de Atendimento", "#0284c7", itens));
        }

        var relObs = relatorioObservacaoRepository.findByAlunoId(id);
        if (!relObs.isEmpty()) {
            var itens = relObs.stream().map(ro -> {
                var m = new LinkedHashMap<String, String>();
                String dt = ro.getDataObservacao() != null ? " (" + ro.getDataObservacao().format(fmt) + ")" : "";
                m.put("titulo", "Relatório de Observação" + dt);
                m.put("subtitulo", ro.getAssistente() != null && !ro.getAssistente().isBlank()
                        ? "Assistente: " + ro.getAssistente() : "Observação em sala / ambiente escolar");
                m.put("resumo", "Registro de observação comportamental e pedagógica.");
                m.put("urlVer", "/relatorios-observacao/" + ro.getId());
                m.put("urlEditar", "/relatorios-observacao/" + ro.getId() + "/editar");
                return m;
            }).toList();
            secoesDocumentos.add(criarSecaoDoc("7. Relatórios de Observação", "#d97706", itens));
        }

        

        model.addAttribute("aluno", aluno);
        model.addAttribute("temVinculoComAluno", temVinculo);
        model.addAttribute("podeGerenciarVinculos", temVinculo && !aluno.isEncerrado());
        model.addAttribute("podeAlterarCaso", podeAlterar);
        model.addAttribute("profissionaisVinculados", vinculados);
        model.addAttribute("servidoresParaCompartilhar", disponiveis);
        
        String etapaAtualLabel;
        String etapaAtualBg;
        String etapaAtualCor;
        if (aluno.isEncerrado()) {
            etapaAtualLabel = "Encerrado";
            etapaAtualBg = "#f1f5f9";
            etapaAtualCor = "#475569";
        } else if (!rais.isEmpty() || !relAtend.isEmpty() || !relObs.isEmpty()) {
            etapaAtualLabel = "4 · Em Acompanhamento";
            etapaAtualBg = "#e0e7ff";
            etapaAtualCor = "#3730a3";
        } else if (!peis.isEmpty() || !peas.isEmpty() || !planos.isEmpty()) {
            etapaAtualLabel = "3 · Planejamento Ativo";
            etapaAtualBg = "#dbeafe";
            etapaAtualCor = "#1d4ed8";
        } else if (!estudos.isEmpty()) {
            etapaAtualLabel = "2 · Estudo de Caso";
            etapaAtualBg = "#e0f2fe";
            etapaAtualCor = "#0369a1";
        } else {
            etapaAtualLabel = "1 · Acolhimento";
            etapaAtualBg = "#fef3c7";
            etapaAtualCor = "#92400e";
        }
        model.addAttribute("etapaAtualLabel", etapaAtualLabel);
        model.addAttribute("etapaAtualBg", etapaAtualBg);
        model.addAttribute("etapaAtualCor", etapaAtualCor);

        model.addAttribute("secoesDocumentos", secoesDocumentos);
        if (erroVinculo != null && !erroVinculo.isBlank()) model.addAttribute("mensagemErro", erroVinculo);
        return "alunos/detalhes";
    }

    private Map<String, Object> criarSecaoDoc(String titulo, String cor, java.util.List itens) {
        var secao = new LinkedHashMap<String, Object>();
        secao.put("titulo", titulo);
        secao.put("cor", cor);
        secao.put("quantidade", itens.size());
        secao.put("itens", itens);
        return secao;
    }
}
