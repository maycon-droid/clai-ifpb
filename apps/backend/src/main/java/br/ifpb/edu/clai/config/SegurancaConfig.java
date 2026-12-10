package br.ifpb.edu.clai.config;

import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SegurancaConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UsuarioRepository usuarioRepository) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/login",
                    "/solicitar-acesso",
                    "/inicio-aluno",
                    "/inicio-docente",
                    "/docente/**",
                    "/peas/{id}",
                    "/peas/*/editar",
                    "/rais/{id}",
                    "/rais/*/editar",
                    "/inicio-coordenador",
                    "/inicio-especialista",
                    "/inicio-responsavel",
                    "/em-construcao-perfil",
                    "/css/**",
                    "/favicon.ico",
                    "/error"
                ).permitAll()
                .requestMatchers(
                    "/usuarios",
                    "/usuarios/**"
                ).hasRole("EDICAO")
                .requestMatchers(
                    HttpMethod.GET,
                    "/alunos/novo",
                    "/alunos/{id}/editar",
                    "/estudos-de-caso/novo",
                    "/estudos-de-caso/{id}/editar",
                    "/peis/novo",
                    "/peis/{id}/editar",
                    "/peas/novo",
                    "/peas/{id}/editar",
                    "/rais/novo",
                    "/rais/{id}/editar",
                    "/planos-acao/novo",
                    "/planos-acao/{id}/editar",
                    "/relatorios-observacao/novo",
                    "/relatorios-observacao/{id}/editar",
                    "/agendamentos/novo",
                    "/agendamentos/{id}/editar",
                    "/agendamentos/{id}/finalizar"
                ).hasRole("EDICAO")
                .requestMatchers(
                    HttpMethod.POST,
                    "/alunos/**",
                    "/estudos-de-caso/**",
                    "/peis/**",
                    "/peas/**",
                    "/rais/**",
                    "/planos-acao/**",
                    "/relatorios-observacao/**",
                    "/agendamentos/**"
                ).hasRole("EDICAO")
                .requestMatchers(
                    HttpMethod.PUT,
                    "/alunos/**",
                    "/estudos-de-caso/**",
                    "/peis/**",
                    "/peas/**",
                    "/rais/**",
                    "/planos-acao/**",
                    "/relatorios-observacao/**",
                    "/agendamentos/**"
                ).hasRole("EDICAO")
                .requestMatchers(
                    HttpMethod.PATCH,
                    "/alunos/**",
                    "/estudos-de-caso/**",
                    "/peis/**",
                    "/peas/**",
                    "/rais/**",
                    "/planos-acao/**",
                    "/relatorios-observacao/**",
                    "/agendamentos/**"
                ).hasRole("EDICAO")
                .requestMatchers(
                    HttpMethod.DELETE,
                    "/alunos/**",
                    "/estudos-de-caso/**",
                    "/peis/**",
                    "/peas/**",
                    "/rais/**",
                    "/planos-acao/**",
                    "/relatorios-observacao/**",
                    "/agendamentos/**"
                ).hasRole("EDICAO")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler((request, response, authentication) -> {
    String destino = "/";

    if (authentication != null && authentication.getName() != null) {
        String email = authentication.getName()
                .trim()
                .toLowerCase(Locale.ROOT);

        var optUsuario = usuarioRepository.findByLogin(email);

        if (optUsuario.isPresent()) {
            Usuario u = optUsuario.get();

            u.setUltimoAcesso(LocalDateTime.now());

            if (u.getStatusPresenca() == null
                    || u.getStatusPresenca().isBlank()) {
                u.setStatusPresenca("ONLINE");
            }

            usuarioRepository.save(u);

            String vinculo = u.getTipoVinculo() != null
                    ? u.getTipoVinculo().trim().toUpperCase(Locale.ROOT)
                    : "SERVIDOR_CLAI";

            destino = switch (vinculo) {
                case "ALUNO" -> "/inicio-aluno";
                case "DOCENTE" -> "/inicio-docente";
                case "COORDENADOR_CURSO" -> "/inicio-coordenador";
                case "MEDICO_ESPECIALISTA" -> "/inicio-especialista";
                case "RESPONSAVEL_ALUNO" -> "/inicio-responsavel";
                default -> "/";
            };
        }
    }

    response.sendRedirect(request.getContextPath() + destino);
})
                                .failureUrl("/login?error")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler((req, res, auth) -> { if (auth != null) { var ctx = org.springframework.web.context.support.WebApplicationContextUtils.getWebApplicationContext(req.getServletContext()); if (ctx != null) ctx.getBean(br.ifpb.edu.clai.service.PresencaEquipeService.class).registrarSaida(auth.getName()); } })
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );

        return http.build();
    }
}
