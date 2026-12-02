package br.ifpb.edu.clai.listener;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.AfterSaveEvent;
import org.springframework.stereotype.Component;

import br.ifpb.edu.clai.model.Agendamento;
import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.AtividadeRecente;
import br.ifpb.edu.clai.model.EstudoDeCaso;
import br.ifpb.edu.clai.model.Pea;
import br.ifpb.edu.clai.model.Pei;
import br.ifpb.edu.clai.model.PlanoAcao;
import br.ifpb.edu.clai.model.Rai;
import br.ifpb.edu.clai.model.RelatorioAtendimento;
import br.ifpb.edu.clai.model.RelatorioObservacao;
import br.ifpb.edu.clai.model.RelatorioPeriodo;
import br.ifpb.edu.clai.model.StatusAgendamento;
import br.ifpb.edu.clai.repository.AgendamentoRepository;
import br.ifpb.edu.clai.repository.AlunoRepository;
import br.ifpb.edu.clai.repository.AtividadeRecenteRepository;
import br.ifpb.edu.clai.repository.EstudoDeCasoRepository;
import br.ifpb.edu.clai.repository.PeaRepository;
import br.ifpb.edu.clai.repository.PeiRepository;
import br.ifpb.edu.clai.repository.PlanoAcaoRepository;
import br.ifpb.edu.clai.repository.RaiRepository;
import br.ifpb.edu.clai.repository.RelatorioAtendimentoRepository;
import br.ifpb.edu.clai.repository.RelatorioObservacaoRepository;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import java.util.Locale;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Component
public class AtividadeSistemaListener extends AbstractMongoEventListener<Object> {

    private final AtividadeRecenteRepository atividadeRepository;
    private final AlunoRepository alunoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final RelatorioAtendimentoRepository relatorioAtendimentoRepository;
    private final EstudoDeCasoRepository estudoDeCasoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final RaiRepository raiRepository;
    private final PlanoAcaoRepository planoAcaoRepository;
    private final RelatorioObservacaoRepository relatorioObservacaoRepository;
    private final UsuarioRepository usuarioRepository;

