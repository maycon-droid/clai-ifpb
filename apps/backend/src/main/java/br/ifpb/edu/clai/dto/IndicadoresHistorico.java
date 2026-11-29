package br.ifpb.edu.clai.dto;

import java.time.LocalDate;
import java.util.Map;

public record IndicadoresHistorico(
        int totalEventos,
        Map<String, Long> contagemPorTipo,
        long responsaveisUnicos,
        LocalDate primeiroRegistro,
        LocalDate ultimoRegistro,
        long diasDeAcompanhamento,
        boolean possuiPei,
        boolean possuiPlanoAcao,
        boolean possuiRelatorioAtendimento,
        boolean possuiRelatorioObservacao
) {}