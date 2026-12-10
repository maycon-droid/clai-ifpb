package br.ifpb.edu.clai.model;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "disciplinas")
public class Disciplina {

    @Id
    private String id;

    @Indexed(unique = true)
    private String nome;

    private String cursoRelacionado;

    private String criadoPor;

    private LocalDateTime criadoEm;

    public Disciplina(String nome, String cursoRelacionado, String criadoPor) {
        this.nome = nome;
        this.cursoRelacionado = cursoRelacionado;
        this.criadoPor = criadoPor;
        this.criadoEm = LocalDateTime.now();
    }
}
