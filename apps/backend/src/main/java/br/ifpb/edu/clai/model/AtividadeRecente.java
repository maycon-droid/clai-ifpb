package br.ifpb.edu.clai.model;

import java.time.LocalDateTime;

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
@Document(collection = "atividades_recentes")
public class AtividadeRecente {

    @Id
    private String id;

    private String titulo;
    private String descricao;
    private String tipo;
    private String icone;
    private String link;
    private LocalDateTime dataHora;
}
