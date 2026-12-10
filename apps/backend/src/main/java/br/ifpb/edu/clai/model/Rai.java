package br.ifpb.edu.clai.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "rais")
public class Rai {

    @Id
    private String id;

    @NotBlank(message = "O PEA vinculado é obrigatório")
    private String peaId;

    private String estadoColaboracao = "AGUARDANDO_DOCENTE";

    @Size(max = 120)
    private String periodoAvaliado;

    @Size(max = 20)
    private List<String> relacionamento;

    @Size(max = 500)
    private String outrosRelacionamento;

    @Size(max = 5000)
    private String comentarioRelacionamento;

    @Size(max = 20)
    private List<String> habilidadesCognitivas;

    @Size(max = 500)
    private String outrasHabilidadesCognitivas;

    @Size(max = 5000)
    private String comentarioHabilidadesCognitivas;

    @Size(max = 20)
    private List<String> habilidadesSocioemocionais;

    @Size(max = 500)
    private String outrasHabilidadesSocioemocionais;

    @Size(max = 5000)
    private String comentarioHabilidadesSocioemocionais;

    @Size(max = 5000)
    private String avancosGerais;

    @Size(max = 5000)
    private String dificuldadesAprendizagem;

    private String situacaoFatoresExternos;

    @Size(max = 5000)
    private String fatoresExternos;

    @Valid
    @Size(max = 7, message = "O relatório permite até sete habilidades desenvolvidas")
    private List<HabilidadeDesenvolvida> habilidadesDesenvolvidas;

    @Size(max = 10000)
    private String parecer;

    @Size(max = 10000)
    private String consideracoesInstitucionaisClai;

    @Size(max = 1000)
    private String motivoDevolucaoAjustes;

    @PastOrPresent(message = "A data de elaboração não pode ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataElaboracao;

    @Size(max = 255)
    private String assinaturaDocente;

    private String conferidoPorClai;
    private LocalDate dataConferenciaClai;

    private List<String> historicoAlteracoes = new ArrayList<>();

    public String getEstadoRotulo() {
        if (estadoColaboracao == null) return "Aguardando docente";
        return switch (estadoColaboracao) {
            case "RASCUNHO" -> "Rascunho (CLAI)";
            case "AGUARDANDO_DOCENTE" -> "Aguardando docente";
            case "AGUARDANDO_CLAI" -> "Aguardando complementação CLAI";
            case "AGUARDANDO_REVISAO_DOCENTE" -> "Aguardando revisão e assinatura docente";
            case "CONCLUIDO" -> "Concluído";
            case "DEVOLVIDO_AJUSTES" -> "Devolvido para ajustes";
            default -> estadoColaboracao;
        };
    }

    public void registrarAuditoria(String autor, String acao) {
        if (historicoAlteracoes == null) historicoAlteracoes = new ArrayList<>();
        String carimbo = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"))
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        historicoAlteracoes.add(carimbo + " — " + autor + ": " + acao);
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class HabilidadeDesenvolvida {

        @NotBlank(message = "A habilidade desenvolvida é obrigatória")
        @Size(max = 1000)
        private String habilidade;

        @NotBlank(message = "O nível de aprendizado é obrigatório")
        @Pattern(
            regexp = "Satisfatório|Bom|Ótimo|Não desenvolvido|Em desenvolvimento|Desenvolvido",
            message = "Selecione um nível de aprendizado válido"
        )
        private String nivelAprendizado;

        @Size(max = 5000)
        private String observacoes;
    }
}
