package br.ifpb.edu.clai.service;

import java.awt.Color;
import java.awt.Rectangle;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.poi.sl.usermodel.ShapeType;
import org.apache.poi.sl.usermodel.TextParagraph.TextAlign;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFAutoShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextBox;
import org.apache.poi.xslf.usermodel.XSLFTextParagraph;
import org.apache.poi.xslf.usermodel.XSLFTextRun;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import br.ifpb.edu.clai.model.Agendamento;
import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.EstudoDeCaso;
import br.ifpb.edu.clai.model.Pea;
import br.ifpb.edu.clai.model.Pei;
import br.ifpb.edu.clai.model.PlanoAcao;
import br.ifpb.edu.clai.model.Rai;
import br.ifpb.edu.clai.model.RelatorioAtendimento;
import br.ifpb.edu.clai.model.RelatorioObservacao;
import br.ifpb.edu.clai.model.RelatorioPeriodo;
import br.ifpb.edu.clai.model.StatusAgendamento;
import br.ifpb.edu.clai.repository.AgendamentoRepository;
import br.ifpb.edu.clai.repository.AlunoRepository;
import br.ifpb.edu.clai.repository.EstudoDeCasoRepository;
import br.ifpb.edu.clai.repository.PeaRepository;
import br.ifpb.edu.clai.repository.PeiRepository;
import br.ifpb.edu.clai.repository.PlanoAcaoRepository;
import br.ifpb.edu.clai.repository.RaiRepository;
import br.ifpb.edu.clai.repository.RelatorioAtendimentoRepository;
import br.ifpb.edu.clai.repository.RelatorioObservacaoRepository;
import br.ifpb.edu.clai.repository.RelatorioPeriodoRepository;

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

    public RelatorioPeriodo registrarEmissao(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String formatoInicial, String geradoPor) {
        String p = normalizarPeriodicidade(periodicidade);
        String titulo = "Relatório Técnico " + formatarNomePeriodicidade(p) + " — " + montarRotuloPeriodo(p, ano, mes, semestre);
        RelatorioPeriodo rp = new RelatorioPeriodo(null, titulo, p, ano, mes, semestre, anonimizado, formatoInicial,
                geradoPor != null && !geradoPor.isBlank() ? geradoPor : "Equipe Técnica CLAI", LocalDateTime.now());
        return relatorioPeriodoRepository.save(rp);
    }

    public RelatorioPeriodo buscarPorId(String id) {
        return relatorioPeriodoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Relatório não encontrado: " + id));
    }

    public byte[] gerarPdf(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor) {
        DadosConsolidados d = consolidarDados(periodicidade, ano, mes, semestre, anonimizado, geradoPor);
        Context ctx = new Context(Locale.forLanguageTag("pt-BR"));
        ctx.setVariable("tituloRelatorio", d.tituloRelatorio());
        ctx.setVariable("intervaloFormatado", d.intervaloFormatado());
        ctx.setVariable("dataEmissao", d.dataEmissao());
        ctx.setVariable("dataExtenso", d.dataExtenso());
        ctx.setVariable("geradoPor", d.geradoPor());
        ctx.setVariable("anonimizado", d.anonimizado());
        ctx.setVariable("parecerAnalitico1", d.parecerAnalitico1());
        ctx.setVariable("parecerAnalitico2", d.parecerAnalitico2());
        ctx.setVariable("notaInterpretativaKpis", d.notaInterpretativaKpis());
        ctx.setVariable("analiseCursosTexto", d.analiseCursosTexto());
        ctx.setVariable("analiseMotivosTexto", d.analiseMotivosTexto());
        ctx.setVariable("analiseDocumentosTexto", d.analiseDocumentosTexto());
        ctx.setVariable("analiseAtendimentosTexto", d.analiseAtendimentosTexto());
        ctx.setVariable("consideracoesFinaisTexto", d.consideracoesFinaisTexto());
        ctx.setVariable("totalEstudantesAtivos", d.totalEstudantesAtivos());
        ctx.setVariable("novosEstudantesPeriodo", d.novosEstudantesPeriodo());
        ctx.setVariable("estudantesComPeiCount", d.estudantesComPeiCount());
        ctx.setVariable("taxaCoberturaPei", d.taxaCoberturaPei());
        ctx.setVariable("totalAtendimentosPeriodo", d.totalAtendimentosPeriodo());
        ctx.setVariable("mediaAtendimentosPorAluno", d.mediaAtendimentosPorAluno());
        ctx.setVariable("atendimentosRealizados", d.atendimentosRealizados());
        ctx.setVariable("atendimentosAgendados", d.atendimentosAgendados());
        ctx.setVariable("atendimentosCancelados", d.atendimentosCancelados());
        ctx.setVariable("taxaComparecimento", d.taxaComparecimento());
        ctx.setVariable("taxaRetorno", d.taxaRetorno());
        ctx.setVariable("totalDocumentosPeriodo", d.totalDocumentosPeriodo());
        ctx.setVariable("totalDocumentosGeral", d.totalDocumentosGeral());
        ctx.setVariable("totalPendencias", d.listaPendencias().size());
        ctx.setVariable("distribuicaoCursos", d.distribuicaoCursos());
        ctx.setVariable("distribuicaoMotivos", d.distribuicaoMotivos());
        ctx.setVariable("listaEstudantes", d.listaEstudantes());
        ctx.setVariable("listaAtendimentos", d.listaAtendimentos());
        ctx.setVariable("fichasAtendimentos", d.fichasAtendimentos());
        ctx.setVariable("resumoDocumentos", d.resumoDocumentos());
        ctx.setVariable("listaPendencias", d.listaPendencias());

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
        DadosConsolidados d = consolidarDados(periodicidade, ano, mes, semestre, anonimizado, geradoPor);
        try (XMLSlideShow ppt = new XMLSlideShow(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ppt.setPageSize(new java.awt.Dimension(960, 540));

            Color verdeIfpb = new Color(20, 83, 45);
            Color verdeMedio = new Color(21, 128, 61);
            Color azul = new Color(29, 78, 216);
            Color ambar = new Color(217, 119, 6);
            Color escuro = new Color(15, 23, 42);
            Color cinza = new Color(71, 85, 105);
            Color fundoClaro = new Color(248, 250, 252);

            // SLIDE 1: CAPA INSTITUCIONAL
            XSLFSlide s1 = ppt.createSlide();
            adicionarFundo(s1, verdeIfpb);
            adicionarTexto(s1, "MINISTÉRIO DA EDUCAÇÃO · IFPB CAMPUS CAJAZEIRAS · CLAI", 60, 125, 840, 28, 12, true, new Color(187, 247, 208));
            adicionarTexto(s1, d.tituloRelatorio(), 60, 165, 840, 110, 30, true, Color.WHITE);
            adicionarTexto(s1, "Período Apurado: " + d.intervaloFormatado(), 60, 290, 840, 34, 16, false, new Color(226, 232, 240));
            adicionarTexto(s1, "Responsável: " + d.geradoPor() + "  ·  Emissão: " + d.dataEmissao()
                    + (d.anonimizado() ? "  ·  Modo Anonimizado (LGPD)" : ""), 60, 335, 840, 30, 13, false, new Color(203, 213, 225));

            // SLIDE 2: PARECER ANALÍTICO E KPIs
            XSLFSlide s2 = ppt.createSlide();
            adicionarFundo(s2, fundoClaro);
            adicionarCabecalhoSlide(s2, "1. Síntese Analítica e Indicadores-Chave (KPIs)", d.intervaloFormatado(), verdeIfpb);
            adicionarTexto(s2, d.parecerAnalitico1(), 48, 88, 864, 72, 12, false, escuro);
            adicionarCardKpi(s2, 48, 175, 276, 135, "DISCENTES ACOMPANHADOS", String.valueOf(d.totalEstudantesAtivos()),
                    d.novosEstudantesPeriodo() + " novo(s) no período", verdeMedio);
            adicionarCardKpi(s2, 342, 175, 276, 135, "COBERTURA DE PEI ATIVO", d.taxaCoberturaPei() + "%",
                    d.estudantesComPeiCount() + " de " + d.totalEstudantesAtivos() + " com PEI", verdeIfpb);
            adicionarCardKpi(s2, 636, 175, 276, 135, "ATENDIMENTOS NO RECORTE", String.valueOf(d.totalAtendimentosPeriodo()),
                    "Média: " + d.mediaAtendimentosPorAluno() + "/discente", azul);
            adicionarCardKpi(s2, 48, 330, 276, 135, "TAXA DE COMPARECIMENTO", d.taxaComparecimento() + "%",
                    d.atendimentosRealizados() + " realizados · " + d.atendimentosCancelados() + " cancelados", azul);
            adicionarCardKpi(s2, 342, 330, 276, 135, "PRODUÇÃO DOCUMENTAL", String.valueOf(d.totalDocumentosPeriodo()),
                    "Acervo total: " + d.totalDocumentosGeral() + " instrumentos", verdeMedio);
            adicionarCardKpi(s2, 636, 330, 276, 135, "CONTINUIDADE / RETORNOS", d.taxaRetorno() + "%",
                    d.listaPendencias().size() + " pendência(s) / retorno(s)", ambar);

            // SLIDE 3: DISTRIBUIÇÃO POR CURSO E PRODUÇÃO DOCUMENTAL
            XSLFSlide s3 = ppt.createSlide();
            adicionarFundo(s3, fundoClaro);
            adicionarCabecalhoSlide(s3, "2. Distribuição por Curso e Produção Documental", d.intervaloFormatado(), verdeIfpb);

            StringBuilder cursosTxt = new StringBuilder("Discentes e Cobertura de PEI por Curso:\n\n");
            if (d.distribuicaoCursos().isEmpty()) {
                cursosTxt.append("Nenhum curso registrado na base.\n");
            } else {
                for (CursoResumo c : d.distribuicaoCursos()) {
                    cursosTxt.append("• ").append(c.rotulo()).append(": ")
                            .append(c.quantidade()).append(" discente(s) (").append(c.percentual()).append("%) — PEI: ")
                            .append(c.comPei()).append(" (").append(c.percentualPei()).append("%)\n");
                }
            }
            adicionarTexto(s3, cursosTxt.toString(), 48, 95, 430, 395, 13, false, escuro);

            StringBuilder docsTxt = new StringBuilder("Instrumentos Técnico-Pedagógicos:\n\n");
            for (DocumentoResumo doc : d.resumoDocumentos()) {
                docsTxt.append("• ").append(doc.tipo()).append(": ")
                        .append(doc.noPeriodo()).append(" no período  |  ")
                        .append(doc.totalGeral()).append(" acumulado (").append(doc.percentualPeriodo()).append("%)\n");
            }
            adicionarTexto(s3, docsTxt.toString(), 500, 95, 412, 395, 13, false, escuro);

                        // SLIDE 4: MOTIVOS DE PROCURA E CARACTERIZAÇÃO DA DEMANDA DISCENTE
            XSLFSlide sMot = ppt.createSlide();
            adicionarFundo(sMot, fundoClaro);
            adicionarCabecalhoSlide(sMot, "3. Motivos de Procura e Caracterização da Demanda", d.intervaloFormatado(), verdeIfpb);
            adicionarTexto(sMot, d.analiseMotivosTexto(), 48, 86, 864, 92, 12, false, escuro);

            StringBuilder motTxt = new StringBuilder("Distribuição dos Motivos Declarados pelos Estudantes:\n\n");
            if (d.distribuicaoMotivos().isEmpty()) {
                motTxt.append("Nenhum motivo registrado na base até o momento.\n");
            } else {
                for (MotivoBuscaResumo m : d.distribuicaoMotivos()) {
                    motTxt.append("• ").append(m.motivo()).append(": ")
                          .append(m.quantidade()).append(" discente(s) (")
                          .append(m.percentual()).append("%)\n");
                }
            }
            adicionarTexto(sMot, motTxt.toString(), 48, 190, 864, 305, 13, false, escuro);

            // SLIDE 5: PENDÊNCIAS PRIORITÁRIAS E PLANO DE AÇÃO
            XSLFSlide s4 = ppt.createSlide();
            adicionarFundo(s4, fundoClaro);
            adicionarCabecalhoSlide(s4, "4. Pendências Prioritárias e Agenda de Continuidade", d.intervaloFormatado(), verdeIfpb);
            adicionarTexto(s4, d.parecerAnalitico2(), 48, 88, 864, 65, 12, false, cinza);
            StringBuilder pendTxt = new StringBuilder();
            if (d.listaPendencias().isEmpty()) {
                pendTxt.append("Nenhuma pendência documental ou retorno em atraso identificado no período.");
            } else {
                int limite = Math.min(d.listaPendencias().size(), 9);
                for (int i = 0; i < limite; i++) {
                    PendenciaItem p = d.listaPendencias().get(i);
                    pendTxt.append("• [").append(p.categoria()).append("] ").append(p.estudante()).append(" — ").append(p.detalhe()).append("\n");
                }
            }
            adicionarTexto(s4, pendTxt.toString(), 48, 165, 864, 330, 13, false, escuro);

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
        adicionarTexto(slide, subtitulo, 680, 18, 232, 30, 12, false, new Color(226, 232, 240));
    }

    private void adicionarCardKpi(XSLFSlide slide, int x, int y, int w, int h, String titulo, String valor, String det, Color destaque) {
        XSLFAutoShape card = slide.createAutoShape();
        card.setShapeType(ShapeType.ROUND_RECT);
        card.setAnchor(new Rectangle(x, y, w, h));
        card.setFillColor(Color.WHITE);
        card.setLineColor(new Color(203, 213, 225));
        card.setLineWidth(1.0);
        adicionarTexto(slide, titulo, x + 14, y + 12, w - 28, 22, 10, true, new Color(71, 85, 105));
        adicionarTexto(slide, valor, x + 14, y + 40, w - 28, 44, 28, true, destaque);
        adicionarTexto(slide, det, x + 14, y + 92, w - 28, 26, 11, false, new Color(100, 116, 139));
    }

    private void adicionarTexto(XSLFSlide slide, String texto, int x, int y, int w, int h, double fontSize, boolean bold, Color cor) {
        XSLFTextBox box = slide.createTextBox();
        box.setAnchor(new Rectangle(x, y, w, h));
        box.clearText();
        String[] linhas = texto.split("\n");
        for (int i = 0; i < linhas.length; i++) {
            XSLFTextParagraph p = box.addNewTextParagraph();
            p.setTextAlign(TextAlign.LEFT);
            XSLFTextRun r = p.addNewTextRun();
            r.setText(linhas[i]);
            r.setFontSize(fontSize);
            r.setBold(bold);
            r.setFontColor(cor);
        }
    }

    private DadosConsolidados consolidarDados(String periodicidade, int ano, Integer mes, Integer semestre, boolean anonimizado, String geradoPor) {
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
                aliasAlunos.put(a.getId(), String.format("Discente #%03d", idxAlias++));
            }
        }

        List<Pei> todosPeis = peiRepository.findAll();
        Set<String> alunosComPei = todosPeis.stream()
                .map(Pei::getAlunoId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());

        int novosNoPeriodo = 0;
        List<EstudanteLinha> listaEstudantes = new ArrayList<>();
        Map<String, int[]> mapaCursos = new HashMap<>();
        Map<String, Integer> mapaMotivos = new HashMap<>(); // [total, comPei]

        for (Aluno a : todosAlunos) {
            String nomeExibicao = anonimizado ? aliasAlunos.getOrDefault(a.getId(), "Discente") : valorOu(a.getNome(), "Sem nome");
            String matExibicao = anonimizado ? "SIGILO-LGPD"
                    : (a.getMatricula() != null ? valorOu(a.getMatricula().getNumeroMatricula(), "—") : "—");
            String curso = a.getMatricula() != null ? valorOu(a.getMatricula().getCurso(), "Não informado") : "Não informado";
            String periodoLetivo = a.getMatricula() != null ? valorOu(a.getMatricula().getPeriodoLetivo(), "—") : "—";
            boolean possuiPei = a.getId() != null && alunosComPei.contains(a.getId());

            listaEstudantes.add(new EstudanteLinha(nomeExibicao, matExibicao, curso, periodoLetivo, possuiPei));

            int[] cont = mapaCursos.computeIfAbsent(curso, k -> new int[]{0, 0});
            cont[0]++;
            if (possuiPei) cont[1]++;
            String mot = (a.getMotivoBuscaClai() != null && !a.getMotivoBuscaClai().isBlank())
                    ? a.getMotivoBuscaClai().trim()
                    : "Não informado / Cadastro anterior";
            mapaMotivos.merge(mot, 1, Integer::sum);
        }

        int totalAlunos = todosAlunos.size();
        int comPeiCount = (int) listaEstudantes.stream().filter(EstudanteLinha::possuiPei).count();
        int taxaCoberturaPei = totalAlunos == 0 ? 0 : (int) Math.round((comPeiCount * 100.0) / totalAlunos);

        List<CursoResumo> distribuicaoCursos = mapaCursos.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue()[0], e1.getValue()[0]))
                .map(e -> {
                    int qtd = e.getValue()[0];
                    int comPei = e.getValue()[1];
                    int pct = totalAlunos == 0 ? 0 : (int) Math.round((qtd * 100.0) / totalAlunos);
                    int pctPei = qtd == 0 ? 0 : (int) Math.round((comPei * 100.0) / qtd);
                    return new CursoResumo(e.getKey(), qtd, pct, comPei, pctPei);
                })
                .toList();

        List<MotivoBuscaResumo> distribuicaoMotivos = mapaMotivos.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .map(e -> new MotivoBuscaResumo(
                        e.getKey(),
                        e.getValue(),
                        totalAlunos == 0 ? 0 : (int) Math.round((e.getValue() * 100.0) / totalAlunos)
                ))
                .toList();

        List<Agendamento> todosAgendamentos = agendamentoRepository.findAll();
        List<Agendamento> agsPeriodo = todosAgendamentos.stream()
                .filter(ag -> estaNoIntervalo(ag.getData(), inicio, fim))
                .sorted(Comparator.comparing(Agendamento::getData, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<RelatorioAtendimento> todosRelsAtd = relatorioAtendimentoRepository.findAll();
        List<RelatorioAtendimento> relsAtdPeriodo = todosRelsAtd.stream()
                .filter(r -> estaNoIntervalo(r.getDataAtendimento(), inicio, fim))
                .sorted(Comparator.comparing(RelatorioAtendimento::getDataAtendimento, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        int realizados = 0;
        int agendados = 0;
        int cancelados = 0;
        List<AtendimentoLinha> listaAtendimentos = new ArrayList<>();
        Map<String, Integer> contagemModalidade = new HashMap<>();
        Set<String> alunosAtendidosIds = new java.util.HashSet<>();

        for (Agendamento ag : agsPeriodo) {
            StatusAgendamento st = ag.getStatus();
            if (st == StatusAgendamento.REALIZADO) realizados++;
            else if (st == StatusAgendamento.CANCELADO) cancelados++;
            else agendados++;

            if (ag.getAlunoId() != null) alunosAtendidosIds.add(ag.getAlunoId());
            String mod = valorOu(ag.getModalidade(), "Presencial");
            contagemModalidade.merge(mod, 1, Integer::sum);

            String est = resolverNomeAluno(ag.getAlunoId(), mapaAlunos, aliasAlunos, anonimizado);
            listaAtendimentos.add(new AtendimentoLinha(
                    ag.getData() != null ? ag.getData().format(fmtData) : "—",
                    est,
                    valorOu(ag.getProfissionalResponsavel(), "Equipe CLAI"),
                    mod,
                    st != null ? st.name() : "AGENDADO"
            ));
        }

        List<FichaAtendimentoItem> fichasAtendimentos = new ArrayList<>();
        int retornosPrevistosCount = 0;
        for (RelatorioAtendimento r : relsAtdPeriodo) {
            if (r.getAlunoId() != null) alunosAtendidosIds.add(r.getAlunoId());
            String mod = valorOu(r.getModalidade(), "Presencial");
            if (agsPeriodo.isEmpty()) {
                contagemModalidade.merge(mod, 1, Integer::sum);
            }
            boolean reqRetorno = Boolean.TRUE.equals(r.getNecessitaAcompanhamento());
            if (reqRetorno) retornosPrevistosCount++;

            fichasAtendimentos.add(new FichaAtendimentoItem(
                    valorOu(r.getCodigoAtendimento(), "ATD"),
                    valorOu(r.getTitulo(), "Atendimento Especializado"),
                    r.getDataAtendimento() != null ? r.getDataAtendimento().format(fmtData) : "—",
                    resolverNomeAluno(r.getAlunoId(), mapaAlunos, aliasAlunos, anonimizado),
                    valorOu(r.getProfissionalResponsavel(), "Equipe CLAI"),
                    mod,
                    valorOu(r.getTipoAtendimento(), "Acompanhamento"),
                    r.getObjetivo(),
                    r.getAtividadesRealizadas(),
                    r.getObservacoes(),
                    r.getEncaminhamentos(),
                    r.getDataProximoAcompanhamento() != null ? r.getDataProximoAcompanhamento().format(fmtData) : null
            ));
        }

        int totalAtendimentos = Math.max(agsPeriodo.size(), relsAtdPeriodo.size());
        int totalBaseComparecimento = realizados + cancelados;
        int taxaComparecimento = totalBaseComparecimento == 0 ? 100 : (int) Math.round((realizados * 100.0) / totalBaseComparecimento);
        int taxaRetorno = relsAtdPeriodo.isEmpty() ? 0 : (int) Math.round((retornosPrevistosCount * 100.0) / relsAtdPeriodo.size());
        String mediaPorAluno = alunosAtendidosIds.isEmpty() ? "0,0"
                : String.format(Locale.forLanguageTag("pt-BR"), "%.1f", (double) totalAtendimentos / alunosAtendidosIds.size());

        String modalidadePredominante = contagemModalidade.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + " registro(s))")
                .orElse("Presencial");

        List<EstudoDeCaso> estudos = estudoDeCasoRepository.findAll();
        List<Pea> peas = peaRepository.findAll();
        List<Rai> rais = raiRepository.findAll();
        List<PlanoAcao> planos = planoAcaoRepository.findAll();
        List<RelatorioObservacao> observacoes = relatorioObservacaoRepository.findAll();

        int ecPer = (int) estudos.stream().filter(x -> x.getDatasAtendimentoAnamnese() != null
                && x.getDatasAtendimentoAnamnese().stream().anyMatch(dt -> estaNoIntervalo(dt, inicio, fim))).count();
        novosNoPeriodo = ecPer;
        int peiPer = (int) todosPeis.stream().filter(x -> x.getDadosAcademicos() != null
                && estaNoIntervalo(x.getDadosAcademicos().getDataElaboracao(), inicio, fim)).count();
        int peaPer = (int) peas.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), inicio, fim)).count();
        int raiPer = (int) rais.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), inicio, fim)).count();
        int paPer = (int) planos.stream().filter(x -> estaNoIntervalo(x.getDataElaboracao(), inicio, fim)).count();
        int roPer = (int) observacoes.stream().filter(x -> estaNoIntervalo(x.getDataObservacao(), inicio, fim)).count();
        int raPer = relsAtdPeriodo.size();

        int totalDocsPeriodo = ecPer + peiPer + peaPer + raiPer + paPer + roPer + raPer;
        int totalDocsGeral = estudos.size() + todosPeis.size() + peas.size() + rais.size() + planos.size() + observacoes.size() + todosRelsAtd.size();

        List<DocumentoResumo> resumoDocs = List.of(
                criarDocResumo("Estudo de Caso (EC)", ecPer, estudos.size(), totalDocsPeriodo),
                criarDocResumo("Plano Educacional Individualizado (PEI)", peiPer, todosPeis.size(), totalDocsPeriodo),
                criarDocResumo("Plano de Ensino Adaptado (PEA)", peaPer, peas.size(), totalDocsPeriodo),
                criarDocResumo("Relatório de Acompanhamento Individual (RAI)", raiPer, rais.size(), totalDocsPeriodo),
                criarDocResumo("Plano de Ação Institucional", paPer, planos.size(), totalDocsPeriodo),
                criarDocResumo("Relatório de Observação em Sala", roPer, observacoes.size(), totalDocsPeriodo),
                criarDocResumo("Relatório Técnico de Atendimento", raPer, todosRelsAtd.size(), totalDocsPeriodo)
        );

        List<PendenciaItem> pendencias = new ArrayList<>();
        for (Aluno a : todosAlunos) {
            if (a.getId() != null && !alunosComPei.contains(a.getId())) {
                pendencias.add(new PendenciaItem(
                        "Instrumento Pedagógico",
                        resolverNomeAluno(a.getId(), mapaAlunos, aliasAlunos, anonimizado),
                        "Discente sem Plano Educacional Individualizado (PEI) formalizado na base."
                ));
            }
        }
        for (RelatorioAtendimento r : relsAtdPeriodo) {
            if (Boolean.TRUE.equals(r.getNecessitaAcompanhamento())) {
                String dataRet = r.getDataProximoAcompanhamento() != null ? r.getDataProximoAcompanhamento().format(fmtData) : "A agendar";
                pendencias.add(new PendenciaItem(
                        "Continuidade de Atendimento",
                        resolverNomeAluno(r.getAlunoId(), mapaAlunos, aliasAlunos, anonimizado),
                        "Retorno técnico sinalizado para " + dataRet + " — " + valorOu(r.getEncaminhamentos(), "Acompanhamento contínuo.")
                ));
            }
        }

        String parecer1 = String.format(
                "No período analisado, a CLAI manteve o acompanhamento ativo de %d discente(s) (com %d novo(s) ingresso(s) no recorte) e contabilizou %d registro(s) de atendimento, alcançando uma densidade média de %s intervenção(ões) por estudante atendido. A taxa de comparecimento nos agendamentos concluídos atingiu %d%%, com predominância da modalidade %s.",
                totalAlunos, novosNoPeriodo, totalAtendimentos, mediaPorAluno, taxaComparecimento, modalidadePredominante
        );

        String parecer2 = String.format(
                "Sob a ótica de formalização pedagógica, %d%% dos discentes acompanhados (%d de %d) possuem Plano Educacional Individualizado (PEI) ativo. Durante o recorte, foram emitidos %d instrumento(s) técnico-pedagógico(s) — elevando o acervo institucional acumulado para %d documento(s) — e identificadas %d ação(ões) prioritária(s) de continuidade ou elaboração documental.",
                taxaCoberturaPei, comPeiCount, totalAlunos, totalDocsPeriodo, totalDocsGeral, pendencias.size()
        );

        String avaliacaoPei = taxaCoberturaPei >= 80
                ? "patamar considerado consolidado, demonstrando alinhamento efetivo entre diagnóstico e planejamento curricular"
                : (taxaCoberturaPei >= 50
                ? "patamar intermediário, recomendando-se priorizar os colegiados com estudantes ainda sem PEI formalizado"
                : "patamar que demanda força-tarefa pedagógica junto às coordenações de curso para ampliação da cobertura documental");

        String notaKpis = String.format(
                "A taxa de cobertura de PEI em %d%% (%d de %d discentes) situa-se em %s. Em relação à adesão aos atendimentos programados, o índice de %d%% de comparecimento (%d realizados frente a %d cancelamentos) reflete o engajamento discente e a efetividade do monitoramento preventivo da equipe, enquanto %d%% das intervenções registradas demandaram agendamento de retorno sistemático.",
                taxaCoberturaPei, comPeiCount, totalAlunos, avaliacaoPei, taxaComparecimento, realizados, cancelados, taxaRetorno
        );

        String analiseMotivos = distribuicaoMotivos.isEmpty()
                ? "Até o fechamento deste recorte temporal, não há registros classificados quanto ao fator motivador inicial da procura pela Coordenação Local de Acessibilidade e Inclusão (CLAI) na base discente ativa. Recomenda-se que a equipe multiprofissional realize a atualização progressiva desse indicador durante os próximos atendimentos de acolhimento, entrevistas de anamnese e revisões de Estudo de Caso, consolidando uma série histórica fidedigna sobre as demandas de ingresso."
                : String.format(
                "A análise técnico-pedagógica dos fatores que conduzem os discentes a buscar a Coordenação Local de Acessibilidade e Inclusão (CLAI) evidencia que a demanda predominante concentra-se em '%s', abrangendo %d estudante(s), o que corresponde a %d%% do universo discente acompanhado no IFPB Campus Cajazeiras. Esse mapeamento etiológico da procura — captado tanto por meio da iniciativa espontânea do próprio estudante no ato do auto-cadastro institucional quanto durante a triagem realizada pela equipe técnica — permite compreender com precisão a natureza das barreiras enfrentadas no cotidiano formativo. Sob a ótica da Política Nacional de Educação Especial na Perspectiva da Educação Inclusiva e das diretrizes institucionais de assistência estudantil, identificar precocemente se a busca decorre de necessidades de acolhimento psicossocial, adequação curricular e avaliativa (PEI/PEA), disponibilização de recursos de tecnologia assistiva, organização da rotina de estudos ou acompanhamento de condições específicas de saúde e neurodivergência possibilita à equipe interdisciplinar agir de modo preventivo, articulando os colegiados de curso, os docentes das componentes curriculares e as famílias antes que as dificuldades acadêmicas evoluam para retenção disciplinar, sofrimento psíquico ou evasão escolar.",
                distribuicaoMotivos.get(0).motivo(),
                distribuicaoMotivos.get(0).quantidade(),
                distribuicaoMotivos.get(0).percentual()
        );

        String analiseCursos = distribuicaoCursos.isEmpty()
                ? "Ainda não há registros de vinculação por curso na base discente."
                : String.format(
                "A distribuição acadêmica evidencia maior concentração de demanda no curso de %s, que reúne %d discente(s) (%d%% do público acompanhado pela CLAI), apresentando %d%% de cobertura de PEI elaborado. Ao todo, a coordenação atende estudantes distribuídos em %d oferta(s) formativa(s) do campus, exigindo articulação interdisciplinar contínua com os respectivos núcleos docentes.",
                distribuicaoCursos.get(0).rotulo(),
                distribuicaoCursos.get(0).quantidade(),
                distribuicaoCursos.get(0).percentual(),
                distribuicaoCursos.get(0).percentualPei(),
                distribuicaoCursos.size()
        );

        String docDestaque = resumoDocs.stream()
                .max(Comparator.comparingInt(DocumentoResumo::noPeriodo))
                .filter(x -> x.noPeriodo() > 0)
                .map(x -> x.tipo() + " (" + x.noPeriodo() + " emissão/ões)")
                .orElse("nenhum novo instrumento emitido especificamente dentro deste recorte temporal");

        String analiseDocumentos = String.format(
                "No intervalo avaliado, a produção documental totalizou %d registro(s), somando-se ao acervo histórico de %d instrumento(s) arquivados no sistema da CLAI. O instrumento com maior movimentação no período foi %s, evidenciando o esforço da equipe multiprofissional e docente em manter atualizados os registros de adaptação curricular e evolução da aprendizagem.",
                totalDocsPeriodo, totalDocsGeral, docDestaque
        );

        String analiseAtendimentos = totalAtendimentos == 0
                ? "No recorte selecionado não houve lançamento de atendimentos individuais, mantendo-se o acompanhamento documental e o monitoramento preventivo da base discente."
                : String.format(
                "Foram contabilizados %d atendimento(s) distribuídos entre %d estudante(s) distinto(s) (média de %s atendimento(s) por discente), com predominância da modalidade %s. As fichas analíticas abaixo detalham os objetivos pedagógicos, as intervenções executadas e os encaminhamentos pactuados.",
                totalAtendimentos, alunosAtendidosIds.size(), mediaPorAluno, modalidadePredominante
        );

        int alunosSemPei = Math.max(0, totalAlunos - comPeiCount);
        String consideracoesFinais = String.format(
                "A análise consolidada do período demonstra a relevância estratégica da CLAI na promoção da permanência, acessibilidade e êxito acadêmico no IFPB Campus Cajazeiras. Como encaminhamentos prioritários para o próximo ciclo, recomenda-se: (i) concluir a elaboração dos %d Plano(s) Educacional(is) Individualizado(s) ainda pendente(s) em articulação com os docentes das disciplinas; (ii) assegurar o cumprimento dos %d retorno(s) técnico(s) sinalizado(s) nas fichas de atendimento; e (iii) fortalecer os momentos de formação continuada e orientação pedagógica junto às coordenações de curso.",
                alunosSemPei, retornosPrevistosCount
        );

        String rotuloPeriodo = montarRotuloPeriodo(p, ano, mes, semestre);
        String titulo = "Relatório Técnico " + formatarNomePeriodicidade(p) + " — " + rotuloPeriodo;
        String intervaloFmt = inicio.format(fmtData) + " a " + fim.format(fmtData) + " (" + rotuloPeriodo + ")";
        LocalDateTime agora = LocalDateTime.now();

        return new DadosConsolidados(
                titulo,
                intervaloFmt,
                agora.format(fmtDataHora),
                agora.format(fmtExtenso),
                geradoPor != null && !geradoPor.isBlank() ? geradoPor : "Equipe Técnica CLAI",
                anonimizado,
                parecer1,
                parecer2,
                notaKpis,
                analiseCursos,
                analiseMotivos,
                analiseDocumentos,
                analiseAtendimentos,
                consideracoesFinais,
                totalAlunos,
                novosNoPeriodo,
                comPeiCount,
                taxaCoberturaPei,
                totalAtendimentos,
                mediaPorAluno,
                realizados,
                agendados,
                cancelados,
                taxaComparecimento,
                taxaRetorno,
                totalDocsPeriodo,
                totalDocsGeral,
                distribuicaoCursos,
                distribuicaoMotivos,
                listaEstudantes,
                listaAtendimentos,
                fichasAtendimentos,
                resumoDocs,
                pendencias
        );
    }

    private DocumentoResumo criarDocResumo(String tipo, int noPeriodo, int totalGeral, int totalDocsPeriodo) {
        int pct = totalDocsPeriodo == 0 ? 0 : (int) Math.round((noPeriodo * 100.0) / totalDocsPeriodo);
        return new DocumentoResumo(tipo, noPeriodo, totalGeral, pct);
    }

    private String resolverNomeAluno(String alunoId, Map<String, Aluno> mapa, Map<String, String> aliases, boolean anonimizado) {
        if (alunoId == null || alunoId.isBlank()) return "Estudante não vinculado";
        if (anonimizado) return aliases.getOrDefault(alunoId, "Discente");
        Aluno a = mapa.get(alunoId);
        return a != null ? valorOu(a.getNome(), "Sem nome") : "Estudante (" + alunoId + ")";
    }

    private String valorOu(String val, String padrao) {
        return (val == null || val.isBlank()) ? padrao : val.trim();
    }

    private LocalDate instantParaLocalDate(Instant instant) {
        if (instant == null) return null;
        return instant.atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private boolean estaNoIntervalo(LocalDate data, LocalDate inicio, LocalDate fim) {
        if (data == null) return false;
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private String normalizarPeriodicidade(String p) {
        if (p == null) return "MENSAL";
        String up = p.trim().toUpperCase(Locale.ROOT);
        if (up.equals("SEMESTRAL") || up.equals("ANUAL")) return up;
        return "MENSAL";
    }

    private String formatarNomePeriodicidade(String p) {
        return switch (p) {
            case "SEMESTRAL" -> "Semestral";
            case "ANUAL" -> "Anual";
            default -> "Mensal";
        };
    }

    private String montarRotuloPeriodo(String p, int ano, Integer mes, Integer semestre) {
        if ("ANUAL".equals(p)) return String.valueOf(ano);
        if ("SEMESTRAL".equals(p)) {
            int s = (semestre != null && semestre == 2) ? 2 : 1;
            return ano + "." + s + " (" + s + "º Semestre)";
        }
        int m = (mes != null && mes >= 1 && mes <= 12) ? mes : LocalDate.now().getMonthValue();
        String nomeMes = Month.of(m).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"));
        nomeMes = nomeMes.substring(0, 1).toUpperCase(Locale.ROOT) + nomeMes.substring(1);
        return nomeMes + "/" + ano;
    }

    private LocalDate[] calcularIntervalo(String p, int ano, Integer mes, Integer semestre) {
        if ("ANUAL".equals(p)) {
            return new LocalDate[]{LocalDate.of(ano, 1, 1), LocalDate.of(ano, 12, 31)};
        }
        if ("SEMESTRAL".equals(p)) {
            int s = (semestre != null && semestre == 2) ? 2 : 1;
            return s == 1
                    ? new LocalDate[]{LocalDate.of(ano, 1, 1), LocalDate.of(ano, 6, 30)}
                    : new LocalDate[]{LocalDate.of(ano, 7, 1), LocalDate.of(ano, 12, 31)};
        }
        int m = (mes != null && mes >= 1 && mes <= 12) ? mes : LocalDate.now().getMonthValue();
        YearMonth ym = YearMonth.of(ano, m);
        return new LocalDate[]{ym.atDay(1), ym.atEndOfMonth()};
    }

    public record CursoResumo(String rotulo, int quantidade, int percentual, int comPei, int percentualPei) {}
    public record MotivoBuscaResumo(String motivo, int quantidade, int percentual) {}
    public record EstudanteLinha(String nome, String matricula, String curso, String periodoLetivo, boolean possuiPei) {}
    public record AtendimentoLinha(String data, String estudante, String profissional, String modalidade, String status) {}
    public record FichaAtendimentoItem(String codigo, String titulo, String data, String estudante, String profissional,
                                       String modalidade, String tipo, String objetivo, String atividades,
                                       String observacoes, String encaminhamentos, String proximoRetorno) {}
    public record DocumentoResumo(String tipo, int noPeriodo, int totalGeral, int percentualPeriodo) {}
    public record PendenciaItem(String categoria, String estudante, String detalhe) {}

    private record DadosConsolidados(
            String tituloRelatorio,
            String intervaloFormatado,
            String dataEmissao,
            String dataExtenso,
            String geradoPor,
            boolean anonimizado,
            String parecerAnalitico1,
            String parecerAnalitico2,
            String notaInterpretativaKpis,
            String analiseCursosTexto,
            String analiseMotivosTexto,
            String analiseDocumentosTexto,
            String analiseAtendimentosTexto,
            String consideracoesFinaisTexto,
            int totalEstudantesAtivos,
            int novosEstudantesPeriodo,
            int estudantesComPeiCount,
            int taxaCoberturaPei,
            int totalAtendimentosPeriodo,
            String mediaAtendimentosPorAluno,
            int atendimentosRealizados,
            int atendimentosAgendados,
            int atendimentosCancelados,
            int taxaComparecimento,
            int taxaRetorno,
            int totalDocumentosPeriodo,
            int totalDocumentosGeral,
            List<CursoResumo> distribuicaoCursos,
            List<MotivoBuscaResumo> distribuicaoMotivos,
            List<EstudanteLinha> listaEstudantes,
            List<AtendimentoLinha> listaAtendimentos,
            List<FichaAtendimentoItem> fichasAtendimentos,
            List<DocumentoResumo> resumoDocumentos,
            List<PendenciaItem> listaPendencias
    ) {}
}
