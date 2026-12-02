package br.ifpb.edu.clai.controller;

import br.ifpb.edu.clai.config.ClaiUsuariosSeederConfig;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String exibirLogin(Model model) {
        model.addAttribute("contasTeste", ClaiUsuariosSeederConfig.CONTAS_TESTE);
        return "login";
    }
}
