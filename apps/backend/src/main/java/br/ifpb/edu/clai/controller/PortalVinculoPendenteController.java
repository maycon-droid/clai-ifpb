package br.ifpb.edu.clai.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PortalVinculoPendenteController {

    @GetMapping("/inicio-aluno")
    public String inicioAluno(Model model) {
        model.addAttribute("perfilTitulo", "Área do Estudante");
        return "em-construcao-perfil";
    }

    @GetMapping("/inicio-docente")
    public String inicioDocente(Model model) {
        model.addAttribute("perfilTitulo", "Área do Docente");
        return "em-construcao-perfil";
    }

    @GetMapping("/inicio-coordenador")
    public String inicioCoordenador(Model model) {
        model.addAttribute("perfilTitulo", "Área da Coordenação de Curso");
        return "em-construcao-perfil";
    }

    @GetMapping("/inicio-especialista")
    public String inicioEspecialista(Model model) {
        model.addAttribute("perfilTitulo", "Área do Médico / Especialista");
        return "em-construcao-perfil";
    }

    @GetMapping("/inicio-responsavel")
    public String inicioResponsavel(Model model) {
        model.addAttribute("perfilTitulo", "Área do Responsável");
        return "em-construcao-perfil";
    }

    @GetMapping("/em-construcao-perfil")
    public String telaGenerica(Model model) {
        model.addAttribute("perfilTitulo", "Área do Usuário");
        return "em-construcao-perfil";
    }
}
