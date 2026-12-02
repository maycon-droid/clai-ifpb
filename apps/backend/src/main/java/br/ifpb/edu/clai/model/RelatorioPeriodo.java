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
    private String periodicidade;
    private int ano;
    private Integer mes;
    private Integer semestre;
    private boolean anonimizado;
    private String formatoInicial;
    private String geradoPor;
    private LocalDateTime dataGeracao;

    public String getDataFormatada() {
        return dataGeracao == null ? "" : dataGeracao.format(DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm"));
    }
}
