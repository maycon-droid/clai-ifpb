package br.ifpb.edu.clai.service;

import java.awt.Color;
import java.awt.Rectangle;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

import org.apache.poi.sl.usermodel.ShapeType;
import org.apache.poi.sl.usermodel.TextParagraph.TextAlign;
import org.apache.poi.xslf.usermodel.*;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;

@Service
public class RelatorioPeriodoService {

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
    private final TemplateEngine templateEngine;

    public RelatorioPeriodoService(
            AlunoRepository alunoRepository,
            AgendamentoRepository agendamentoRepository,
            RelatorioAtendimentoRepository relatorioAtendimentoRepository,
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            RaiRepository raiRepository,
            PlanoAcaoRepository planoAcaoRepository,
            RelatorioObservacaoRepository relatorioObservacaoRepository,
            RelatorioPeriodoRepository relatorioPeriodoRepository,
            TemplateEngine templateEngine) {
        this.alunoRepository = alunoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.relatorioAtendimentoRepository = relatorioAtendimentoRepository;
        this.estudoDeCasoRepository = estudoDeCasoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.planoAcaoRepository = planoAcaoRepository;
        this.relatorioObservacaoRepository = relatorioObservacaoRepository;
        this.relatorioPeriodoRepository = relatorioPeriodoRepository;
        this.templateEngine = templateEngine;
    }

    public RelatorioPeriodo prepararRascunho(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor) {
        String p = normalizarPeriodicidade(periodicidade);
        DadosConsolidados d = consolidarDados(p, ano, mes, semestre, anonimizado, geradoPor, null);
        RelatorioPeriodo rp = new RelatorioPeriodo();
        rp.setPeriodicidade(p);
        rp.setAno(ano);
        rp.setMes(mes);
        rp.setSemestre(semestre);
        rp.setAnonimizado(anonimizado);
        rp.setGeradoPor(d.geradoPor());
        rp.setTitulo(d.tituloRelatorio());
        rp.setResumoContexto(d.resumoContextoPadrao());
        rp.setAcoesInstitucionais(d.acoesInstitucionaisPadrao());
        rp.setArticulacaoInstitucional(d.articulacaoInstitucionalPadrao());
        rp.setAvaliacaoResultados(d.avaliacaoResultadosPadrao());
        rp.setDesafiosLimitacoes(d.desafiosLimitacoesPadrao());
        rp.setPlanejamentoProximo(d.planejamentoProximoPadrao());
        rp.setConsideracoesFinais(d.consideracoesFinaisPadrao());
        return rp;
    }

    public RelatorioPeriodo registrarEmissao(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String formatoInicial, String geradoPor) {
        RelatorioPeriodo rp = prepararRascunho(periodicidade, ano, mes, semestre, anonimizado, geradoPor);
        rp.setFormatoInicial(formatoInicial);
        rp.setDataGeracao(LocalDateTime.now());
        return relatorioPeriodoRepository.save(rp);
    }

    public RelatorioPeriodo salvarEmissaoEditada(RelatorioPeriodo form, String formatoInicial, String geradoPor) {
        String p = normalizarPeriodicidade(form.getPeriodicidade());
        String resp = (geradoPor != null && !geradoPor.isBlank()) ? geradoPor : "Equipe Técnica CLAI";
        RelatorioPeriodo base = prepararRascunho(p, form.getAno(), form.getMes(), form.getSemestre(), form.isAnonimizado(), resp);
        base.setFormatoInicial(formatoInicial);
        base.setDataGeracao(LocalDateTime.now());
        if (form.getResumoContexto() != null && !form.getResumoContexto().isBlank()) base.setResumoContexto(form.getResumoContexto().trim());
        if (form.getAcoesInstitucionais() != null && !form.getAcoesInstitucionais().isBlank()) base.setAcoesInstitucionais(form.getAcoesInstitucionais().trim());
        if (form.getArticulacaoInstitucional() != null && !form.getArticulacaoInstitucional().isBlank()) base.setArticulacaoInstitucional(form.getArticulacaoInstitucional().trim());
        if (form.getAvaliacaoResultados() != null && !form.getAvaliacaoResultados().isBlank()) base.setAvaliacaoResultados(form.getAvaliacaoResultados().trim());
        if (form.getDesafiosLimitacoes() != null && !form.getDesafiosLimitacoes().isBlank()) base.setDesafiosLimitacoes(form.getDesafiosLimitacoes().trim());
        if (form.getPlanejamentoProximo() != null && !form.getPlanejamentoProximo().isBlank()) base.setPlanejamentoProximo(form.getPlanejamentoProximo().trim());
        if (form.getConsideracoesFinais() != null && !form.getConsideracoesFinais().isBlank()) base.setConsideracoesFinais(form.getConsideracoesFinais().trim());
        return relatorioPeriodoRepository.save(base);
    }

    public RelatorioPeriodo buscarPorId(String id) {
        return relatorioPeriodoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Relatório não encontrado: " + id));
    }

    public byte[] gerarPdf(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor) {
        return gerarPdf(periodicidade, ano, mes, semestre, anonimizado, geradoPor, null);
    }

