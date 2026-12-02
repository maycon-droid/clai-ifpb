package br.ifpb.edu.clai.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import br.ifpb.edu.clai.dto.EventoHistorico;
import br.ifpb.edu.clai.dto.IndicadoresHistorico;
import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.EstudoDeCaso;
import br.ifpb.edu.clai.exception.AlunoNaoEncontradoException;

//1
@Service
public class HistoricoAlunoService {
    private final EstudoDeCasoService estudoDeCasoService;
    private final RelatorioAtendimentoService relatorioAtendimentoService;
    private final AlunoService alunoService;
    private final PeiService peiService;
    private final PlanoAcaoService planoAcaoService;
    private final RelatorioObservacaoService relatorioObservacaoService;
    private final PeaService peaService;
    private final RaiService raiService;

    public HistoricoAlunoService(EstudoDeCasoService estudoDeCasoService,
            RelatorioAtendimentoService relatorioAtendimentoService,
            AlunoService alunoService,
            PeiService peiService,
            PlanoAcaoService planoAcaoService,
            RelatorioObservacaoService relatorioObservacaoService,
            PeaService peaService,
            RaiService raiService) {
        this.estudoDeCasoService = estudoDeCasoService;
        this.relatorioAtendimentoService = relatorioAtendimentoService;
        this.planoAcaoService = planoAcaoService;
        this.alunoService = alunoService;
        this.peiService = peiService;
        this.relatorioObservacaoService = relatorioObservacaoService;
        this.peaService = peaService;
        this.raiService = raiService;
    }

    public List<EventoHistorico> buscarHistoricoAluno(String alunoId) {
        List<EventoHistorico> historico = new ArrayList<>();

        alunoService.buscarPorId(alunoId)
                .orElseThrow(() -> new AlunoNaoEncontradoException("Aluno não encontrado"));

        var estudosDeCaso = estudoDeCasoService.listarPorAluno(alunoId);
        for (EstudoDeCaso estudo : estudosDeCaso) {
            if (estudo.getDatasAtendimentoAnamnese() != null) {
                estudo.getDatasAtendimentoAnamnese().forEach(data -> {
                    EventoHistorico evento = new EventoHistorico();
                    evento.setData(data);
                    evento.setTipo("estudos-de-caso");
                    evento.setTitulo("Atendimento de Anamnese");
                    var encaminhamento = estudo.getEncaminhamento();
                    evento.setDescricao(encaminhamento != null
                            && encaminhamento.getMotivoPrincipal() != null
                            ? encaminhamento.getMotivoPrincipal()
                            : "Atendimento de anamnese sem descrição definida.");
                    evento.setOrigemId(estudo.getId());
                    evento.setResponsavel(estudo.getProfissionalResponsavel());
                    historico.add(evento);
                });
            }
        }

        var relatorios = relatorioAtendimentoService.listarPorAluno(alunoId);
        for (var relatorio : relatorios) {
            if (relatorio.getAlunoId() == null || !relatorio.getAlunoId().equals(alunoId)) {
                continue;
            }
            EventoHistorico evento = new EventoHistorico();
            evento.setData(relatorio.getDataAtendimento());
            evento.setTipo("relatorios-atendimento");
            evento.setTitulo("Relatório de Atendimento");
            evento.setDescricao(relatorio.getObjetivo() != null ? relatorio.getObjetivo()
                    : "Relatório de atendimento sem objetivo definido.");
            evento.setOrigemId(relatorio.getId());
            evento.setResponsavel(relatorio.getProfissionalResponsavel());
            historico.add(evento);
        }

        var peis = peiService.listarPorAluno(alunoId);
        for (var pei : peis) {
            EventoHistorico evento = new EventoHistorico();
            evento.setData(pei.getDadosAcademicos().getDataElaboracao());
            evento.setTipo("peis");
            evento.setTitulo("Plano Educacional Individualizado (PEI)");
            evento.setDescricao("Plano Educacional Individualizado.");
            evento.setOrigemId(pei.getId());
            evento.setResponsavel(pei.getDadosAcademicos().getProfissionalResponsavel());
            historico.add(evento);
        }

        var planosAcao = planoAcaoService.listarPorAluno(alunoId);
        for (var planoAcao : planosAcao) {
            EventoHistorico evento = new EventoHistorico();
            evento.setData(planoAcao.getDataElaboracao());
            evento.setTipo("planos-acao");
            evento.setTitulo("Plano de Ação");
            evento.setDescricao("Plano de Ação para acompanhamento do aluno.");
            evento.setOrigemId(planoAcao.getId());
            evento.setResponsavel(planoAcao.getProfissionalResponsavel());
            historico.add(evento);
        }

        var relatoriosObservacao = relatorioObservacaoService.listarPorAluno(alunoId);
        for (var relatorioObservacao : relatoriosObservacao) {
            EventoHistorico evento = new EventoHistorico();
            evento.setData(relatorioObservacao.getDataObservacao());
            evento.setTipo("relatorios-observacao");
            evento.setTitulo("Relatório de Observação");
            evento.setDescricao("Relatório de observação do aluno.");
            evento.setOrigemId(relatorioObservacao.getId());
            evento.setResponsavel(relatorioObservacao.getAssistente());
            historico.add(evento);
        }

        var peas = peaService.listarPorAluno(alunoId);
        for (var pea : peas) {
            EventoHistorico evento = new EventoHistorico();
            evento.setData(pea.getDataElaboracao());
            evento.setTipo("peas");
            evento.setTitulo("Plano Educacional Adaptado (PEA)");
            evento.setDescricao(pea.getObjetivoGeral() != null ? pea.getObjetivoGeral()
                    : "Plano Educacional Adaptado sem objetivo geral definido.");
            evento.setOrigemId(pea.getId());
            evento.setResponsavel(pea.getDocente());
            historico.add(evento);
        }

        var rais = raiService.listarPorAluno(alunoId);
        for (var rai : rais) {
            EventoHistorico evento = new EventoHistorico();
            evento.setData(rai.getDataElaboracao());
            evento.setTipo("rais");
            evento.setTitulo("Relatório de Acompanhamento Individual (RAI)");
            evento.setDescricao("Relatório de Acompanhamento Individual sem resumo definido.");
            evento.setOrigemId(rai.getId());
            evento.setResponsavel(rai.getAssinaturaDocente());
            historico.add(evento);
        }

        historico.sort(
                Comparator.comparing(
                        EventoHistorico::getData,
                        Comparator.nullsLast(Comparator.reverseOrder())));
        return historico;
    }

