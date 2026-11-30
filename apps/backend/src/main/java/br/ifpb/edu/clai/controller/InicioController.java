package br.ifpb.edu.clai.controller;

import java.time.LocalTime;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {

    @GetMapping("/")
    public String exibirInicio(Model model) {
        int hora = LocalTime.now().getHour();
        String saudacao = hora < 12 ? "Bom dia" : (hora < 18 ? "Boa tarde" : "Boa noite");
        model.addAttribute("saudacao", saudacao);
        return "inicio";
    }
}
