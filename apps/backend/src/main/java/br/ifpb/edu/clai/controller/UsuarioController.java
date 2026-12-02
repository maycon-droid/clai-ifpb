package br.ifpb.edu.clai.controller;

import br.ifpb.edu.clai.dto.UsuarioCadastroForm;
import br.ifpb.edu.clai.dto.UsuarioEdicaoForm;
import br.ifpb.edu.clai.dto.UsuarioListagemDTO;
import br.ifpb.edu.clai.model.PerfilUsuario;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/usuarios")
@ConditionalOnProperty(
        name = "clai.usuarios.admin.enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listarUsuarios(Model model) {
        List<Usuario> todos = usuarioService.listarTodos();

        List<Usuario> pendentes = todos.stream()
                .filter(u -> "PENDENTE".equalsIgnoreCase(u.getStatusAprovacao()) || (!u.isAtivo() && !"INDEFERIDO".equalsIgnoreCase(u.getStatusAprovacao())))
                .toList();

        List<Usuario> equipeClai = todos.stream()
                .filter(u -> u.isAtivo() && (u.getTipoVinculo() == null || "SERVIDOR_CLAI".equalsIgnoreCase(u.getTipoVinculo())))
                .toList();

        List<Usuario> docentes = todos.stream()
                .filter(u -> u.isAtivo() && "DOCENTE".equalsIgnoreCase(u.getTipoVinculo()))
                .toList();

        List<Usuario> coordenadores = todos.stream()
                .filter(u -> u.isAtivo() && "COORDENADOR_CURSO".equalsIgnoreCase(u.getTipoVinculo()))
                .toList();

        List<Usuario> profissionaisExternos = todos.stream()
                .filter(u -> u.isAtivo() && "PROFISSIONAL_EXTERNO".equalsIgnoreCase(u.getTipoVinculo()))
                .toList();

        List<Usuario> responsaveis = todos.stream()
                .filter(u -> u.isAtivo() && "RESPONSAVEL_ALUNO".equalsIgnoreCase(u.getTipoVinculo()))
                .toList();

        List<Usuario> alunos = todos.stream()
                .filter(u -> u.isAtivo() && "ALUNO".equalsIgnoreCase(u.getTipoVinculo()))
                .toList();

        model.addAttribute("pendentes", pendentes);
        model.addAttribute("equipeClai", equipeClai);
        model.addAttribute("docentes", docentes);
        model.addAttribute("coordenadores", coordenadores);
        model.addAttribute("profissionaisExternos", profissionaisExternos);
        model.addAttribute("responsaveis", responsaveis);
        model.addAttribute("alunosVinculados", alunos);
        model.addAttribute("usuarios", todos.stream().map(UsuarioListagemDTO::de).toList());
        return "usuarios/lista";
    }

    @PostMapping("/{id}/aceitar")
    public String aceitarSolicitacao(@PathVariable String id) {
        usuarioService.aceitarSolicitacao(id);
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/reativar")
    public String reativarUsuario(@PathVariable String id) {
        usuarioService.aceitarSolicitacao(id);
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/recusar")
    public String recusarUsuario(
            @PathVariable String id,
            @RequestParam(required = false) String motivo) {
        usuarioService.recusarComMotivo(id, motivo);
        return "redirect:/usuarios";
    }

    @GetMapping("/novo")
    public String exibirFormulario(Model model) {
        model.addAttribute("form", new UsuarioCadastroForm());
        model.addAttribute("perfis", PerfilUsuario.values());
        return "usuarios/form";
    }

    @PostMapping("/salvar")
    public String salvarUsuario(
            @Valid @ModelAttribute("form") UsuarioCadastroForm form,
            BindingResult resultado,
            Model model) {
        if (!resultado.hasErrors()) {
            try {
                usuarioService.cadastrar(
                        form.getNome(),
                        form.getLogin(),
                        form.getSenha(),
                        form.getPerfil()
                );
                return "redirect:/usuarios";
            } catch (IllegalArgumentException e) {
                resultado.reject("cadastro.invalido", e.getMessage());
            }
        }
        model.addAttribute("perfis", PerfilUsuario.values());
        return "usuarios/form";
    }

    @GetMapping("/{id}/editar")
    public String exibirEdicao(@PathVariable String id, Model model) {
        Usuario usuario = usuarioService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        UsuarioEdicaoForm form = new UsuarioEdicaoForm();
        form.setNome(usuario.getNome());
        form.setLogin(usuario.getLogin());
        form.setPerfil(usuario.getPerfil());

        model.addAttribute("form", form);
        model.addAttribute("usuarioId", id);
        model.addAttribute("perfis", PerfilUsuario.values());
        return "usuarios/editar";
    }

    @PostMapping("/{id}/editar")
    public String atualizarUsuario(
            @PathVariable String id,
            @Valid @ModelAttribute("form") UsuarioEdicaoForm form,
            BindingResult resultado,
            Model model) {
        if (!resultado.hasErrors()) {
            try {
                usuarioService.atualizar(id, form.getNome(), form.getLogin(), form.getPerfil());
                return "redirect:/usuarios";
            } catch (IllegalArgumentException e) {
                resultado.reject("edicao.invalida", e.getMessage());
            }
        }
        model.addAttribute("usuarioId", id);
        model.addAttribute("perfis", PerfilUsuario.values());
        return "usuarios/editar";
    }

    @PostMapping("/{id}/desativar")
    public String desativarUsuario(@PathVariable String id) {
        usuarioService.desativar(id);
        return "redirect:/usuarios";
    }
}