    public AtividadeSistemaListener(
            @Lazy AtividadeRecenteRepository atividadeRepository,
            @Lazy AlunoRepository alunoRepository,
            @Lazy AgendamentoRepository agendamentoRepository,
            @Lazy RelatorioAtendimentoRepository relatorioAtendimentoRepository,
            @Lazy EstudoDeCasoRepository estudoDeCasoRepository,
            @Lazy PeiRepository peiRepository,
            @Lazy PeaRepository peaRepository,
            @Lazy RaiRepository raiRepository,
            @Lazy PlanoAcaoRepository planoAcaoRepository,
            @Lazy RelatorioObservacaoRepository relatorioObservacaoRepository,
            @Lazy UsuarioRepository usuarioRepository) {
        this.atividadeRepository = atividadeRepository;
        this.alunoRepository = alunoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.relatorioAtendimentoRepository = relatorioAtendimentoRepository;
        this.estudoDeCasoRepository = estudoDeCasoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.raiRepository = raiRepository;
        this.planoAcaoRepository = planoAcaoRepository;
        this.relatorioObservacaoRepository = relatorioObservacaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void popularHistoricoInicialSeVazio() {
        if (atividadeRepository.count() > 0) {
            return;
        }

        ZoneId zona = ZoneId.systemDefault();
        Map<String, String> nomesAlunos = alunoRepository.findAll().stream()
                .filter(a -> a.getId() != null)
                .collect(Collectors.toMap(
                        Aluno::getId,
                        a -> a.getNome() != null ? a.getNome() : "Estudante",
                        (a, b) -> a));

        Map<String, String> alunoPorPei = peiRepository.findAll().stream()
                .filter(p -> p.getId() != null && p.getAlunoId() != null)
                .collect(Collectors.toMap(Pei::getId, Pei::getAlunoId, (a, b) -> a));

        Map<String, String> peiPorPea = peaRepository.findAll().stream()
                .filter(p -> p.getId() != null && p.getPeiId() != null)
                .collect(Collectors.toMap(Pea::getId, Pea::getPeiId, (a, b) -> a));

        for (Aluno a : alunoRepository.findAll()) {
            registrar(
                    "Estudante Cadastrado",
                    a.getNome() != null ? a.getNome() : "Estudante",
                    "aluno",
                    "/icons/users.svg",
                    "/alunos/" + a.getId(),
                    extrairMomento(a.getId(), null, zona));
        }

        for (Agendamento ag : agendamentoRepository.findAll()) {
            String nome = nomesAlunos.getOrDefault(ag.getAlunoId(), "Estudante");
            registrarAgendamento(ag, nome, extrairMomento(ag.getId(), ag.getData(), zona));
        }

        for (RelatorioAtendimento r : relatorioAtendimentoRepository.findAll()) {
            String nome = nomesAlunos.getOrDefault(r.getAlunoId(), "Estudante");
            String titulo = (r.getTitulo() != null && !r.getTitulo().isBlank())
                    ? r.getTitulo()
                    : "Relatório de Atendimento";
            registrar(
                    titulo,
                    nome,
                    "relatorio",
                    "/icons/file-pen-line.svg",
                    "/relatorios-atendimento/" + r.getId(),
                    extrairMomento(r.getId(), r.getDataAtendimento(), zona));
        }

        for (EstudoDeCaso ec : estudoDeCasoRepository.findAll()) {
            String nome = nomesAlunos.getOrDefault(ec.getAlunoId(), "Estudante");
            registrar(
                    "Estudo de Caso",
                    nome,
                    "estudo",
                    "/icons/clipboard-list.svg",
                    "/estudos-de-caso/" + ec.getId(),
                    extrairMomento(ec.getId(), null, zona));
        }

        for (Pei p : peiRepository.findAll()) {
            String nome = nomesAlunos.getOrDefault(p.getAlunoId(), "Estudante");
            registrar(
                    "PEI Elaborado",
                    nome,
                    "pei",
                    "/icons/target.svg",
                    "/peis/" + p.getId(),
                    extrairMomento(p.getId(), null, zona));
        }

        for (Pea pea : peaRepository.findAll()) {
            String alunoId = alunoPorPei.get(pea.getPeiId());
            String nome = nomesAlunos.getOrDefault(alunoId, "Estudante");
            String titulo = (pea.getComponenteCurricular() != null && !pea.getComponenteCurricular().isBlank())
                    ? "PEA · " + pea.getComponenteCurricular()
                    : "PEA Elaborado";
            registrar(
                    titulo,
                    nome,
                    "pea",
                    "/icons/list-checks.svg",
                    "/peas/" + pea.getId(),
                    extrairMomento(pea.getId(), null, zona));
        }

        for (Rai rai : raiRepository.findAll()) {
            String peiId = peiPorPea.get(rai.getPeaId());
            String alunoId = peiId != null ? alunoPorPei.get(peiId) : null;
            String nome = nomesAlunos.getOrDefault(alunoId, "Estudante");
            registrar(
                    "RAI Registrado",
                    nome,
                    "rai",
                    "/icons/file-pen-line.svg",
                    "/rais/" + rai.getId(),
                    extrairMomento(rai.getId(), null, zona));
        }

        for (PlanoAcao pa : planoAcaoRepository.findAll()) {
            String nome = nomesAlunos.getOrDefault(pa.getAlunoId(), "Estudante");
            registrar(
                    "Plano de Ação",
                    nome,
                    "plano",
                    "/icons/file-chart.svg",
                    "/planos-acao/" + pa.getId(),
                    extrairMomento(pa.getId(), pa.getDataElaboracao(), zona));
        }

        for (RelatorioObservacao ro : relatorioObservacaoRepository.findAll()) {
            String nome = nomesAlunos.getOrDefault(ro.getAlunoId(), "Estudante");
            registrar(
                    "Relatório de Observação",
                    nome,
                    "observacao",
                    "/icons/eye.svg",
                    "/relatorios-observacao/" + ro.getId(),
                    extrairMomento(ro.getId(), ro.getDataObservacao(), zona));
        }
    }

    @Override
    public void onAfterSave(AfterSaveEvent<Object> event) {
        Object source = event.getSource();
        if (source == null || source instanceof AtividadeRecente) {
            return;
        }

        LocalDateTime agora = LocalDateTime.now();

        if (source instanceof Aluno a) {
            registrar(
                    "Cadastro de Estudante",
                    a.getNome() != null ? a.getNome() : "Estudante",
                    "aluno",
                    "/icons/users.svg",
                    "/alunos/" + a.getId(),
                    agora);
        } else if (source instanceof Agendamento ag) {
            String nome = buscarNomeAluno(ag.getAlunoId());
            registrarAgendamento(ag, nome, agora);
        } else if (source instanceof RelatorioAtendimento r) {
            String nome = buscarNomeAluno(r.getAlunoId());
            String titulo = (r.getTitulo() != null && !r.getTitulo().isBlank())
                    ? r.getTitulo()
                    : "Relatório de Atendimento";
            registrar(
                    titulo,
                    nome,
                    "relatorio",
                    "/icons/file-pen-line.svg",
                    "/relatorios-atendimento/" + r.getId(),
                    agora);
        } else if (source instanceof EstudoDeCaso ec) {
            String nome = buscarNomeAluno(ec.getAlunoId());
            registrar(
                    "Estudo de Caso Salvo",
                    nome,
                    "estudo",
                    "/icons/clipboard-list.svg",
                    "/estudos-de-caso/" + ec.getId(),
                    agora);
        } else if (source instanceof Pei p) {
            String nome = buscarNomeAluno(p.getAlunoId());
            registrar(
                    "PEI Salvo",
                    nome,
                    "pei",
                    "/icons/target.svg",
                    "/peis/" + p.getId(),
                    agora);
        } else if (source instanceof Pea pea) {
            String nome = buscarNomeAlunoPorPei(pea.getPeiId());
            String titulo = (pea.getComponenteCurricular() != null && !pea.getComponenteCurricular().isBlank())
                    ? "PEA · " + pea.getComponenteCurricular()
                    : "PEA Salvo";
            registrar(
                    titulo,
                    nome,
                    "pea",
                    "/icons/list-checks.svg",
                    "/peas/" + pea.getId(),
                    agora);
        } else if (source instanceof Rai rai) {
            String nome = buscarNomeAlunoPorPea(rai.getPeaId());
            registrar(
                    "RAI Salvo",
                    nome,
                    "rai",
                    "/icons/file-pen-line.svg",
                    "/rais/" + rai.getId(),
                    agora);
        } else if (source instanceof PlanoAcao pa) {
            String nome = buscarNomeAluno(pa.getAlunoId());
            registrar(
                    "Plano de Ação Salvo",
                    nome,
                    "plano",
                    "/icons/file-chart.svg",
                    "/planos-acao/" + pa.getId(),
                    agora);
        } else if (source instanceof RelatorioObservacao ro) {
            String nome = buscarNomeAluno(ro.getAlunoId());
            registrar(
                    "Relatório de Observação Salvo",
                    nome,
                    "observacao",
                    "/icons/eye.svg",
                    "/relatorios-observacao/" + ro.getId(),
                    agora);
        } else if (source instanceof RelatorioPeriodo rp) {
            String fmt = "SLIDES".equalsIgnoreCase(rp.getFormatoInicial()) ? "Slides" : "PDF";
            String desc = (rp.isAnonimizado() ? "Modo Anonimizado (LGPD)" : "Modo Identificado") + " · " + fmt;
            String link = "/relatorios-periodo/" + rp.getId() + ("SLIDES".equalsIgnoreCase(rp.getFormatoInicial()) ? "/slides" : "/pdf");
            registrar(rp.getTitulo() != null ? rp.getTitulo() : "Relatório Institucional Gerado", desc, "relatorio-periodo", "/icons/file-chart.svg", link, agora);
        }
    }

    private void registrarAgendamento(Agendamento ag, String nomeAluno, LocalDateTime momento) {
        StatusAgendamento status = ag.getStatus() != null ? ag.getStatus() : StatusAgendamento.AGENDADO;
        String modalidade = (ag.getModalidade() != null && !ag.getModalidade().isBlank())
                ? " (" + ag.getModalidade() + ")"
                : "";

        String titulo;
        String tipo;
        if (status == StatusAgendamento.CANCELADO) {
            titulo = "Atendimento Cancelado" + modalidade;
            tipo = "cancelado";
        } else if (status == StatusAgendamento.REALIZADO) {
            titulo = "Atendimento Finalizado" + modalidade;
            tipo = "realizado";
        } else {
            titulo = "Atendimento Agendado" + modalidade;
            tipo = "agendamento";
        }

        registrar(
                titulo,
                nomeAluno,
                tipo,
                "/icons/calendar-clock.svg",
                "/agendamentos/" + ag.getId(),
                momento);
    }

    private void registrar(String titulo, String descricao, String tipo, String icone, String link, LocalDateTime momento) {
        String autor = obterNomeUsuarioAutenticado();
        String descricaoFinal = (autor != null && !autor.isBlank() && (descricao == null || !descricao.contains(" · por ")))
                ? (descricao != null && !descricao.isBlank() ? descricao + " · por " + autor : "Registrado por " + autor)
                : descricao;
        AtividadeRecente item = new AtividadeRecente(null, titulo, descricaoFinal, tipo, icone, link, momento);
        atividadeRepository.save(item);
    }

    private String obterNomeUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        String login = auth.getName().trim().toLowerCase(Locale.ROOT);
        return usuarioRepository.findByLogin(login)
                .map(u -> u.getNome())
                .orElse(auth.getName());
    }

