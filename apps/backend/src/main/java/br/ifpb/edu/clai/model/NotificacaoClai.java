package br.ifpb.edu.clai.model;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "notificacoes_clai")
public class NotificacaoClai {

    @Id
    private String id;

    private String tipo; // PEA_ENVIADO, OBSERVACAO_DOCENTE, SINALIZACAO_ALUNO, PARECER_COORDENACAO
    private String titulo;
    private String mensagem;
    private String autorNome;
    private String autorPapel;
    private String alunoId;
    private String alunoNome;
    private String linkDestino;
    private boolean lida;
    private boolean concluida;
    private String destinatarioNome;
    private LocalDateTime dataHora;

    public NotificacaoClai(String tipo, String titulo, String mensagem, String autorNome, String autorPapel,
                           String alunoId, String alunoNome, String linkDestino) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.autorNome = autorNome;
        this.autorPapel = autorPapel;
        this.alunoId = alunoId;
        this.alunoNome = alunoNome;
        this.linkDestino = linkDestino;
        this.lida = false;
        this.dataHora = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
    }
}