    public byte[] gerarPdf(RelatorioPeriodo salvo) {
        return gerarPdf(salvo.getPeriodicidade(), salvo.getAno(), salvo.getMes(), salvo.getSemestre(), salvo.isAnonimizado(), salvo.getGeradoPor(), salvo);
    }

    private byte[] gerarPdf(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor, RelatorioPeriodo custom) {
        DadosConsolidados d = consolidarDados(periodicidade, ano, mes, semestre, anonimizado, geradoPor, custom);
        Context ctx = new Context(Locale.forLanguageTag("pt-BR"));
        ctx.setVariable("d", d);
        ctx.setVariable("tituloRelatorio", d.tituloRelatorio());
        ctx.setVariable("periodicidade", d.periodicidade());
        ctx.setVariable("rotuloPeriodo", d.rotuloPeriodo());
        ctx.setVariable("intervaloFormatado", d.intervaloFormatado());
        ctx.setVariable("dataEmissao", d.dataEmissao());
        ctx.setVariable("dataExtenso", d.dataExtenso());
        ctx.setVariable("geradoPor", d.geradoPor());
        ctx.setVariable("anonimizado", d.anonimizado());

        String html = templateEngine.process("relatorio-periodo-pdf", ctx);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar PDF técnico: " + e.getMessage(), e);
        }
    }

    public byte[] gerarSlides(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor) {
        DadosConsolidados d = consolidarDados(periodicidade, ano, mes, semestre, anonimizado, geradoPor, null);
        try (XMLSlideShow ppt = new XMLSlideShow(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ppt.setPageSize(new java.awt.Dimension(960, 540));
            Color azulEscuro = new Color(11, 27, 58);
            Color azulClai = new Color(29, 78, 216);
            Color escuro = new Color(15, 23, 42);
            Color fundo = new Color(248, 250, 252);

            XSLFSlide s1 = ppt.createSlide();
            adicionarFundo(s1, azulEscuro);
            adicionarTexto(s1, "MINISTÉRIO DA EDUCAÇÃO · IFPB CAMPUS CAJAZEIRAS · CLAI", 60, 120, 840, 28, 12, true, new Color(147, 197, 253));
            adicionarTexto(s1, d.tituloRelatorio(), 60, 160, 840, 110, 28, true, Color.WHITE);
            adicionarTexto(s1, d.subtituloFinalidade() + " · " + d.intervaloFormatado(), 60, 285, 840, 34, 15, false, new Color(219, 234, 254));
            adicionarTexto(s1, "Responsável: " + d.geradoPor() + " · Emissão: " + d.dataEmissao(), 60, 330, 840, 30, 13, false, new Color(203, 213, 225));

            XSLFSlide s2 = ppt.createSlide();
            adicionarFundo(s2, fundo);
            adicionarCabecalhoSlide(s2, "1. Indicadores Gerais e Atendimentos", d.rotuloPeriodo(), azulClai);
            adicionarTexto(s2, d.resumoContexto(), 48, 86, 864, 90, 12, false, escuro);
            adicionarCardKpi(s2, 48, 190, 276, 130, "ESTUDANTES ÚNICOS", String.valueOf(d.estudantesAtivos()), d.novosAcompanhamentos() + " novos · " + d.encerradosPeriodo() + " encerrados", azulClai);
            adicionarCardKpi(s2, 342, 190, 276, 130, "ATENDIMENTOS", String.valueOf(d.atendimentosRealizados()), d.atendimentosAgendados() + " agendados · " + d.atendimentosCancelados() + " cancelados", azulEscuro);
            adicionarCardKpi(s2, 636, 190, 276, 130, "DOCUMENTOS NO PERÍODO", String.valueOf(d.totalDocumentosPeriodo()), d.pendencias().size() + " pendência(s) mapeada(s)", azulClai);
            adicionarTexto(s2, "Planejamento / Prioridades: " + d.planejamentoProximo(), 48, 345, 864, 150, 12, false, escuro);

            ppt.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar slides: " + e.getMessage(), e);
        }
    }

    private void adicionarFundo(XSLFSlide slide, Color cor) {
        XSLFAutoShape bg = slide.createAutoShape();
        bg.setShapeType(ShapeType.RECT);
        bg.setAnchor(new Rectangle(0, 0, 960, 540));
        bg.setFillColor(cor);
    }

    private void adicionarCabecalhoSlide(XSLFSlide slide, String titulo, String subtitulo, Color corPrimaria) {
        XSLFAutoShape barra = slide.createAutoShape();
        barra.setShapeType(ShapeType.RECT);
        barra.setAnchor(new Rectangle(0, 0, 960, 68));
        barra.setFillColor(corPrimaria);
        adicionarTexto(slide, titulo, 48, 12, 620, 40, 19, true, Color.WHITE);
        adicionarTexto(slide, subtitulo, 680, 18, 232, 30, 12, false, new Color(219, 234, 254));
    }

    private void adicionarCardKpi(XSLFSlide slide, int x, int y, int w, int h, String titulo, String valor, String det, Color destaque) {
        XSLFAutoShape card = slide.createAutoShape();
        card.setShapeType(ShapeType.ROUND_RECT);
        card.setAnchor(new Rectangle(x, y, w, h));
        card.setFillColor(Color.WHITE);
        card.setLineColor(new Color(203, 213, 225));
        adicionarTexto(slide, titulo, x + 14, y + 12, w - 28, 22, 10, true, new Color(71, 85, 105));
        adicionarTexto(slide, valor, x + 14, y + 40, w - 28, 44, 28, true, destaque);
        adicionarTexto(slide, det, x + 14, y + 92, w - 28, 26, 11, false, new Color(100, 116, 139));
    }

    private void adicionarTexto(XSLFSlide slide, String texto, int x, int y, int w, int h, double fontSize, boolean bold, Color cor) {
        XSLFTextBox box = slide.createTextBox();
        box.setAnchor(new Rectangle(x, y, w, h));
        box.clearText();
        for (String linha : (texto != null ? texto : "").split("\n")) {
            XSLFTextParagraph p = box.addNewTextParagraph();
            p.setTextAlign(TextAlign.LEFT);
            XSLFTextRun r = p.addNewTextRun();
            r.setText(linha);
            r.setFontSize(fontSize);
            r.setBold(bold);
            r.setFontColor(cor);
        }
    }

    private DadosConsolidados consolidarDados(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor, RelatorioPeriodo custom) {
        String p = normalizarPeriodicidade(periodicidade);
        LocalDate[] intervalo = calcularIntervalo(p, ano, mes, semestre);
        LocalDate inicio = intervalo[0];
        LocalDate fim = intervalo[1];

        DateTimeFormatter fmtData = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fmtDataHora = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
        DateTimeFormatter fmtExtenso = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"));

        List<Aluno> todosAlunos = alunoRepository.findAll();
        Map<String, Aluno> mapaAlunos = new HashMap<>();
        Map<String, String> aliasAlunos = new HashMap<>();
        int idxAlias = 1;
        for (Aluno a : todosAlunos) {
            if (a.getId() != null) {
                mapaAlunos.put(a.getId(), a);
                aliasAlunos.put(a.getId(), String.format("Estudante #%03d", idxAlias++));
            }
        }

        List<Agendamento> todosAgs = agendamentoRepository.findAll();
        List<RelatorioAtendimento> todosRelsAtd = relatorioAtendimentoRepository.findAll();
        List<EstudoDeCaso> estudos = estudoDeCasoRepository.findAll();
        List<Pei> todosPeis = peiRepository.findAll();
        List<Pea> peas = peaRepository.findAll();
        List<Rai> rais = raiRepository.findAll();
        List<PlanoAcao> planos = planoAcaoRepository.findAll();
        List<RelatorioObservacao> observacoes = relatorioObservacaoRepository.findAll();

        List<Agendamento> agsPeriodo = todosAgs.stream()
                .filter(ag -> estaNoIntervalo(ag.getData(), inicio, fim))
                .sorted(Comparator.comparing(Agendamento::getData, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<RelatorioAtendimento> relsAtdPeriodo = todosRelsAtd.stream()
                .filter(r -> estaNoIntervalo(r.getDataAtendimento(), inicio, fim))
                .sorted(Comparator.comparing(RelatorioAtendimento::getDataAtendimento, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<EstudoDeCaso> ecPeriodo = estudos.stream()
                .filter(x -> x.getDatasAtendimentoAnamnese() != null && x.getDatasAtendimentoAnamnese().stream().anyMatch(dt -> estaNoIntervalo(dt, inicio, fim)))
                .toList();
        List<Pei> peiPeriodo = todosPeis.stream()
                .filter(x -> x.getDadosAcademicos() != null && estaNoIntervalo(x.getDadosAcademicos().getDataElaboracao(), inicio, fim))
                .toList();
        List<Pea> peaPeriodo = peas.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), inicio, fim)).toList();
        List<Rai> raiPeriodo = rais.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), inicio, fim)).toList();
        List<PlanoAcao> paPeriodo = planos.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), inicio, fim)).toList();
        List<RelatorioObservacao> roPeriodo = observacoes.stream().filter(x -> estaNoIntervalo(x.getDataObservacao(), inicio, fim)).toList();

        Set<String> idsUnicosPeriodo = new LinkedHashSet<>();
        agsPeriodo.forEach(a -> { if (a.getAlunoId() != null) idsUnicosPeriodo.add(a.getAlunoId()); });
        relsAtdPeriodo.forEach(r -> { if (r.getAlunoId() != null) idsUnicosPeriodo.add(r.getAlunoId()); });
        ecPeriodo.forEach(e -> { if (e.getAlunoId() != null) idsUnicosPeriodo.add(e.getAlunoId()); });
        peiPeriodo.forEach(x -> { if (x.getAlunoId() != null) idsUnicosPeriodo.add(x.getAlunoId()); });
        paPeriodo.forEach(x -> { if (x.getAlunoId() != null) idsUnicosPeriodo.add(x.getAlunoId()); });
        roPeriodo.forEach(x -> { if (x.getAlunoId() != null) idsUnicosPeriodo.add(x.getAlunoId()); });

        int encerradosPeriodo = (int) todosAlunos.stream()
                .filter(a -> a.isEncerrado() && estaNoIntervalo(a.getDataEncerramento(), inicio, fim))
                .count();
        int novosAcompanhamentos = ecPeriodo.size();
        int estudantesAtivos = idsUnicosPeriodo.isEmpty() ? (int) todosAlunos.stream().filter(a -> !a.isEncerrado()).count() : idsUnicosPeriodo.size();

        int realizados = 0, agendados = 0, cancelados = 0;
        Map<String, Integer> porModalidade = new LinkedHashMap<>();
        Map<String, Integer> porTipoAtd = new LinkedHashMap<>();
        List<AtendimentoLinha> listaAtendimentos = new ArrayList<>();

        for (Agendamento ag : agsPeriodo) {
            StatusAgendamento st = ag.getStatus();
            if (st == StatusAgendamento.REALIZADO) realizados++;
            else if (st == StatusAgendamento.CANCELADO) cancelados++;
            else agendados++;
            porModalidade.merge(valorOu(ag.getModalidade(), "Presencial"), 1, Integer::sum);
            listaAtendimentos.add(new AtendimentoLinha(
                    ag.getData() != null ? ag.getData().format(fmtData) : "—",
                    resolverNomeAluno(ag.getAlunoId(), mapaAlunos, aliasAlunos, anonimizado),
                    valorOu(ag.getProfissionalResponsavel(), "Equipe CLAI"),
                    valorOu(ag.getModalidade(), "Presencial"),
                    st != null ? st.name() : "AGENDADO"
            ));
        }
        for (RelatorioAtendimento r : relsAtdPeriodo) {
            porTipoAtd.merge(valorOu(r.getTipoAtendimento(), "Acompanhamento Pedagógico"), 1, Integer::sum);
            if (agsPeriodo.isEmpty()) {
                realizados++;
                porModalidade.merge(valorOu(r.getModalidade(), "Presencial"), 1, Integer::sum);
            }
        }

        int totalDocsPeriodo = ecPeriodo.size() + peiPeriodo.size() + peaPeriodo.size() + raiPeriodo.size() + paPeriodo.size() + roPeriodo.size() + relsAtdPeriodo.size();
        int totalDocsGeral = estudos.size() + todosPeis.size() + peas.size() + rais.size() + planos.size() + observacoes.size() + todosRelsAtd.size();

        List<DocumentoResumo> resumoDocs = List.of(
                criarDocResumo("Estudo de Caso (EC)", ecPeriodo.size(), estudos.size(), totalDocsPeriodo),
                criarDocResumo("Plano Educacional Individualizado (PEI)", peiPeriodo.size(), todosPeis.size(), totalDocsPeriodo),
                criarDocResumo("Plano de Ensino Adaptado (PEA)", peaPeriodo.size(), peas.size(), totalDocsPeriodo),
                criarDocResumo("Relatório de Acompanhamento Individual (RAI)", raiPeriodo.size(), rais.size(), totalDocsPeriodo),
                criarDocResumo("Plano de Ação Institucional", paPeriodo.size(), planos.size(), totalDocsPeriodo),
                criarDocResumo("Relatório de Observação em Sala", roPeriodo.size(), observacoes.size(), totalDocsPeriodo),
                criarDocResumo("Relatório de Atendimento", relsAtdPeriodo.size(), todosRelsAtd.size(), totalDocsPeriodo)
        );

        Collection<Aluno> basePerfil = idsUnicosPeriodo.isEmpty()
                ? todosAlunos
                : idsUnicosPeriodo.stream().map(mapaAlunos::get).filter(Objects::nonNull).toList();
        Set<String> alunosComPei = todosPeis.stream().map(Pei::getAlunoId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, int[]> mapaCursos = new LinkedHashMap<>();
        for (Aluno a : basePerfil) {
            String curso = a.getMatricula() != null ? valorOu(a.getMatricula().getCurso(), "Não informado") : "Não informado";
            int[] c = mapaCursos.computeIfAbsent(curso, k -> new int[]{0, 0});
            c[0]++;
            if (a.getId() != null && alunosComPei.contains(a.getId())) c[1]++;
        }
        int baseTotal = Math.max(1, basePerfil.size());
        List<CursoResumo> distCursos = mapaCursos.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue()[0], e1.getValue()[0]))
                .map(e -> new CursoResumo(e.getKey(), e.getValue()[0], (int) Math.round(e.getValue()[0] * 100.0 / baseTotal),
                        e.getValue()[1], (int) Math.round(e.getValue()[1] * 100.0 / Math.max(1, e.getValue()[0]))))
                .toList();

        List<EvolucaoLinha> evolucaoMensal = new ArrayList<>();
        LocalDate cursor = inicio.withDayOfMonth(1);
        while (!cursor.isAfter(fim)) {
            YearMonth ym = YearMonth.from(cursor);
            LocalDate mIni = ym.atDay(1), mFim = ym.atEndOfMonth();
            int qtdAtd = (int) todosAgs.stream().filter(a -> estaNoIntervalo(a.getData(), mIni, mFim)).count();
            int qtdRel = (int) todosRelsAtd.stream().filter(r -> estaNoIntervalo(r.getDataAtendimento(), mIni, mFim)).count();
            int qtdDoc = (int) todosPeis.stream().filter(x -> x.getDadosAcademicos() != null && estaNoIntervalo(x.getDadosAcademicos().getDataElaboracao(), mIni, mFim)).count()
                    + (int) peas.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), mIni, mFim)).count()
                    + (int) rais.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), mIni, mFim)).count();
            String mesNome = ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR")).toUpperCase(Locale.ROOT) + "/" + ym.getYear();
            evolucaoMensal.add(new EvolucaoLinha(mesNome, Math.max(qtdAtd, qtdRel), qtdDoc));
            cursor = cursor.plusMonths(1);
        }

        List<ComparativoSemestre> comparativoAnual = List.of();
        if ("ANUAL".equals(p)) {
            LocalDate s1Ini = LocalDate.of(ano, 1, 1), s1Fim = LocalDate.of(ano, 6, 30);
            LocalDate s2Ini = LocalDate.of(ano, 7, 1), s2Fim = LocalDate.of(ano, 12, 31);
            int s1Atd = Math.max((int) todosAgs.stream().filter(a -> estaNoIntervalo(a.getData(), s1Ini, s1Fim)).count(),
                    (int) todosRelsAtd.stream().filter(r -> estaNoIntervalo(r.getDataAtendimento(), s1Ini, s1Fim)).count());
            int s2Atd = Math.max((int) todosAgs.stream().filter(a -> estaNoIntervalo(a.getData(), s2Ini, s2Fim)).count(),
                    (int) todosRelsAtd.stream().filter(r -> estaNoIntervalo(r.getDataAtendimento(), s2Ini, s2Fim)).count());
            int s1Docs = (int) todosPeis.stream().filter(x -> x.getDadosAcademicos() != null && estaNoIntervalo(x.getDadosAcademicos().getDataElaboracao(), s1Ini, s1Fim)).count()
                    + (int) peas.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), s1Ini, s1Fim)).count()
                    + (int) rais.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), s1Ini, s1Fim)).count();
            int s2Docs = (int) todosPeis.stream().filter(x -> x.getDadosAcademicos() != null && estaNoIntervalo(x.getDadosAcademicos().getDataElaboracao(), s2Ini, s2Fim)).count()
                    + (int) peas.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), s2Ini, s2Fim)).count()
                    + (int) rais.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), s2Ini, s2Fim)).count();
            comparativoAnual = List.of(
                    new ComparativoSemestre(ano + ".1 (1º Semestre)", s1Atd, s1Docs),
                    new ComparativoSemestre(ano + ".2 (2º Semestre)", s2Atd, s2Docs)
            );
        }

        List<PendenciaItem> pendencias = new ArrayList<>();
        for (Aluno a : todosAlunos) {
            if (!a.isEncerrado() && a.getId() != null && !alunosComPei.contains(a.getId())) {
                pendencias.add(new PendenciaItem("PEI Pendente", resolverNomeAluno(a.getId(), mapaAlunos, aliasAlunos, anonimizado), "Estudante ativo aguardando formalização do PEI."));
            }
        }
        for (Rai r : rais) {
            if (!"CONCLUIDO".equalsIgnoreCase(r.getEstadoColaboracao())) {
                pendencias.add(new PendenciaItem("RAI em Fluxo", "RAI #" + (r.getId() != null ? r.getId().substring(0, Math.min(6, r.getId().length())) : ""), "Status atual: " + r.getEstadoRotulo()));
            }
        }

        String rotuloPeriodo = montarRotuloPeriodo(p, ano, mes, semestre);
        String titulo = switch (p) {
            case "SEMESTRAL" -> "Relatório Semestral de Acompanhamento Institucional — " + rotuloPeriodo;
            case "ANUAL" -> "Relatório Anual de Gestão e Acompanhamento Institucional — " + rotuloPeriodo;
            default -> "Relatório Mensal de Atividades da CLAI — " + rotuloPeriodo;
        };
        String subtitulo = switch (p) {
            case "SEMESTRAL" -> "Natureza Analítica · Avaliação de Resultados do Semestre Letivo";
            case "ANUAL" -> "Natureza Estratégica · Prestação de Contas e Balanço Anual";
            default -> "Natureza Operacional · Monitoramento das Atividades do Mês";
        };

        int totalAgendamentosCiclo = realizados + agendados + cancelados;
        int taxaEfetividade = totalAgendamentosCiclo == 0 ? 100 : (int) Math.round((realizados * 100.0) / totalAgendamentosCiclo);
        int taxaCancelamento = totalAgendamentosCiclo == 0 ? 0 : (int) Math.round((cancelados * 100.0) / totalAgendamentosCiclo);
        double mediaDocsPorEstudante = estudantesAtivos == 0 ? 0.0 : (double) totalDocsPeriodo / estudantesAtivos;
        double mediaAtdPorEstudante = estudantesAtivos == 0 ? 0.0 : (double) realizados / estudantesAtivos;
        int projecaoDemandaProximo = Math.max(estudantesAtivos, (int) Math.ceil(estudantesAtivos * 1.15));

        int totalComPei = distCursos.stream().mapToInt(CursoResumo::comPei).sum();
        int taxaCoberturaPei = estudantesAtivos == 0 ? 0 : (int) Math.round((totalComPei * 100.0) / estudantesAtivos);

        String cursoMaiorDemanda = distCursos.isEmpty() ? "não identificado no recorte"
                : distCursos.get(0).rotulo() + " (" + distCursos.get(0).quantidade() + " estudante(s), representando " + distCursos.get(0).percentual() + "% da carteira ativa)";
        String docMaiorVolume = resumoDocs.stream().max(Comparator.comparingInt(DocumentoResumo::noPeriodo))
                .filter(d -> d.noPeriodo() > 0)
                .map(d -> d.tipo() + " (" + d.noPeriodo() + " registro(s), equivalente a " + d.percentualPeriodo() + "% da produção do recorte)")
                .orElse("sem emissões formalizadas no intervalo");

        String leituraTendencia = switch (p) {
            case "ANUAL" -> String.format(
                "Sob a perspectiva longitudinal do exercício de %s, a taxa de efetivação das intervenções programadas alcançou %d%% (%d sessões concluídas frente a %d previstas; índice de cancelamento/absenteísmo de %d%%), com intensidade média de %.1f atendimento(s) e %.1f instrumento(s) técnico-pedagógico(s) formalizado(s) por estudante único acompanhado. O balanço demográfico entre %d novo(s) ingresso(s) via Estudo de Caso e %d desligamento(s) formal(is) evidencia expansão líquida da demanda especializada, projetando uma carteira estimada de %d estudante(s) sob acompanhamento sistemático no próximo exercício letivo.",
                rotuloPeriodo, taxaEfetividade, realizados, totalAgendamentosCiclo, taxaCancelamento, mediaAtdPorEstudante, mediaDocsPorEstudante, novosAcompanhamentos, encerradosPeriodo, projecaoDemandaProximo);
            case "SEMESTRAL" -> String.format(
                "Na análise consolidada do semestre letivo (%s), verifica-se aproveitamento de %d%% nas agendas técnico-pedagógicas (índice de cancelamento de %d%%), mantendo regularidade média de %.1f atendimento(s) e %.1f registro(s) documental(is) por discente atendido. O fluxo de %d novo(s) acolhimento(s) frente a %d encerramento(s) aponta tendência de crescimento contínuo da procura pelo Atendimento Educacional Especializado (AEE), projetando cerca de %d estudante(s) em carteira ativa no semestre subsequente.",
                rotuloPeriodo, taxaEfetividade, taxaCancelamento, mediaAtdPorEstudante, mediaDocsPorEstudante, novosAcompanhamentos, encerradosPeriodo, projecaoDemandaProximo);
            default -> String.format(
                "No monitoramento operacional de %s, a taxa de efetivação dos atendimentos atingiu %d%% (%d realizados, %d agendados e %d cancelados; índice de cancelamento de %d%%), com média de %.1f atendimento(s) e %.1f instrumento(s) formalizado(s) por estudante ativo. Para o mês subsequente, projeta-se a continuidade de %d discente(s) em acompanhamento focalizado, demandando monitoramento preventivo dos retornos agendados e conclusão tempestiva das etapas avaliativas em curso.",
                rotuloPeriodo, taxaEfetividade, realizados, agendados, cancelados, taxaCancelamento, mediaAtdPorEstudante, mediaDocsPorEstudante, projecaoDemandaProximo);
        };

        String resumoPadrao = String.format(
            "Leitura Executiva e Escopo Institucional: No período compreendido entre %s e %s (%s), a Coordenação Local de Acessibilidade e Inclusão (CLAI) do Instituto Federal da Paraíba (IFPB) — Campus Cajazeiras conduziu o acompanhamento multiprofissional de %d estudante(s) único(s) público-alvo da educação inclusiva e com necessidades educacionais específicas, registrando %d novo(s) ingresso(s) mediante Estudo de Caso e %d encerramento(s) formal(is). Em conformidade com a Lei Brasileira de Inclusão (Lei nº 13.146/2015) e com as diretrizes institucionais de permanência e êxito, foram efetivados %d atendimento(s) técnico(s), mantidos %d agendamento(s) prospectivo(s) e contabilizados %d cancelamento(s), respaldados pela produção de %d instrumento(s) técnico-pedagógico(s). %s",
            inicio.format(fmtData), fim.format(fmtData), rotuloPeriodo, estudantesAtivos, novosAcompanhamentos, encerradosPeriodo, realizados, agendados, cancelados, totalDocsPeriodo, leituraTendencia);

        String acoesPadrao = String.format(
            "Diagnóstico Técnico dos Indicadores de Atendimento e Modalidades: A taxa de efetividade de %d%% observada nas sessões programadas reflete a adesão sistemática dos estudantes, familiares e docentes às intervenções da equipe multiprofissional, ao passo que os %d agendamento(s) ativo(s) asseguram a longitudinalidade do cuidado pedagógico. A articulação entre atendimentos presenciais e remotos demonstrou capacidade adaptativa da CLAI para superar barreiras geográficas, compatibilizar horários de contraturno e garantir escuta qualificada tanto para acolhimento psicopedagógico quanto para orientação docente.",
            taxaEfetividade, agendados);

        String articulacaoPadrao = String.format(
            "Análise da Produção Documental e Cobertura Curricular por Curso: No recorte apurado, o instrumento predominante foi %s, integrando o montante de %d registro(s) emitido(s) no período e %d documento(s) consolidado(s) no acervo histórico da unidade. Observa-se cobertura global de Plano Educacional Individualizado (PEI) em %d%% da carteira ativa (%d de %d estudante(s)), com maior concentração de demanda no curso %s. A encadeação metodológica entre Estudo de Caso, PEI, Plano de Ensino Adaptado (PEA) e Relatório de Acompanhamento Individual (RAI) assegura rastreabilidade técnico-administrativa e fundamenta as adaptações razoáveis em sala de aula.",
            docMaiorVolume, totalDocsPeriodo, totalDocsGeral, taxaCoberturaPei, totalComPei, estudantesAtivos, cursoMaiorDemanda);

        String avaliacaoPadrao = String.format(
            "Avaliação Longitudinal, Sazonalidade e Impacto Pedagógico: O comportamento da série histórica ao longo de %s evidencia a correlação direta entre o calendário acadêmico do campus e o volume de demandas encaminhadas à CLAI, com intensificação nos períodos de acolhimento de ingressantes, avaliações bimestrais e conselhos de classe. O acompanhamento sistemático de %d estudante(s) único(s) atua como fator protetivo contra a retenção e a evasão escolar, promovendo práticas alinhadas ao Desenho Universal para a Aprendizagem (DUA) e à autonomia discente.",
            rotuloPeriodo, estudantesAtivos);

        String desafiosPadrao = String.format(
            "Governança Intersetorial, Gargalos Operacionais e Pontos de Atenção: A atuação da CLAI consolidou-se de forma articulada com a Direção de Ensino, Coordenações de Curso, Departamentos Acadêmicos e docentes das disciplinas adaptadas. Contudo, a análise crítica dos fluxos aponta dois pontos prioritários de intervenção gerencial: (a) a necessidade de ampliar a celeridade na devolução docente dos PEAs e RAIs dentro dos prazos letivos; e (b) a redução do índice de %d%% de cancelamentos (%d ocorrência(s)) mediante protocolos ativos de confirmação prévia junto aos discentes e núcleos familiares, além do saneamento das %d pendência(s) documental(is) mapeada(s).",
            taxaCancelamento, cancelados, pendencias.size());

        String planejamentoPadrao = String.format(
            "Plano de Ação Prospectivo e Projeções para o Próximo Ciclo: Com base nos indicadores apurados e na projeção de %d estudante(s) sob acompanhamento contínuo, estabelecem-se quatro diretrizes operacionais: (1) executar força-tarefa técnica para concluir as %d pendência(s) documental(is) identificadas; (2) realizar busca ativa dos discentes com retornos previstos ou ausências recentes; (3) promover oficinas de formação continuada sobre flexibilização curricular e avaliação inclusiva junto aos colegiados de maior demanda; e (4) revisar a distribuição de carga horária técnica da equipe para manter a taxa de efetividade acima de 85%%.",
            projecaoDemandaProximo, pendencias.size());

        String consideracoesPadrao = "Parecer Conclusivo e Encaminhamento Institucional: Os dados quantitativos, as análises diagnósticas e as projeções sistematizadas neste documento evidenciam a solidez técnica e a relevância estratégica da CLAI na efetivação da Política de Educação Inclusiva no IFPB Campus Cajazeiras. Encaminha-se o presente relatório à apreciação da Coordenação e da Direção de Ensino para ciência, registro institucional e deliberação sobre as recomendações propostas.";

        LocalDateTime agora = LocalDateTime.now();
        return new DadosConsolidados(
                p, titulo, subtitulo, rotuloPeriodo,
                inicio.format(fmtData) + " a " + fim.format(fmtData),
                agora.format(fmtDataHora), agora.format(fmtExtenso),
                geradoPor != null && !geradoPor.isBlank() ? geradoPor : "Equipe Técnica CLAI",
                anonimizado,
                estudantesAtivos, novosAcompanhamentos, encerradosPeriodo,
                realizados, agendados, cancelados,
                totalDocsPeriodo, totalDocsGeral,
                porModalidade, porTipoAtd,
                distCursos, resumoDocs, listaAtendimentos, evolucaoMensal, comparativoAnual, pendencias,
                resumoPadrao, acoesPadrao, articulacaoPadrao, avaliacaoPadrao, desafiosPadrao, planejamentoPadrao, consideracoesPadrao,
                custom != null && custom.getResumoContexto() != null ? custom.getResumoContexto() : resumoPadrao,
                custom != null && custom.getAcoesInstitucionais() != null ? custom.getAcoesInstitucionais() : acoesPadrao,
                custom != null && custom.getArticulacaoInstitucional() != null ? custom.getArticulacaoInstitucional() : articulacaoPadrao,
                custom != null && custom.getAvaliacaoResultados() != null ? custom.getAvaliacaoResultados() : avaliacaoPadrao,
                custom != null && custom.getDesafiosLimitacoes() != null ? custom.getDesafiosLimitacoes() : desafiosPadrao,
                custom != null && custom.getPlanejamentoProximo() != null ? custom.getPlanejamentoProximo() : planejamentoPadrao,
                custom != null && custom.getConsideracoesFinais() != null ? custom.getConsideracoesFinais() : consideracoesPadrao
        );
    }

    private DocumentoResumo criarDocResumo(String tipo, int noPeriodo, int totalGeral, int totalDocsPeriodo) {
        int pct = totalDocsPeriodo == 0 ? 0 : (int) Math.round((noPeriodo * 100.0) / totalDocsPeriodo);
        return new DocumentoResumo(tipo, noPeriodo, totalGeral, pct);
    }

    private String resolverNomeAluno(String alunoId, Map<String, Aluno> mapa, Map<String, String> aliases, boolean anonimizado) {
        if (alunoId == null || alunoId.isBlank()) return "Estudante não vinculado";
        if (anonimizado) return aliases.getOrDefault(alunoId, "Estudante");
        Aluno a = mapa.get(alunoId);
        return a != null ? valorOu(a.getNome(), "Sem nome") : "Estudante (" + alunoId + ")";
    }

    private String valorOu(String val, String padrao) {
        return (val == null || val.isBlank()) ? padrao : val.trim();
    }

    private boolean estaNoIntervalo(LocalDate data, LocalDate inicio, LocalDate fim) {
        return data != null && !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private String normalizarPeriodicidade(String p) {
        if (p == null) return "MENSAL";
        String up = p.trim().toUpperCase(Locale.ROOT);
        return (up.equals("SEMESTRAL") || up.equals("ANUAL")) ? up : "MENSAL";
    }

    private String montarRotuloPeriodo(String p, int ano, Integer mes, Integer semestre) {
        if ("ANUAL".equals(p)) return String.valueOf(ano);
        if ("SEMESTRAL".equals(p)) {
            int s = (semestre != null && semestre == 2) ? 2 : 1;
            return ano + "." + s + " (" + s + "º Semestre)";
        }
        int m = (mes != null && mes >= 1 && mes <= 12) ? mes : LocalDate.now().getMonthValue();
        String nomeMes = Month.of(m).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"));
        return nomeMes.substring(0, 1).toUpperCase(Locale.ROOT) + nomeMes.substring(1) + "/" + ano;
    }

    private LocalDate[] calcularIntervalo(String p, int ano, Integer mes, Integer semestre) {
        if ("ANUAL".equals(p)) return new LocalDate[]{LocalDate.of(ano, 1, 1), LocalDate.of(ano, 12, 31)};
        if ("SEMESTRAL".equals(p)) {
            int s = (semestre != null && semestre == 2) ? 2 : 1;
            return s == 1 ? new LocalDate[]{LocalDate.of(ano, 1, 1), LocalDate.of(ano, 6, 30)}
                          : new LocalDate[]{LocalDate.of(ano, 7, 1), LocalDate.of(ano, 12, 31)};
        }
        int m = (mes != null && mes >= 1 && mes <= 12) ? mes : LocalDate.now().getMonthValue();
        YearMonth ym = YearMonth.of(ano, m);
        return new LocalDate[]{ym.atDay(1), ym.atEndOfMonth()};
    }

    public record CursoResumo(String rotulo, int quantidade, int percentual, int comPei, int percentualPei) {}
    public record DocumentoResumo(String tipo, int noPeriodo, int totalGeral, int percentualPeriodo) {}
    public record AtendimentoLinha(String data, String estudante, String profissional, String modalidade, String status) {}
    public record EvolucaoLinha(String rotuloMes, int atendimentos, int documentos) {}
    public record ComparativoSemestre(String semestreRotulo, int atendimentos, int documentos) {}
    public record PendenciaItem(String categoria, String estudante, String detalhe) {}

    public record DadosConsolidados(
            String periodicidade, String tituloRelatorio, String subtituloFinalidade, String rotuloPeriodo,
            String intervaloFormatado, String dataEmissao, String dataExtenso, String geradoPor, boolean anonimizado,
            int estudantesAtivos, int novosAcompanhamentos, int encerradosPeriodo,
            int atendimentosRealizados, int atendimentosAgendados, int atendimentosCancelados,
            int totalDocumentosPeriodo, int totalDocumentosGeral,
            Map<String, Integer> porModalidade, Map<String, Integer> porTipoAtd,
            List<CursoResumo> distribuicaoCursos, List<DocumentoResumo> resumoDocumentos,
            List<AtendimentoLinha> listaAtendimentos, List<EvolucaoLinha> evolucaoMensal,
            List<ComparativoSemestre> comparativoAnual, List<PendenciaItem> pendencias,
            String resumoContextoPadrao, String acoesInstitucionaisPadrao, String articulacaoInstitucionalPadrao,
            String avaliacaoResultadosPadrao, String desafiosLimitacoesPadrao, String planejamentoProximoPadrao,
            String consideracoesFinaisPadrao,
            String resumoContexto, String acoesInstitucionais, String articulacaoInstitucional,
            String avaliacaoResultados, String desafiosLimitacoes, String planejamentoProximo,
            String consideracoesFinais
    ) {}
}
