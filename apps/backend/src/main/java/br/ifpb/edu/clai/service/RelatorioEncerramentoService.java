package br.ifpb.edu.clai.service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import br.ifpb.edu.clai.exception.AlunoNaoEncontradoException;
import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;

@Service
public class RelatorioEncerramentoService {

    private final AlunoRepository alunoRepository;
    private final EstudoDeCasoRepository estudoDeCasoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final RaiRepository raiRepository;
    private final PlanoAcaoRepository planoAcaoRepository;
    private final RelatorioAtendimentoRepository relatorioAtendimentoRepository;
    private final RelatorioObservacaoRepository relatorioObservacaoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final TemplateEngine templateEngine;

    public RelatorioEncerramentoService(
            AlunoRepository alunoRepository,
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            RaiRepository raiRepository,
            PlanoAcaoRepository planoAcaoRepository,
            RelatorioAtendimentoRepository relatorioAtendimentoRepository,
            RelatorioObservacaoRepository relatorioObservacaoRepository,
            AgendamentoRepository agendamentoRepository,
            TemplateEngine templateEngine) {
        this.alunoRepository = alunoRepository;
        this.estudoDeCasoRepository = estudoDeCasoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.planoAcaoRepository = planoAcaoRepository;
        this.relatorioAtendimentoRepository = relatorioAtendimentoRepository;
        this.relatorioObservacaoRepository = relatorioObservacaoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.templateEngine = templateEngine;
    }