    public String buscarNomeAluno(String alunoId) {
        Aluno aluno = alunoService.buscarPorId(alunoId)
                .orElseThrow(() -> new RuntimeException("Aluno não encontrado: " + alunoId));

        return aluno.getNome();
    }

    public String buscarMatriculaAluno(String alunoId) {
        Aluno aluno = alunoService.buscarPorId(alunoId)
                .orElseThrow(() -> new RuntimeException("Aluno não encontrado: " + alunoId));

        return aluno.getMatricula().getNumeroMatricula();
    }

    public IndicadoresHistorico calcularIndicadores(String alunoId) {
        List<EventoHistorico> eventos = buscarHistoricoAluno(alunoId);

        Map<String, Long> contagemPorTipo = eventos.stream()
                .filter(e -> e.getTipo() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        EventoHistorico::getTipo,
                        java.util.stream.Collectors.counting()));

        long responsaveisUnicos = eventos.stream()
                .map(EventoHistorico::getResponsavel)
                .filter(r -> r != null && !r.isBlank())
                .distinct()
                .count();

        List<LocalDate> datasOrdenadas = eventos.stream()
                .map(EventoHistorico::getData)
                .filter(java.util.Objects::nonNull)
                .sorted()
                .toList();

        LocalDate primeiroRegistro = datasOrdenadas.isEmpty() ? null : datasOrdenadas.get(0);
        LocalDate ultimoRegistro = datasOrdenadas.isEmpty()
                ? null
                : datasOrdenadas.get(datasOrdenadas.size() - 1);

        long diasDeAcompanhamento = (primeiroRegistro != null && ultimoRegistro != null)
                ? java.time.temporal.ChronoUnit.DAYS.between(primeiroRegistro, ultimoRegistro)
                : 0L;

        return new IndicadoresHistorico(
                eventos.size(),
                contagemPorTipo,
                responsaveisUnicos,
                primeiroRegistro,
                ultimoRegistro,
                diasDeAcompanhamento,
                contagemPorTipo.getOrDefault("peis", 0L) > 0,
                contagemPorTipo.getOrDefault("planos-acao", 0L) > 0,
                contagemPorTipo.getOrDefault("relatorios-atendimento", 0L) > 0,
                contagemPorTipo.getOrDefault("relatorios-observacao", 0L) > 0);
    }
}
