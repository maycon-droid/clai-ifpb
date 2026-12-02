package br.ifpb.edu.clai.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class ClaiWebMvcConfig implements WebMvcConfigurer {
    private final VinculoDocumentoInterceptor interceptor;
    public ClaiWebMvcConfig(VinculoDocumentoInterceptor interceptor) { this.interceptor = interceptor; }
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns("/alunos/**", "/estudos-de-caso/**", "/peis/**", "/peas/**", "/rais/**", "/planos-acao/**", "/relatorios-atendimento/**", "/relatorios-observacao/**");
    }
}
