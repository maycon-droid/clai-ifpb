package br.ifpb.edu.clai.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;

@Service
public class PresencaEquipeService {
    public static final ZoneId ZONA_BRASIL = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final ObjectProvider<SessionRegistry> sessionRegistryProvider;
    private final VinculoAcompanhamentoService vinculoService;
    private final UsuarioRepository usuarioRepository;

    public PresencaEquipeService(
            ObjectProvider<SessionRegistry> sessionRegistryProvider,
            VinculoAcompanhamentoService vinculoService,
            UsuarioRepository usuarioRepository) {
        this.sessionRegistryProvider = sessionRegistryProvider;
        this.vinculoService = vinculoService;
        this.usuarioRepository = usuarioRepository;
    }

    public void registrarAtividadeAtual() {
        vinculoService.obterUsuarioLogado().ifPresent(u -> {
            LocalDateTime agora = LocalDateTime.now(ZONA_BRASIL);
            if (u.getUltimoAcesso() == null || u.getUltimoAcesso().isBefore(agora.minusSeconds(30))) {
                u.setUltimoAcesso(agora);
                if ("AUSENTE".equalsIgnoreCase(u.getStatusPresenca())) {
                    u.setStatusPresenca("DISPONIVEL");
                }
                usuarioRepository.save(u);
            }
        });
    }

    public void registrarSaida(String login) {
        if (login == null || login.isBlank()) return;
        usuarioRepository.findAll().stream().filter(u -> u.getLogin() != null && u.getLogin().trim().equalsIgnoreCase(login.trim())).findFirst().ifPresent(u -> {
            u.setUltimoAcesso(LocalDateTime.now(ZONA_BRASIL));
            u.setStatusPresenca("AUSENTE");
            usuarioRepository.save(u);
        });
    }

    public Set<String> loginsOnlineAgora() {
        Set<String> ativos = new HashSet<>();
        vinculoService.obterUsuarioLogado().ifPresent(u -> {
            if (u.getLogin() != null) ativos.add(u.getLogin().trim().toLowerCase(Locale.ROOT));
        });
        SessionRegistry registry = sessionRegistryProvider.getIfAvailable();
        if (registry != null) {
            for (Object principal : registry.getAllPrincipals()) {
                List<SessionInformation> sessoes = registry.getAllSessions(principal, false);
                if (!sessoes.isEmpty()) {
                    if (principal instanceof UserDetails ud) {
                        ativos.add(ud.getUsername().trim().toLowerCase(Locale.ROOT));
                    } else if (principal != null) {
                        ativos.add(principal.toString().trim().toLowerCase(Locale.ROOT));
                    }
                }
            }
        }
        return ativos;
    }

    public boolean estaOnline(Usuario u, Set<String> loginsOnline) {
        if (u == null || u.getLogin() == null) return false;
        if ("AUSENTE".equalsIgnoreCase(u.getStatusPresenca())) return false;
        if (loginsOnline.contains(u.getLogin().trim().toLowerCase(Locale.ROOT))) return true;
        LocalDateTime agora = LocalDateTime.now(ZONA_BRASIL);
        return u.getUltimoAcesso() != null && u.getUltimoAcesso().isAfter(agora.minusMinutes(5));
    }

    public Map<String, String> descreverPresenca(Usuario u, Set<String> loginsOnline) {
        Map<String, String> info = new LinkedHashMap<>();
        boolean online = estaOnline(u, loginsOnline);
        info.put("online", String.valueOf(online));
        if (online) {
            String st = u.getStatusPresenca() != null ? u.getStatusPresenca().toUpperCase(Locale.ROOT) : "DISPONIVEL";
            switch (st) {
                case "EM_ATENDIMENTO" -> {
                    info.put("label", "● Online · Em atendimento");
                    info.put("bg", "#fef3c7");
                    info.put("color", "#b45309");
                    info.put("border", "#f59e0b");
                }
                case "EM_REUNIAO" -> {
                    info.put("label", "● Online · Em reunião");
                    info.put("bg", "#dbeafe");
                    info.put("color", "#1d4ed8");
                    info.put("border", "#2563eb");
                }
                default -> {
                    info.put("label", "● Online · Disponível");
                    info.put("bg", "#dcfce7");
                    info.put("color", "#166534");
                    info.put("border", "#16a34a");
                }
            }
            info.put("ultimoAcesso", "Ativo agora");
        } else {
            info.put("label", "● Offline");
            info.put("bg", "#f1f5f9");
            info.put("color", "#475569");
            info.put("border", "#94a3b8");
            info.put("ultimoAcesso", u != null && u.getUltimoAcesso() != null
                    ? u.getUltimoAcesso().format(FMT)
                    : "Sem registro ainda");
        }
        return info;
    }
}