    public byte[] gerarPdfEncerramento(String alunoId) {
        Aluno aluno = alunoRepository.findById(alunoId)
                .orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado: " + alunoId));

        List<EstudoDeCaso> estudos = estudoDeCasoRepository.findAll().stream().filter(e -> alunoId.equals(e.getAlunoId())).toList();
        List<Pei> peis = peiRepository.findAll().stream().filter(p -> alunoId.equals(p.getAlunoId())).toList();
        List<String> peiIds = peis.stream().map(Pei::getId).toList();
        List<Pea> peas = peaRepository.findAll().stream().filter(p -> p.getPeiId() != null && peiIds.contains(p.getPeiId())).toList();
        List<String> peaIds = peas.stream().map(Pea::getId).toList();
        List<Rai> rais = raiRepository.findAll().stream().filter(r -> r.getPeaId() != null && peaIds.contains(r.getPeaId())).toList();
        List<PlanoAcao> planos = planoAcaoRepository.findAll().stream().filter(p -> alunoId.equals(p.getAlunoId())).toList();
        List<RelatorioAtendimento> atendimentos = relatorioAtendimentoRepository.findAll().stream()
                .filter(r -> alunoId.equals(r.getAlunoId()))
                .sorted(Comparator.comparing(RelatorioAtendimento::getDataAtendimento, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<RelatorioObservacao> observacoes = relatorioObservacaoRepository.findAll().stream()
                .filter(o -> alunoId.equals(o.getAlunoId()))
                .sorted(Comparator.comparing(RelatorioObservacao::getDataObservacao, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<Agendamento> agendamentos = agendamentoRepository.findAll().stream().filter(a -> alunoId.equals(a.getAlunoId())).toList();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fmtExtenso = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"));
        LocalDate dataEnc = aluno.getDataEncerramento() != null ? aluno.getDataEncerramento() : LocalDate.now();

        List<LocalDate> datasMarco = new ArrayList<>();
        estudos.forEach(e -> { if (e.getDatasAtendimentoAnamnese() != null) datasMarco.addAll(e.getDatasAtendimentoAnamnese()); });
        atendimentos.forEach(a -> { if (a.getDataAtendimento() != null) datasMarco.add(a.getDataAtendimento()); });
        observacoes.forEach(o -> { if (o.getDataObservacao() != null) datasMarco.add(o.getDataObservacao()); });
        peas.forEach(p -> { if (p.getDataElaboracao() != null) datasMarco.add(p.getDataElaboracao()); });
        LocalDate dataInicio = datasMarco.stream().filter(Objects::nonNull).min(LocalDate::compareTo).orElse(dataEnc);
        long diasAcompanhamento = Math.max(1, ChronoUnit.DAYS.between(dataInicio, dataEnc));

        int totalInstrumentos = estudos.size() + peis.size() + peas.size() + rais.size() + planos.size() + atendimentos.size() + observacoes.size();
        long raisConcluidos = rais.stream().filter(r -> "CONCLUIDO".equalsIgnoreCase(r.getEstadoColaboracao())).count();

        EstudoDeCaso ecPrincipal = estudos.isEmpty() ? null : estudos.get(estudos.size() - 1);
        Pei peiPrincipal = peis.isEmpty() ? null : peis.get(peis.size() - 1);

        String origemDemanda = "Acolhimento Institucional Espontâneo / Rede Interna CLAI";
        String motivoInicial = valorOu(aluno.getMotivoBuscaClai(), "Demanda de suporte educacional especializado, identificação de barreiras pedagógicas e promoção de acessibilidade curricular.");
        String sinteseDemandas = "";
        String sinteseEstudoCaso = "";
        String perfilAprendizagemTexto = "";
        if (ecPrincipal != null) {
            if (ecPrincipal.getEncaminhamento() != null) {
                var enc = ecPrincipal.getEncaminhamento();
                if (enc.getOrigemEncaminhamento() != null && !enc.getOrigemEncaminhamento().isBlank()) origemDemanda = enc.getOrigemEncaminhamento();
                if (enc.getMotivoPrincipal() != null && !enc.getMotivoPrincipal().isBlank()) motivoInicial = enc.getMotivoPrincipal();
                List<String> partes = new ArrayList<>();
                if (enc.getDemandaEstudante() != null && !enc.getDemandaEstudante().isBlank()) partes.add("Perspectiva do Estudante: " + enc.getDemandaEstudante().trim());
                if (enc.getDemandaFamilia() != null && !enc.getDemandaFamilia().isBlank()) partes.add("Perspectiva Familiar: " + enc.getDemandaFamilia().trim());
                if (enc.getDemandaEquipeEscolar() != null && !enc.getDemandaEquipeEscolar().isBlank()) partes.add("Perspectiva da Equipe Escolar: " + enc.getDemandaEquipeEscolar().trim());
                sinteseDemandas = String.join(" · ", partes);
            }
            if (ecPrincipal.getSintesePsicopedagogica() != null) {
                var sp = ecPrincipal.getSintesePsicopedagogica();
                List<String> itensSp = new ArrayList<>();
                if (sp.getNecessidadesEspecificas() != null && !sp.getNecessidadesEspecificas().isBlank()) itensSp.add("Necessidades Específicas: " + sp.getNecessidadesEspecificas().trim());
                if (sp.getPotencialidadesCondicoesFacilitadoras() != null && !sp.getPotencialidadesCondicoesFacilitadoras().isBlank()) itensSp.add("Potencialidades e Facilitadores: " + sp.getPotencialidadesCondicoesFacilitadoras().trim());
                if (sp.getDificuldadesBarreirasEducacionais() != null && !sp.getDificuldadesBarreirasEducacionais().isBlank()) itensSp.add("Barreiras Educacionais: " + sp.getDificuldadesBarreirasEducacionais().trim());
                if (sp.getAvancosObjetivosAlcancados() != null && !sp.getAvancosObjetivosAlcancados().isBlank()) itensSp.add("Avanços Alcançados: " + sp.getAvancosObjetivosAlcancados().trim());
                if (sp.getPrincipaisDemandas() != null && !sp.getPrincipaisDemandas().isBlank()) itensSp.add("Principais Demandas: " + sp.getPrincipaisDemandas().trim());
                sinteseEstudoCaso = String.join(" | ", itensSp);
            }
            if (ecPrincipal.getPerfilAprendizagem() != null) {
                var pa = ecPrincipal.getPerfilAprendizagem();
                List<String> itensPa = new ArrayList<>();
                if (pa.getEstrategiasFavoraveisAprendizagem() != null && !pa.getEstrategiasFavoraveisAprendizagem().isBlank()) itensPa.add("Estratégias Favoráveis: " + pa.getEstrategiasFavoraveisAprendizagem().trim());
                if (pa.getSituacoesQueDificultamAprendizagem() != null && !pa.getSituacoesQueDificultamAprendizagem().isBlank()) itensPa.add("Fatores Dificultadores: " + pa.getSituacoesQueDificultamAprendizagem().trim());
                perfilAprendizagemTexto = String.join(" | ", itensPa);
            }
        }

        Map<String, String> peaComponentePorId = new HashMap<>();
        for (Pea p : peas) peaComponentePorId.put(p.getId(), valorOu(p.getComponenteCurricular(), "Componente Curricular"));

        List<RaiResumoLinha> linhasRais = rais.stream().map(r -> {
            String comp = peaComponentePorId.getOrDefault(r.getPeaId(), "Componente Curricular");
            String status = "CONCLUIDO".equalsIgnoreCase(r.getEstadoColaboracao()) ? "Concluído" : "Em análise colaborativa";
            List<String> obsList = new ArrayList<>();
            if (r.getComentarioHabilidadesCognitivas() != null && !r.getComentarioHabilidadesCognitivas().isBlank()) obsList.add("Dimensão Cognitiva: " + r.getComentarioHabilidadesCognitivas().trim());
            if (r.getComentarioHabilidadesSocioemocionais() != null && !r.getComentarioHabilidadesSocioemocionais().isBlank()) obsList.add("Dimensão Socioemocional: " + r.getComentarioHabilidadesSocioemocionais().trim());
            if (r.getComentarioRelacionamento() != null && !r.getComentarioRelacionamento().isBlank()) obsList.add("Interação e Participação: " + r.getComentarioRelacionamento().trim());
            String sintese = obsList.isEmpty() ? "Registro avaliativo consolidado no fluxo colaborativo docente-CLAI." : String.join(" | ", obsList);
            return new RaiResumoLinha(comp, valorOu(r.getPeriodoAvaliado(), "Período Letivo"), status, sintese);
        }).toList();

        String analiseDemanda = String.format(
            "O ingresso de %s no serviço de Atendimento Educacional Especializado (AEE) da Coordenação Local de Acessibilidade e Inclusão (CLAI) formalizou-se via %s, tendo como demanda nuclear: %s. Em consonância com a Lei Brasileira de Inclusão (Lei nº 13.146/2015) e com a Política Nacional de Educação Especial na Perspectiva da Educação Inclusiva, a equipe multiprofissional conduziu escuta diagnóstica multidimensional centrada na identificação de barreiras pedagógicas, comunicacionais e atitudinais, estabelecendo metas de acessibilidade voltadas à equidade de oportunidades no IFPB Campus Cajazeiras.",
            aluno.getNome(), origemDemanda, motivoInicial);

        String analiseTrajetoria = String.format(
            "Ao longo de %d dia(s) de acompanhamento longitudinal (%s a %s), o percurso formativo do discente foi sistematizado por meio de %d instrumento(s) técnico-pedagógico(s) interdependentes. O prontuário consolida %d Estudo(s) de Caso para caracterização biopsicossocial e funcional, %d Plano(s) Educacional(is) Individualizado(s) (PEI), %d Plano(s) de Ensino Adaptado(s) (PEA) construídos colaborativamente com docentes e %d Relatório(s) de Acompanhamento Individual (RAI) (%d concluído(s)). Somam-se a esse arcabouço %d atendimento(s) técnico(s) individualizado(s) e %d registro(s) de observação em ambiente escolar, evidenciando rastreabilidade metodológica e monitoramento contínuo do desenvolvimento acadêmico.",
            diasAcompanhamento, dataInicio.format(fmt), dataEnc.format(fmt),
            totalInstrumentos, estudos.size(), peis.size(), peas.size(), rais.size(), raisConcluidos,
            atendimentos.size(), observacoes.size());

        String analisePerfilPei = peiPrincipal == null
            ? "Embora não haja Plano Educacional Individualizado (PEI) autônomo vinculado ao prontuário, o perfil de aprendizagem e as diretrizes de acessibilidade foram norteados pelo Estudo de Caso e pelas orientações técnicas registradas nos atendimentos."
            : "A sistematização do Plano Educacional Individualizado (PEI) permitiu articular as potencialidades cognitivas e socioemocionais do estudante às adaptações razoáveis necessárias no cotidiano acadêmico, orientando o corpo docente quanto às estratégias de mediação didática, recursos de acessibilidade e flexibilização de instrumentos avaliativos conforme os princípios do Desenho Universal para a Aprendizagem (DUA).";

        String analiseCurricular = peas.isEmpty()
            ? "Durante a vigência do acompanhamento, as intervenções concentraram-se nas escutas técnico-pedagógicas, mediação familiar e articulação preventiva junto à coordenação de curso e docentes, sem necessidade de formalização de PEAs específicos por disciplina."
            : String.format(
                "A materialização da acessibilidade curricular abrangeu %d componente(s) curricular(es) (%s), mediante pactuação interdisciplinar entre a equipe técnica da CLAI e os docentes titulares. As adaptações metodológicas e avaliativas foram monitoradas por meio de %d Relatório(s) de Acompanhamento Individual (RAI), permitindo aferir a evolução cognitiva, a participação em sala de aula e a eficácia das estratégias pedagógicas implementadas.",
                peas.size(),
                peas.stream().map(p -> valorOu(p.getComponenteCurricular(), "Disciplina")).distinct().collect(Collectors.joining(", ")),
                rais.size());

        String analiseIntervencoes = (atendimentos.isEmpty() && observacoes.isEmpty())
            ? "O acompanhamento registrou-se prioritariamente por meio dos instrumentos de planejamento curricular e articulação colegiada, mantendo-se canal aberto de suporte ao estudante e familiares."
            : String.format(
                "No eixo de intervenção direta, totalizaram-se %d atendimento(s) técnico(s) individualizado(s) e %d observação(ões) sistemática(s) em contexto escolar. Essas ações possibilitaram acompanhar a rotina acadêmica em tempo real, mediar demandas socioemocionais, orientar estratégias de organização de estudos e alinhar condutas pedagógicas entre família, discente e equipe docente.",
                atendimentos.size(), observacoes.size());

        String motivoEnc = valorOu(aluno.getMotivoEncerramento(), "Alcance dos objetivos pedagógicos e autonomia");
        String recomendacoesPos = motivoEnc.toLowerCase(Locale.ROOT).contains("alcance") || motivoEnc.toLowerCase(Locale.ROOT).contains("conclus")
            ? "Diante da consolidação da autonomia acadêmica e do cumprimento satisfatório das metas pactuadas no plano de acompanhamento, recomenda-se a manutenção das boas práticas de acessibilidade comunicacional e metodológica pelos colegiados de curso. O prontuário eletrônico permanece preservado sob guarda técnica da CLAI, assegurando-se ao estudante, familiares ou docentes o direito de solicitar reabertura imediata do acompanhamento caso novas barreiras educacionais surjam ao longo do itinerário formativo."
            : "Formaliza-se o encerramento técnico e o arquivamento do prontuário em modo somente leitura, resguardando integralmente a memória institucional das intervenções executadas no IFPB Campus Cajazeiras. Mediante requerimento formal do estudante, responsáveis legais ou instituição educacional de destino, a CLAI poderá emitir certidão ou parecer pedagógico de transferência fundamentado nos registros consolidados neste dossiê.";

        Context ctx = new Context(Locale.forLanguageTag("pt-BR"));
        ctx.setVariable("aluno", aluno);
        ctx.setVariable("dataInicioFmt", dataInicio.format(fmt));
        ctx.setVariable("dataEncerramentoFmt", dataEnc.format(fmt));
        ctx.setVariable("dataExtenso", dataEnc.format(fmtExtenso));
        ctx.setVariable("diasAcompanhamento", diasAcompanhamento);
        ctx.setVariable("totalInstrumentos", totalInstrumentos);
        ctx.setVariable("qtdEstudos", estudos.size());
        ctx.setVariable("qtdPeis", peis.size());
        ctx.setVariable("qtdPeas", peas.size());
        ctx.setVariable("qtdRais", rais.size());
        ctx.setVariable("raisConcluidos", raisConcluidos);
        ctx.setVariable("qtdPlanos", planos.size());
        ctx.setVariable("qtdAtendimentos", atendimentos.size());
        ctx.setVariable("qtdObservacoes", observacoes.size());
        ctx.setVariable("qtdAgendamentos", agendamentos.size());
        ctx.setVariable("origemDemanda", origemDemanda);
        ctx.setVariable("motivoInicial", motivoInicial);
        ctx.setVariable("sinteseDemandas", sinteseDemandas);
        ctx.setVariable("sinteseEstudoCaso", sinteseEstudoCaso);
        ctx.setVariable("perfilAprendizagemTexto", perfilAprendizagemTexto);
        ctx.setVariable("peiPrincipal", peiPrincipal);
        ctx.setVariable("peas", peas);
        ctx.setVariable("linhasRais", linhasRais);
        ctx.setVariable("atendimentos", atendimentos);
        ctx.setVariable("observacoes", observacoes);
        ctx.setVariable("analiseDemanda", analiseDemanda);
        ctx.setVariable("analiseTrajetoria", analiseTrajetoria);
        ctx.setVariable("analisePerfilPei", analisePerfilPei);
        ctx.setVariable("analiseCurricular", analiseCurricular);
        ctx.setVariable("analiseIntervencoes", analiseIntervencoes);
        ctx.setVariable("recomendacoesPos", recomendacoesPos);

        String html = templateEngine.process("relatorio-encerramento-pdf", ctx);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar PDF de encerramento: " + e.getMessage(), e);
        }
    }

    private String valorOu(String val, String padrao) {
        return (val == null || val.isBlank()) ? padrao : val.trim();
    }

    public record RaiResumoLinha(String componente, String periodo, String status, String sintese) {}
}
