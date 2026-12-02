package br.ifpb.edu.clai.controller;

import br.ifpb.edu.clai.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SolicitacaoAcessoController {

    private final UsuarioService usuarioService;

    public SolicitacaoAcessoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/solicitar-acesso")
    public String exibirFormulario() {
        return "solicitar-acesso";
    }

    @PostMapping("/solicitar-acesso")
    public String processarSolicitacao(
            @RequestParam String nome,
            @RequestParam String email,
            @RequestParam String tipoVinculo,
            @RequestParam(required = false) String cargo,
            @RequestParam(required = false) String identificacaoVinculo,
            @RequestParam(required = false) String telefone,
            @RequestParam(required = false) String cpfAluno,
            @RequestParam(required = false) String dataNascimentoAluno,
            @RequestParam(required = false) String cursoAluno,
            @RequestParam(required = false) String periodoIngressoAluno,
            @RequestParam(required = false) String periodoLetivoAluno,
            @RequestParam(required = false) String nomeResponsavelAluno,
            @RequestParam(required = false) String parentescoResponsavelAluno,
            @RequestParam(required = false) String telefoneResponsavelAluno,
            @RequestParam(required = false) String emailResponsavelAluno,
            @RequestParam(required = false) String motivoBuscaClai,
            @RequestParam String senha,
            @RequestParam String confirmarSenha,
            Model model) {

        model.addAttribute("nome", nome);
        model.addAttribute("email", email);
        model.addAttribute("tipoVinculo", tipoVinculo);
        model.addAttribute("cargo", cargo);
        model.addAttribute("identificacaoVinculo", identificacaoVinculo);
        model.addAttribute("telefone", telefone);
        model.addAttribute("cpfAluno", cpfAluno);
        model.addAttribute("dataNascimentoAluno", dataNascimentoAluno);
        model.addAttribute("cursoAluno", cursoAluno);
        model.addAttribute("periodoIngressoAluno", periodoIngressoAluno);
        model.addAttribute("periodoLetivoAluno", periodoLetivoAluno);
        model.addAttribute("nomeResponsavelAluno", nomeResponsavelAluno);
        model.addAttribute("parentescoResponsavelAluno", parentescoResponsavelAluno);
        model.addAttribute("telefoneResponsavelAluno", telefoneResponsavelAluno);
        model.addAttribute("emailResponsavelAluno", emailResponsavelAluno);
        model.addAttribute("motivoBuscaClai", motivoBuscaClai);

        if (!senha.equals(confirmarSenha)) {
            model.addAttribute("erro", "As senhas informadas não conferem.");
            return "solicitar-acesso";
        }

        try {
            usuarioService.solicitarAcessoCompleto(
                    nome, email, senha, tipoVinculo, cargo, identificacaoVinculo, telefone,
                    cpfAluno, dataNascimentoAluno, cursoAluno, periodoIngressoAluno, periodoLetivoAluno,
                    nomeResponsavelAluno, parentescoResponsavelAluno, telefoneResponsavelAluno, emailResponsavelAluno,
                    motivoBuscaClai
            );
            return "redirect:/login?solicitado";
        } catch (IllegalArgumentException e) {
            model.addAttribute("erro", e.getMessage());
            return "solicitar-acesso";
        }
    }
}
