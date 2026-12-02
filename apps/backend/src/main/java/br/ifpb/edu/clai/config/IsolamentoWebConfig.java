package br.ifpb.edu.clai.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class IsolamentoWebConfig implements WebMvcConfigurer {

    private final IsolamentoDocenteInterceptor docenteInterceptor;
    private final IsolamentoAlunoInterceptor alunoInterceptor;

    public IsolamentoWebConfig(IsolamentoDocenteInterceptor docenteInterceptor, IsolamentoAlunoInterceptor alunoInterceptor) {
        this.docenteInterceptor = docenteInterceptor;
        this.alunoInterceptor = alunoInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(docenteInterceptor).addPathPatterns("/**");
        registry.addInterceptor(alunoInterceptor).addPathPatterns("/**");
    }
}
