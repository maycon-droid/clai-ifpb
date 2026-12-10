package br.ifpb.edu.clai.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "usuarios")
public class Usuario {

    @Id
    private String id;

    @NotBlank
    private String nome;

    @Indexed(unique = true)
    @NotBlank
    private String login;

    @JsonIgnore
    @NotBlank
    private String senhaHash;

    @NotNull
    private PerfilUsuario perfil;

    private boolean ativo;

    private String cargo;

    private String tipoVinculo;

    private String matriculaSiape;

    private String telefone;

    private String statusPresenca;

    private String statusAprovacao;
    private String motivoIndeferimento;
    private String cpfAluno;
    private String dataNascimentoAluno;
    private String cursoAluno;
    private String periodoIngressoAluno;
    private String periodoLetivoAluno;
    private String nomeResponsavelAluno;
    private String parentescoResponsavelAluno;
    private String telefoneResponsavelAluno;
    private String emailResponsavelAluno;
    private String motivoBuscaClai;

    private List<String> disciplinas = new ArrayList<>();
    private List<String> cursosLecionados = new ArrayList<>();
    private String cursoCoordenado;
    private LocalDateTime ultimoAcesso;
}