    private String buscarNomeAluno(String alunoId) {
        if (alunoId == null || alunoId.isBlank()) {
            return "Estudante";
        }
        return alunoRepository.findById(alunoId)
                .map(a -> a.getNome() != null ? a.getNome() : "Estudante")
                .orElse("Estudante");
    }

    private String buscarNomeAlunoPorPei(String peiId) {
        if (peiId == null || peiId.isBlank()) {
            return "Estudante";
        }
        return peiRepository.findById(peiId)
                .map(p -> buscarNomeAluno(p.getAlunoId()))
                .orElse("Estudante");
    }

    private String buscarNomeAlunoPorPea(String peaId) {
        if (peaId == null || peaId.isBlank()) {
            return "Estudante";
        }
        return peaRepository.findById(peaId)
                .map(pea -> buscarNomeAlunoPorPei(pea.getPeiId()))
                .orElse("Estudante");
    }

    private LocalDateTime extrairMomento(String mongoId, LocalDate fallback, ZoneId zona) {
        if (mongoId != null && mongoId.length() >= 8) {
            try {
                long epochSeconds = Long.parseLong(mongoId.substring(0, 8), 16);
                return LocalDateTime.ofInstant(Instant.ofEpochSecond(epochSeconds), zona);
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback != null ? fallback.atStartOfDay() : LocalDateTime.now(zona);
    }
}
