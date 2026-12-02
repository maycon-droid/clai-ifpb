package br.ifpb.edu.clai.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import br.ifpb.edu.clai.model.*;
import br.ifpb.edu.clai.repository.*;

@Service
public class VinculoAcompanhamentoService {
    private final UsuarioRepository usuarioRepository;
    private final AlunoRepository alunoRepository;
    private final EstudoDeCasoRepository estudoDeCasoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final RaiRepository raiRepository;
    private final PlanoAcaoRepository planoAcaoRepository;
    private final RelatorioAtendimentoRepository relatorioAtendimentoRepository;
    private final RelatorioObservacaoRepository relatorioObservacaoRepository;
    private final AtividadeRecenteRepository atividadeRecenteRepository;

    public VinculoAcompanhamentoService(UsuarioRepository usuarioRepository, AlunoRepository alunoRepository,
            EstudoDeCasoRepository estudoDeCasoRepository, PeiRepository peiRepository, PeaRepository peaRepository,
            RaiRepository raiRepository, PlanoAcaoRepository planoAcaoRepository,
            RelatorioAtendimentoRepository relatorioAtendimentoRepository,
            RelatorioObservacaoRepository relatorioObservacaoRepository,
            AtividadeRecenteRepository atividadeRecenteRepository) {
        this.usuarioRepository = usuarioRepository;
        this.alunoRepository = alunoRepository;
        this.estudoDeCasoRepository = estudoDeCasoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.planoAcaoRepository = planoAcaoRepository;
        this.relatorioAtendimentoRepository = relatorioAtendimentoRepository;
        this.relatorioObservacaoRepository = relatorioObservacaoRepository;
        this.atividadeRecenteRepository = atividadeRecenteRepository;
    }

