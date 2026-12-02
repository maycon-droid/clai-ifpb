package br.ifpb.edu.clai.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;

import lombok.*;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.validator.constraints.br.CPF;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "alunos")
public class Aluno {

    @Id
    private String id;

    @NotBlank(message = "O  nome do aluno é obrigatório")
    private String nome;

    @NotBlank(message = "O CPF do aluno é obrigatório")
    @Pattern(
    regexp = "[0-9]{11}",
    message = "O CPF deve conter exatamente 11 dígitos"
    )
    @CPF(message = "O CPF informado é inválido")
    private String cpf;

    @NotNull(message = "A matrícula do aluno é obrigatória")
    @Valid
    private DadosMatricula matricula;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Past(message = "A data de nascimento deve ser anterior à data atual")
    private LocalDate dataNascimento;

    @Valid
    @NotNull
    private Contato contatoAluno;

    @Valid
    @NotNull
    private DadosResponsavel dadosResponsavel;

    private String motivoBuscaClai;
    private String profissionalReferencia;
    private String profissionalReferenciaId;
    private List<String> profissionaisVinculadosIds = new ArrayList<>();

    private String statusAcompanhamento = "EM_ACOMPANHAMENTO";
    private String motivoEncerramento;
    private String parecerEncerramento;
    private LocalDate dataEncerramento;
    private String responsavelEncerramento;

    public boolean isEncerrado() {
        return "ENCERRADO".equalsIgnoreCase(statusAcompanhamento);
    }


    //classes auxiliares
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DadosMatricula {

        @Indexed(unique = true)
        @NotBlank(message = "A matrícula do aluno é obrigatória")
        private String numeroMatricula; // renomeado pra evitar erro com AlunoRepository

        private String curso;


        @NotBlank(message = "O período de ingresso do aluno é obrigatório")
        private String periodoIngresso;

        @NotBlank(message = "O período letivo do aluno é obrigatório")
        private String periodoLetivo;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Contato {

    @NotBlank(message = "O telefone é obrigatório")
    @Pattern(
        regexp = "\\d{10,11}",
        message = "O telefone deve conter 10 ou 11 dígitos, incluindo o DDD"
    )
    private String telefone;

        @Email(message = "O email deve ser válido")
        @Pattern(
            regexp = "^$|^[^@\\s]+@[^@.\\s]+(\\.[^@.\\s]+)+$",
            message = "O email deve possuir um domínio válido, como aluno@email.com"
        )
        private String email;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DadosResponsavel {

        @NotBlank(message = "O nome do responsável é obrigatório")
        private String nome;

        @NotBlank(message = "O parentesco é obrigatório")
        private String parentesco;

        @Valid
        @NotNull(message = "O contato do responsável é obrigatório")
        private Contato contatoDoResponsavel;
    }


    public String getProfissionalReferenciaId() { return profissionalReferenciaId; }
    public void setProfissionalReferenciaId(String id) { this.profissionalReferenciaId = id; }
    public List<String> getProfissionaisVinculadosIds() {
        if (profissionaisVinculadosIds == null) profissionaisVinculadosIds = new ArrayList<>();
        return profissionaisVinculadosIds;
    }
    public void setProfissionaisVinculadosIds(List<String> ids) {
        this.profissionaisVinculadosIds = ids != null ? new ArrayList<>(ids) : new ArrayList<>();
    }
    public void vincularProfissional(String usuarioId, boolean comoReferencia) {
        if (usuarioId == null || usuarioId.isBlank()) return;
        if (comoReferencia || profissionalReferenciaId == null || profissionalReferenciaId.isBlank()) profissionalReferenciaId = usuarioId;
        if (!getProfissionaisVinculadosIds().contains(usuarioId)) getProfissionaisVinculadosIds().add(usuarioId);
    }
    public void desvincularProfissional(String usuarioId) {
        if (usuarioId == null || usuarioId.isBlank()) return;
        getProfissionaisVinculadosIds().remove(usuarioId);
        if (usuarioId.equals(profissionalReferenciaId)) {
            profissionalReferenciaId = getProfissionaisVinculadosIds().isEmpty() ? null : getProfissionaisVinculadosIds().get(0);
        }
    }
}
