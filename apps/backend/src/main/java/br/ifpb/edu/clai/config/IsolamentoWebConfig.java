package br.ifpb.edu.clai.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class IsolamentoWebConfig implements WebMvcConfigurer {

    private final IsolamentoDocenteInterceptor interceptor;

    public IsolamentoWebConfig(IsolamentoDocenteInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns("/**");
    }
}
