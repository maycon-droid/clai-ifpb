package br.ifpb.edu.clai.controller;

import java.util.ArrayList;
import java.util.List;
import br.ifpb.edu.clai.model.Disciplina;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import br.ifpb.edu.clai.service.DisciplinaService;
import br.ifpb.edu.clai.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SolicitacaoAcessoController {

    private final UsuarioService usuarioService;
    private final DisciplinaService disciplinaService;
    private final UsuarioRepository usuarioRepository;

    public SolicitacaoAcessoController(UsuarioService usuarioService,
                                       DisciplinaService disciplinaService,
                                       UsuarioRepository usuarioRepository) {
        this.usuarioService = usuarioService;
        this.disciplinaService = disciplinaService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/solicitar-acesso")
    public String exibirFormulario(Model model) {
        model.addAttribute("disciplinasCatalogo", disciplinaService.listarTodasOrdenadas());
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
            @RequestParam(required = false) List<String> disciplinasSelecionadas,
            @RequestParam(required = false) List<String> cursosLecionados,
            @RequestParam(required = false) String novaDisciplina,
            @RequestParam(required = false) String cursoNovaDisciplina,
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

        model.addAttribute("disciplinasCatalogo", disciplinaService.listarTodasOrdenadas());
        model.addAttribute("nome", nome);
        model.addAttribute("email", email);
        model.addAttribute("tipoVinculo", tipoVinculo);
        model.addAttribute("cargo", cargo);
        model.addAttribute("identificacaoVinculo", identificacaoVinculo);
        model.addAttribute("telefone", telefone);
        model.addAttribute("novaDisciplina", novaDisciplina);
        model.addAttribute("cursoNovaDisciplina", cursoNovaDisciplina);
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

        List<String> listaDisciplinas = new ArrayList<>();
        if (disciplinasSelecionadas != null) {
            for (String d : disciplinasSelecionadas) {
                if (d != null && !d.isBlank() && !"__NOVA__".equals(d)) {
                    listaDisciplinas.add(d.trim());
                }
            }
        }
        if (novaDisciplina != null && !novaDisciplina.isBlank()) {
            Disciplina criada = disciplinaService.registrarSeNaoExistir(novaDisciplina, cursoNovaDisciplina, nome);
            if (!listaDisciplinas.contains(criada.getNome())) {
                listaDisciplinas.add(criada.getNome());
            }
        }

        if ("DOCENTE".equalsIgnoreCase(tipoVinculo) && listaDisciplinas.isEmpty()) {
            model.addAttribute("erro", "Selecione ao menos uma disciplina que você leciona ou registre uma nova disciplina.");
            return "solicitar-acesso";
        }

        String cargoFinal = cargo;
        if ("DOCENTE".equalsIgnoreCase(tipoVinculo) && !listaDisciplinas.isEmpty()) {
            cargoFinal = "Docente · " + String.join(", ", listaDisciplinas);
        }

        try {
            Usuario criado = usuarioService.solicitarAcessoCompleto(
                nome, email, senha, tipoVinculo, cargoFinal, identificacaoVinculo, telefone,
                cpfAluno, dataNascimentoAluno, cursoAluno, periodoIngressoAluno, periodoLetivoAluno,
                nomeResponsavelAluno, parentescoResponsavelAluno, telefoneResponsavelAluno, emailResponsavelAluno,
                motivoBuscaClai
            );
            if (!listaDisciplinas.isEmpty()) {
                criado.setDisciplinas(listaDisciplinas);
            }
            if (cursosLecionados != null && !cursosLecionados.isEmpty()) {
                criado.setCursosLecionados(cursosLecionados);
            }
            if (!listaDisciplinas.isEmpty() || (cursosLecionados != null && !cursosLecionados.isEmpty())) {
                usuarioRepository.save(criado);
            }
            return "redirect:/login?solicitado";
        } catch (IllegalArgumentException e) {
            model.addAttribute("erro", e.getMessage());
            return "solicitar-acesso";
        }
    }
}
