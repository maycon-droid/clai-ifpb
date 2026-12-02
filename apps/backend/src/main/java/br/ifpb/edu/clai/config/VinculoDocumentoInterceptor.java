package br.ifpb.edu.clai.config;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.*;
import br.ifpb.edu.clai.service.PresencaEquipeService;
import br.ifpb.edu.clai.service.VinculoAcompanhamentoService;
import jakarta.servlet.http.*;

@Component
public class VinculoDocumentoInterceptor implements HandlerInterceptor {

    @Autowired
    private PresencaEquipeService presencaService;

    private static final Set<String> MODULOS = Set.of(
            "estudos-de-caso", "peis", "peas", "rais",
            "planos-acao", "relatorios-atendimento", "relatorios-observacao");
    private static final Set<String> ACOES_MUTACAO = Set.of(
            "novo", "salvar", "criar", "editar", "atualizar", "excluir", "deletar", "remover");

    private final VinculoAcompanhamentoService vinculoService;

    public VinculoDocumentoInterceptor(VinculoAcompanhamentoService vinculoService) {
        this.vinculoService = vinculoService;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        if (presencaService != null) {
            presencaService.registrarAtividadeAtual();
        }
        String uri = req.getRequestURI();
        if (uri == null || uri.startsWith("/css/") || uri.startsWith("/js/") || uri.startsWith("/img/")) return true;
        String[] p = uri.split("/");
        String metodo = req.getMethod() != null ? req.getMethod().toUpperCase(Locale.ROOT) : "GET";

        // Bloqueia edição/exclusão de cadastro de estudante sem vínculo
        if (uri.startsWith("/alunos/") && p.length >= 4 && ("editar".equals(p[3]) || "excluir".equals(p[3]))) {
            String alunoId = varOuSeg(req, "id", p[2]);
            if (!vinculoService.usuarioLogadoTemVinculoComAlunoId(alunoId)) {
                res.sendRedirect("/alunos/" + alunoId + "?erroVinculo="
                        + URLEncoder.encode("Modo Observação: você não possui vínculo com este estudante para editar.", StandardCharsets.UTF_8));
                return false;
            }
            return true;
        }

        // Documentos: visualização (GET /{modulo}/{id}) é livre em Modo Observação; criação/edição/POST exige vínculo
        if (p.length >= 2 && MODULOS.contains(p[1])) {
            boolean ehMutacao = !"GET".equals(metodo)
                    || (p.length >= 3 && ACOES_MUTACAO.contains(p[2]))
                    || (p.length >= 4 && ACOES_MUTACAO.contains(p[3]));

            if (ehMutacao) {
                String alunoId = req.getParameter("alunoId");
                if ((alunoId == null || alunoId.isBlank()) && req.getParameter("peiId") != null)
                    alunoId = vinculoService.resolverAlunoIdPorPeiId(req.getParameter("peiId")).orElse(null);
                if ((alunoId == null || alunoId.isBlank()) && req.getParameter("peaId") != null)
                    alunoId = vinculoService.resolverAlunoIdPorPeaId(req.getParameter("peaId")).orElse(null);

                if ((alunoId == null || alunoId.isBlank()) && p.length >= 3 && !ACOES_MUTACAO.contains(p[2])) {
                    String docId = varOuSeg(req, "id", p[2]);
                    alunoId = vinculoService.resolverAlunoIdDoDocumento(p[1], docId).orElse(null);
                }

                if (alunoId != null && !alunoId.isBlank() && !vinculoService.usuarioLogadoTemVinculoComAlunoId(alunoId)) {
                    res.sendRedirect("/" + p[1] + "?erroVinculo="
                            + URLEncoder.encode("Modo Observação: você só pode visualizar documentos de estudantes sem vínculo.", StandardCharsets.UTF_8));
                    return false;
                }
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private String varOuSeg(HttpServletRequest req, String nome, String fallback) {
        Object attr = req.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        return (attr instanceof Map<?, ?> m && m.get(nome) != null) ? String.valueOf(m.get(nome)) : fallback;
    }
}