    public Optional<Usuario> obterUsuarioLogado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) return Optional.empty();
        return usuarioRepository.findByLogin(auth.getName().trim().toLowerCase(Locale.ROOT));
    }

    public boolean isCoordenacaoOuAdmin(Usuario u) {
        if (u == null) return false;
        String c = u.getCargo() != null ? u.getCargo().toLowerCase(Locale.ROOT) : "";
        return c.contains("coordenador(a) da clai") || c.contains("coordenação clai") || "admin".equalsIgnoreCase(u.getLogin());
    }

    public boolean usuarioTemVinculoComAluno(Usuario u, Aluno a) {
        if (u == null || a == null) return false;
        if (isCoordenacaoOuAdmin(u)) return true;
        String uid = u.getId();
        if (uid != null && !uid.isBlank()) {
            if (uid.equals(a.getProfissionalReferenciaId())) return true;
            if (a.getProfissionaisVinculadosIds() != null && a.getProfissionaisVinculadosIds().contains(uid)) return true;
        }
        if (a.getProfissionalReferencia() != null && u.getNome() != null) {
            String ref = a.getProfissionalReferencia().trim().toLowerCase(Locale.ROOT);
            String nome = u.getNome().trim().toLowerCase(Locale.ROOT);
            if (!ref.isBlank() && (ref.equals(nome) || ref.contains(nome))) return true;
        }
        return false;
    }

    public boolean usuarioLogadoTemVinculoComAlunoId(String alunoId) {
        if (alunoId == null || alunoId.isBlank()) return true;
        Optional<Usuario> u = obterUsuarioLogado();
        if (u.isEmpty()) return false;
        return alunoRepository.findById(alunoId).map(a -> usuarioTemVinculoComAluno(u.get(), a)).orElse(true);
    }

    public void vincularUsuarioLogadoComoReferencia(Aluno aluno) {
        if (aluno == null) return;
        obterUsuarioLogado().ifPresent(u -> {
            aluno.vincularProfissional(u.getId(), true);
            if (aluno.getProfissionalReferencia() == null || aluno.getProfissionalReferencia().isBlank()) aluno.setProfissionalReferencia(u.getNome());
        });
    }

    public void compartilharAlunoComProfissional(String alunoId, String destinatarioId) {
        Usuario rem = obterUsuarioLogado().orElseThrow(() -> new IllegalStateException("Sessão expirada."));
        Aluno aluno = alunoRepository.findById(alunoId).orElseThrow(() -> new IllegalArgumentException("Estudante não encontrado."));
        if (!usuarioTemVinculoComAluno(rem, aluno)) throw new IllegalStateException("Apenas profissionais vinculados podem compartilhar.");
        Usuario dest = usuarioRepository.findById(destinatarioId).orElseThrow(() -> new IllegalArgumentException("Servidor não encontrado."));
        boolean ref = aluno.getProfissionalReferenciaId() == null || aluno.getProfissionalReferenciaId().isBlank();
        aluno.vincularProfissional(dest.getId(), ref);
        if (ref) aluno.setProfissionalReferencia(dest.getNome());
        alunoRepository.save(aluno);

        AtividadeRecente at = new AtividadeRecente();
        at.setTipo("COMPARTILHAMENTO");
        at.setTitulo("Acompanhamento compartilhado: " + aluno.getNome());
        at.setDescricao(rem.getNome() + " compartilhou " + aluno.getNome() + " com " + dest.getNome() + ".");
        at.setLink("/alunos/" + aluno.getId());
        at.setDataHora(LocalDateTime.now(ZoneId.systemDefault()));
        atividadeRecenteRepository.save(at);
    }

    public void removerCompartilhamento(String alunoId, String profId) {
        Usuario exec = obterUsuarioLogado().orElseThrow(() -> new IllegalStateException("Sessão expirada."));
        Aluno aluno = alunoRepository.findById(alunoId).orElseThrow(() -> new IllegalArgumentException("Estudante não encontrado."));
        boolean ehRef = exec.getId() != null && exec.getId().equals(aluno.getProfissionalReferenciaId());
        boolean ehProprio = exec.getId() != null && exec.getId().equals(profId);
        if (!ehRef && !ehProprio && !isCoordenacaoOuAdmin(exec)) throw new IllegalStateException("Sem permissão para remover vínculo.");
        aluno.desvincularProfissional(profId);
        if (aluno.getProfissionalReferenciaId() != null) {
            usuarioRepository.findById(aluno.getProfissionalReferenciaId()).ifPresent(u -> aluno.setProfissionalReferencia(u.getNome()));
        } else {
            aluno.setProfissionalReferencia(null);
        }
        alunoRepository.save(aluno);
    }

    public Optional<String> resolverAlunoIdPorPeiId(String peiId) {
        return (peiId == null || peiId.isBlank()) ? Optional.empty() : peiRepository.findById(peiId).map(Pei::getAlunoId);
    }

    public Optional<String> resolverAlunoIdPorPeaId(String peaId) {
        return (peaId == null || peaId.isBlank()) ? Optional.empty()
                : peaRepository.findById(peaId).map(Pea::getPeiId).flatMap(peiRepository::findById).map(Pei::getAlunoId);
    }

    public Optional<String> resolverAlunoIdDoDocumento(String modulo, String docId) {
        if (docId == null || docId.isBlank()) return Optional.empty();
        return switch (modulo) {
            case "estudos-de-caso" -> estudoDeCasoRepository.findById(docId).map(EstudoDeCaso::getAlunoId);
            case "peis" -> peiRepository.findById(docId).map(Pei::getAlunoId);
            case "peas" -> resolverAlunoIdPorPeaId(docId);
            case "rais" -> raiRepository.findById(docId).map(Rai::getPeaId).flatMap(this::resolverAlunoIdPorPeaId);
            case "planos-acao" -> planoAcaoRepository.findById(docId).map(PlanoAcao::getAlunoId);
            case "relatorios-atendimento" -> relatorioAtendimentoRepository.findById(docId).map(RelatorioAtendimento::getAlunoId);
            case "relatorios-observacao" -> relatorioObservacaoRepository.findById(docId).map(RelatorioObservacao::getAlunoId);
            default -> Optional.empty();
        };
    }

    public java.util.List<Aluno> listarAlunosVinculadosUsuarioLogado() {
        Optional<Usuario> opt = obterUsuarioLogado();
        if (opt.isEmpty()) return java.util.List.of();
        Usuario u = opt.get();
        return alunoRepository.findAll().stream()
                .filter(a -> usuarioTemVinculoComAluno(u, a))
                .sorted(java.util.Comparator.comparing(a -> a.getNome() != null ? a.getNome() : "", String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public boolean usuarioPodeGerenciarAgendamento(br.ifpb.edu.clai.model.Agendamento ag) {
        if (ag == null) return false;
        Optional<Usuario> opt = obterUsuarioLogado();
        if (opt.isEmpty()) return false;
        Usuario u = opt.get();
        String resp = ag.getProfissionalResponsavel() != null ? ag.getProfissionalResponsavel().trim().toLowerCase(Locale.ROOT) : "";
        String nome = u.getNome() != null ? u.getNome().trim().toLowerCase(Locale.ROOT) : "";
        String login = u.getLogin() != null ? u.getLogin().trim().toLowerCase(Locale.ROOT) : "";
        return (!nome.isBlank() && resp.equals(nome)) || (!login.isBlank() && resp.equals(login));
    }
}
