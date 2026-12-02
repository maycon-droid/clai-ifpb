package br.ifpb.edu.clai.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import br.ifpb.edu.clai.service.VinculoAcompanhamentoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class IsolamentoDocenteInterceptor implements HandlerInterceptor {

    private final VinculoAcompanhamentoService vinculoService;

    public IsolamentoDocenteInterceptor(VinculoAcompanhamentoService vinculoService) {
        this.vinculoService = vinculoService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        if (uri == null) return true;

        if (uri.startsWith("/login") || uri.startsWith("/logout") || uri.startsWith("/css/")
                || uri.startsWith("/js/") || uri.startsWith("/icons/") || uri.startsWith("/images/")
                || uri.startsWith("/inicio-docente") || uri.startsWith("/inicio-coordenador")
                || uri.startsWith("/docente/") || uri.startsWith("/notificacoes")
                || uri.startsWith("/error") || uri.equals("/favicon.ico")) {
            return true;
        }

        var userOpt = vinculoService.obterUsuarioLogado();
        if (userOpt.isPresent()) {
            String vinculo = userOpt.get().getTipoVinculo() != null ? userOpt.get().getTipoVinculo().trim().toUpperCase() : "";
            if ("DOCENTE".equals(vinculo) || "COORDENADOR_CURSO".equals(vinculo)) {
                response.sendRedirect(request.getContextPath() + "/inicio-docente");
                return false;
            }
        }
        return true;
    }
}
