package br.ifpb.edu.clai.service;

import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.PerfilUsuario;
import br.ifpb.edu.clai.repository.AlunoRepository;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import java.util.List;
import java.util.Optional;

import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AlunoRepository alunoRepository;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AlunoRepository alunoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.alunoRepository = alunoRepository;
    }

    public Usuario cadastrar(
            String nome,
            String login,
            String senha,
            PerfilUsuario perfil) {

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório.");
        }

        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("O login é obrigatório.");
        }

        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("A senha é obrigatória.");
        }

        if (senha.length() < 8) {
             throw new IllegalArgumentException("A senha deve ter pelo menos 8 caracteres." );
        }

        if (perfil == null) {
            throw new IllegalArgumentException("O perfil é obrigatório.");
        }

        String loginNormalizado =
                login.trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByLogin(loginNormalizado)) {
            throw new IllegalArgumentException("Este login já está cadastrado.");
        }

        Usuario usuario = new Usuario();

        usuario.setNome(nome.trim());
        usuario.setLogin(loginNormalizado);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);

        try {
            return usuarioRepository.save(usuario);
        } 
        catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Este login já está cadastrado.", e);
        }
    }
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }

    public Optional<Usuario> buscarPorId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }

        return usuarioRepository.findById(id);
    }

    public Optional<Usuario> buscarPorLogin(String login) {
        if (login == null || login.isBlank()) {
            return Optional.empty();
        }

        String loginNormalizado =
                login.trim().toLowerCase(Locale.ROOT);

        return usuarioRepository.findByLogin(loginNormalizado);
    }

    public Usuario atualizar(
            String id,
            String nome,
            String login,
            PerfilUsuario perfil) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("O identificador do usuário é obrigatório.");
        }

        if (nome == null || nome.isBlank()
                || login == null || login.isBlank()
                || perfil == null) {
            throw new IllegalArgumentException("Nome, login e perfil são obrigatórios.");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));

        String novoLogin = login.trim().toLowerCase(Locale.ROOT);

        if (!novoLogin.equals(usuario.getLogin())
                && usuarioRepository.existsByLogin(novoLogin)) {
            throw new IllegalArgumentException("Este login já está cadastrado.");
        }

        usuario.setNome(nome.trim());
        usuario.setLogin(novoLogin);
        usuario.setPerfil(perfil);

        try {
            return usuarioRepository.save(usuario);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Este login já está cadastrado.", e);
        }
    }

    public Usuario desativar(String id) {
        return alterarStatus(id, false);
    }

    public Usuario reativar(String id) {
        return alterarStatus(id, true);
    }

    public Usuario recusar(String id) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "O identificador do usuário é obrigatório.");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuário não encontrado."));

        usuario.setAtivo(false);
        usuario.setStatusAprovacao("RECUSADO");

        return usuarioRepository.save(usuario);
    }

    private Usuario alterarStatus(String id, boolean ativo) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "O identificador do usuário é obrigatório.");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuário não encontrado."));

        if (usuario.isAtivo() == ativo) {
            return usuario;
        }

        usuario.setAtivo(ativo);
        usuario.setStatusAprovacao(ativo ? "APROVADO" : "RECUSADO");

        return usuarioRepository.save(usuario);
    }

    public Usuario alterarSenha(String id, String novaSenha) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "O identificador do usuário é obrigatório.");
        }

        if (novaSenha == null || novaSenha.isBlank()
                || novaSenha.length() < 8) {
            throw new IllegalArgumentException(
                    "A nova senha deve ter pelo menos 8 caracteres.");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuário não encontrado."));

        usuario.setSenhaHash(
                passwordEncoder.encode(novaSenha)
        );

        return usuarioRepository.save(usuario);
    }

    public Usuario solicitarAcesso(
            String nome,
            String email,
            String senha,
            String cargo,
            String matriculaSiape) {

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome completo é obrigatório.");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 8 caracteres.");
        }
        if (matriculaSiape == null || matriculaSiape.isBlank()) {
            throw new IllegalArgumentException("A matrícula SIAPE é obrigatória para validação pela CLAI.");
        }

        String loginNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByLogin(loginNormalizado)) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado no sistema.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(nome.trim());
        usuario.setLogin(loginNormalizado);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setPerfil(PerfilUsuario.EDICAO);
        usuario.setAtivo(false);
        usuario.setTipoVinculo("SERVIDOR_CLAI");
        usuario.setCargo((cargo != null && !cargo.isBlank()) ? cargo.trim() : "Servidor · CLAI");
        usuario.setMatriculaSiape(matriculaSiape.trim());
        usuario.setStatusPresenca("ONLINE");
        usuario.setStatusAprovacao("PENDENTE");

        try {
            return usuarioRepository.save(usuario);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado no sistema.", e);
        }
    }


    
    public Usuario aceitarSolicitacao(String id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        usuario.setAtivo(true);
        usuario.setStatusAprovacao("APROVADO");
        usuario.setMotivoIndeferimento(null);
        Usuario salvo = usuarioRepository.save(usuario);

        if ("ALUNO".equalsIgnoreCase(salvo.getTipoVinculo())) {
            boolean jaExiste = alunoRepository.findAll().stream()
                    .anyMatch(a -> (salvo.getCpfAluno() != null && !salvo.getCpfAluno().isBlank() && salvo.getCpfAluno().equals(a.getCpf()))
                            || (salvo.getNome() != null && salvo.getNome().equalsIgnoreCase(a.getNome())));
            if (!jaExiste) {
                Aluno novoAluno = new Aluno();
                novoAluno.setNome(salvo.getNome());
                novoAluno.setCpf(salvo.getCpfAluno());
                if (salvo.getDataNascimentoAluno() != null && !salvo.getDataNascimentoAluno().isBlank()) {
                    try {
                        novoAluno.setDataNascimento(java.time.LocalDate.parse(salvo.getDataNascimentoAluno().trim()));
                    } catch (Exception ignored) {}
                }
                Aluno.DadosMatricula mat = new Aluno.DadosMatricula();
                mat.setNumeroMatricula(salvo.getMatriculaSiape() != null && !salvo.getMatriculaSiape().isBlank() ? salvo.getMatriculaSiape().trim() : "PENDENTE");
                mat.setCurso(salvo.getCursoAluno());
                mat.setPeriodoIngresso(salvo.getPeriodoIngressoAluno() != null && !salvo.getPeriodoIngressoAluno().isBlank() ? salvo.getPeriodoIngressoAluno().trim() : "2026.1");
                mat.setPeriodoLetivo(salvo.getPeriodoLetivoAluno() != null && !salvo.getPeriodoLetivoAluno().isBlank() ? salvo.getPeriodoLetivoAluno().trim() : "2026.2");
                novoAluno.setMatricula(mat);

                Aluno.Contato contatoAl = new Aluno.Contato();
                String telAl = salvo.getTelefone() != null ? salvo.getTelefone().replaceAll("\\D", "") : "";
                contatoAl.setTelefone(telAl.length() >= 10 ? telAl : "83999999999");
                contatoAl.setEmail(salvo.getLogin());
                novoAluno.setContatoAluno(contatoAl);

                Aluno.DadosResponsavel resp = new Aluno.DadosResponsavel();
                resp.setNome(salvo.getNomeResponsavelAluno() != null && !salvo.getNomeResponsavelAluno().isBlank() ? salvo.getNomeResponsavelAluno().trim() : "Responsável não informado");
                resp.setParentesco(salvo.getParentescoResponsavelAluno() != null && !salvo.getParentescoResponsavelAluno().isBlank() ? salvo.getParentescoResponsavelAluno().trim() : "Familiar");
                Aluno.Contato contatoResp = new Aluno.Contato();
                String telResp = salvo.getTelefoneResponsavelAluno() != null ? salvo.getTelefoneResponsavelAluno().replaceAll("\\D", "") : "";
                contatoResp.setTelefone(telResp.length() >= 10 ? telResp : contatoAl.getTelefone());
                contatoResp.setEmail(salvo.getEmailResponsavelAluno());
                resp.setContatoDoResponsavel(contatoResp);
                novoAluno.setDadosResponsavel(resp);

                novoAluno.setMotivoBuscaClai(salvo.getMotivoBuscaClai());
                alunoRepository.save(novoAluno);
            }
        }
        return salvo;
    }

    public Usuario recusarComMotivo(String id, String motivo) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        usuario.setAtivo(false);
        usuario.setStatusAprovacao("INDEFERIDO");
        usuario.setMotivoIndeferimento(
                (motivo != null && !motivo.isBlank()) ? motivo.trim() : "Solicitação indeferida pela CLAI."
        );
        return usuarioRepository.save(usuario);
    }

    public Usuario solicitarAcessoCompleto(
            String nome,
            String email,
            String senha,
            String tipoVinculo,
            String cargo,
            String identificacaoVinculo,
            String telefone,
            String cpfAluno,
            String dataNascimentoAluno,
            String cursoAluno,
            String periodoIngressoAluno,
            String periodoLetivoAluno,
            String nomeResponsavelAluno,
            String parentescoResponsavelAluno,
            String telefoneResponsavelAluno,
            String emailResponsavelAluno,
            String motivoBuscaClai) {

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome completo é obrigatório.");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 8 caracteres.");
        }

        String vinculoNormalizado = (tipoVinculo != null && !tipoVinculo.isBlank())
                ? tipoVinculo.trim().toUpperCase(Locale.ROOT)
                : "ALUNO";

        String loginNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByLogin(loginNormalizado)) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado no sistema.");
        }

        PerfilUsuario perfilDefinido = switch (vinculoNormalizado) {
            case "SERVIDOR_CLAI", "COORDENADOR_CURSO" -> PerfilUsuario.EDICAO;
            default -> PerfilUsuario.CONSULTA;
        };

        Usuario usuario = new Usuario();
        usuario.setNome(nome.trim());
        usuario.setLogin(loginNormalizado);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setPerfil(perfilDefinido);
        usuario.setAtivo(false);
        usuario.setTipoVinculo(vinculoNormalizado);
        usuario.setCargo((cargo != null && !cargo.isBlank()) ? cargo.trim() : rotuloVinculo(vinculoNormalizado));
        usuario.setMatriculaSiape(identificacaoVinculo != null ? identificacaoVinculo.trim() : null);
        usuario.setTelefone(telefone != null ? telefone.trim() : null);
        usuario.setCpfAluno(cpfAluno != null ? cpfAluno.replaceAll("\\D", "") : null);
        usuario.setDataNascimentoAluno(dataNascimentoAluno);
        usuario.setCursoAluno(cursoAluno);
        usuario.setPeriodoIngressoAluno(periodoIngressoAluno);
        usuario.setPeriodoLetivoAluno(periodoLetivoAluno);
        usuario.setNomeResponsavelAluno(nomeResponsavelAluno);
        usuario.setParentescoResponsavelAluno(parentescoResponsavelAluno);
        usuario.setTelefoneResponsavelAluno(telefoneResponsavelAluno);
        usuario.setEmailResponsavelAluno(emailResponsavelAluno);
        usuario.setMotivoBuscaClai(motivoBuscaClai);
        usuario.setStatusPresenca("AUSENTE");
        usuario.setStatusAprovacao("PENDENTE");

        try {
            return usuarioRepository.save(usuario);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado no sistema.", e);
        }
    }


    private String rotuloVinculo(String vinculo) {
        return switch (vinculo) {
            case "ALUNO" -> "Estudante / Aluno";
            case "DOCENTE" -> "Docente / Professor";
            case "COORDENADOR_CURSO" -> "Coordenador de Curso";
            case "MEDICO_ESPECIALISTA" -> "Médico / Especialista";
            case "RESPONSAVEL_ALUNO" -> "Responsável do Aluno";
            default -> "Servidor · CLAI";
        };
    }


    public Usuario aceitarSolicitacaoCompleta(String id, boolean definirCoordenador, String cursoCoordenado, String profissionalReferenciaId) {
        Usuario salvo = aceitarSolicitacaoComCoordenacao(id, definirCoordenador, cursoCoordenado);
        if ("ALUNO".equalsIgnoreCase(salvo.getTipoVinculo()) && profissionalReferenciaId != null && !profissionalReferenciaId.isBlank()) {
            usuarioRepository.findById(profissionalReferenciaId).ifPresent(prof -> alunoRepository.findAll().stream()
                    .filter(a -> (salvo.getCpfAluno() != null && !salvo.getCpfAluno().isBlank() && salvo.getCpfAluno().equals(a.getCpf()))
                            || (salvo.getNome() != null && salvo.getNome().equalsIgnoreCase(a.getNome())))
                    .findFirst().ifPresent(al -> {
                        al.vincularProfissional(prof.getId(), true);
                        al.setProfissionalReferencia(prof.getNome());
                        alunoRepository.save(al);
                    }));
        }
        return salvo;
    }

    public Usuario aceitarSolicitacaoComCoordenacao(String id, boolean definirCoordenador, String cursoCoordenado) {
        Usuario salvo = aceitarSolicitacao(id);
        if (definirCoordenador && "DOCENTE".equalsIgnoreCase(salvo.getTipoVinculo())) {
            salvo.setTipoVinculo("COORDENADOR_CURSO");
            salvo.setPerfil(PerfilUsuario.EDICAO);
            if (cursoCoordenado != null && !cursoCoordenado.isBlank()) {
                salvo.setCursoCoordenado(cursoCoordenado.trim());
                salvo.setCargo("Coordenador(a) — " + cursoCoordenado.trim());
            } else {
                salvo.setCargo("Coordenador(a) de Curso");
            }
            salvo = usuarioRepository.save(salvo);
        }
        return salvo;
    }

    public Usuario removerCoordenacao(String id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        if ("COORDENADOR_CURSO".equalsIgnoreCase(usuario.getTipoVinculo())) {
            usuario.setTipoVinculo("DOCENTE");
            usuario.setCursoCoordenado(null);
            usuario.setPerfil(PerfilUsuario.CONSULTA);
            String cargoAtual = usuario.getCargo() != null ? usuario.getCargo() : "";
            if (cargoAtual.startsWith("Coordenador(a) — ")) {
                usuario.setCargo("Docente · " + cargoAtual.replace("Coordenador(a) — ", ""));
            } else {
                usuario.setCargo("Docente / Professor");
            }
            return usuarioRepository.save(usuario);
        }
        return usuario;
    }

}
