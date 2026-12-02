package br.ifpb.edu.clai.config;

import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class PermissaoModelAdvice {

    private static final DateTimeFormatter FMT_ACESSO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private final UsuarioRepository usuarioRepository;

    public PermissaoModelAdvice(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @ModelAttribute("podeEditar")
    public boolean podeEditar() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(autoridade -> "ROLE_EDICAO".equals(autoridade.getAuthority()));
    }

    @ModelAttribute("usuarioLogado")
    public Usuario usuarioLogado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        String login = auth.getName().trim().toLowerCase(Locale.ROOT);
        Optional<Usuario> opt = usuarioRepository.findByLogin(login);
        if (opt.isPresent()) {
            return opt.get();
        }
        Usuario fallback = new Usuario();
        fallback.setNome(auth.getName());
        fallback.setLogin(login);
        fallback.setCargo("Equipe Técnica · CLAI");
        fallback.setStatusPresenca("ONLINE");
        fallback.setAtivo(true);
        return fallback;
    }

    @ModelAttribute("usuarioLogadoNome")
    public String usuarioLogadoNome(@ModelAttribute("usuarioLogado") Usuario u) {
        return u != null && u.getNome() != null ? u.getNome() : "Profissional CLAI";
    }

    @ModelAttribute("usuarioLogadoCargo")
    public String usuarioLogadoCargo(@ModelAttribute("usuarioLogado") Usuario u) {
        return u != null && u.getCargo() != null && !u.getCargo().isBlank() ? u.getCargo() : "Profissional CLAI";
    }

    @ModelAttribute("usuarioLogadoEmail")
    public String usuarioLogadoEmail(@ModelAttribute("usuarioLogado") Usuario u) {
        return u != null && u.getLogin() != null ? u.getLogin() : "";
    }

    @ModelAttribute("usuarioLogadoStatus")
    public String usuarioLogadoStatus(@ModelAttribute("usuarioLogado") Usuario u) {
        return u != null && u.getStatusPresenca() != null ? u.getStatusPresenca() : "ONLINE";
    }

    @ModelAttribute("usuarioLogadoUltimoAcesso")
    public String usuarioLogadoUltimoAcesso(@ModelAttribute("usuarioLogado") Usuario u) {
        if (u != null && u.getUltimoAcesso() != null) {
            return u.getUltimoAcesso().format(FMT_ACESSO);
        }
        return "Agora";
    }
}
