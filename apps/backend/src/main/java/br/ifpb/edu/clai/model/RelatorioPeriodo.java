package br.ifpb.edu.clai.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "relatorios_periodo")
public class RelatorioPeriodo {

    @Id
    private String id;
    private String titulo;
    private String periodicidade; // MENSAL, SEMESTRAL, ANUAL
    private int ano;
    private Integer mes;
    private Integer semestre;
    private boolean anonimizado;
    private String formatoInicial;
    private String geradoPor;
    private LocalDateTime dataGeracao;

    // Textos analíticos editados/validados pela equipe na emissão
    private String resumoContexto;
    private String acoesInstitucionais;
    private String articulacaoInstitucional;
    private String avaliacaoResultados;
    private String desafiosLimitacoes;
    private String planejamentoProximo;
    private String consideracoesFinais;

    public RelatorioPeriodo(String id, String titulo, String periodicidade, int ano, Integer mes,
                            Integer semestre, boolean anonimizado, String formatoInicial,
                            String geradoPor, LocalDateTime dataGeracao) {
        this.id = id;
        this.titulo = titulo;
        this.periodicidade = periodicidade;
        this.ano = ano;
        this.mes = mes;
        this.semestre = semestre;
        this.anonimizado = anonimizado;
        this.formatoInicial = formatoInicial;
        this.geradoPor = geradoPor;
        this.dataGeracao = dataGeracao;
    }

    public String getDataFormatada() {
        return dataGeracao == null ? "" : dataGeracao.format(DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm"));
    }

    public String getFocoInstitucional() {
        if ("SEMESTRAL".equalsIgnoreCase(periodicidade)) return "Analítico · Avaliação de Resultados";
        if ("ANUAL".equalsIgnoreCase(periodicidade)) return "Estratégico · Gestão e Prestação de Contas";
        return "Operacional · Monitoramento de Atividades";
    }
}
