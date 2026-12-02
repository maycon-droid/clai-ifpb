package br.ifpb.edu.clai.controller;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.Model;

import br.ifpb.edu.clai.model.Agendamento;
import br.ifpb.edu.clai.model.Aluno;
import br.ifpb.edu.clai.model.EstudoDeCaso;
import br.ifpb.edu.clai.model.Pea;
import br.ifpb.edu.clai.model.Pei;
import br.ifpb.edu.clai.model.PlanoAcao;
import br.ifpb.edu.clai.model.Rai;
import br.ifpb.edu.clai.model.RelatorioAtendimento;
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
import br.ifpb.edu.clai.repository.RelatorioPeriodoRepository;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import br.ifpb.edu.clai.service.UsuarioService;
import br.ifpb.edu.clai.service.PresencaEquipeService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HomeControllerTest {
    private UsuarioRepository usuarioRepository;

    private AlunoRepository alunoRepository;
    private AgendamentoRepository agendamentoRepository;
    private RelatorioAtendimentoRepository relatorioAtendimentoRepository;
    private EstudoDeCasoRepository estudoDeCasoRepository;
    private PeiRepository peiRepository;
    private PeaRepository peaRepository;
    private RaiRepository raiRepository;
    private PlanoAcaoRepository planoAcaoRepository;
    private RelatorioObservacaoRepository relatorioObservacaoRepository;
    private AtividadeRecenteRepository atividadeRecenteRepository;
    private RelatorioPeriodoRepository relatorioPeriodoRepository;
    private Model model;
    private HomeController controller;
    private UsuarioService usuarioService;
    private PresencaEquipeService presencaEquipeService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        alunoRepository = mock(AlunoRepository.class);
        agendamentoRepository = mock(AgendamentoRepository.class);
        relatorioAtendimentoRepository = mock(RelatorioAtendimentoRepository.class);
        estudoDeCasoRepository = mock(EstudoDeCasoRepository.class);
        peiRepository = mock(PeiRepository.class);
        peaRepository = mock(PeaRepository.class);
        raiRepository = mock(RaiRepository.class);
        planoAcaoRepository = mock(PlanoAcaoRepository.class);
        relatorioObservacaoRepository = mock(RelatorioObservacaoRepository.class);
        atividadeRecenteRepository = mock(AtividadeRecenteRepository.class);
        relatorioPeriodoRepository = mock(RelatorioPeriodoRepository.class);
        model = mock(Model.class);
        usuarioService = mock(UsuarioService.class);
        presencaEquipeService = mock(PresencaEquipeService.class);

        controller = new HomeController(
        usuarioRepository,
        usuarioService,
        alunoRepository,
        agendamentoRepository,
        relatorioAtendimentoRepository,
        estudoDeCasoRepository,
        peiRepository,
        peaRepository,
        raiRepository,
        planoAcaoRepository,
        relatorioObservacaoRepository,
        atividadeRecenteRepository,
        relatorioPeriodoRepository,
        presencaEquipeService
        );
    }

    @Test
    void deveExibirDashboardComIndicadoresReais() {
        Aluno a1 = new Aluno();
        a1.setId("aluno-1");
        a1.setNome("Lucas");

        Aluno a2 = new Aluno();
        a2.setId("aluno-2");
        a2.setNome("Maria");

        Agendamento ag1 = new Agendamento();
        ag1.setStatus(StatusAgendamento.AGENDADO);

        Agendamento ag2 = new Agendamento();
        ag2.setStatus(StatusAgendamento.REALIZADO);

        Pei pei = new Pei();
        pei.setAlunoId("aluno-1");

        RelatorioAtendimento rel = new RelatorioAtendimento();
        rel.setNecessitaAcompanhamento(true);
        rel.setDataProximoAcompanhamento(LocalDate.now().plusDays(2));

        when(alunoRepository.findAll()).thenReturn(List.of(a1, a2));
        when(agendamentoRepository.findAll()).thenReturn(List.of(ag1, ag2));
        when(relatorioAtendimentoRepository.findAll()).thenReturn(List.of(rel));
        when(peiRepository.findAll()).thenReturn(List.of(pei));
        when(estudoDeCasoRepository.findAll()).thenReturn(List.of(new EstudoDeCaso(), new EstudoDeCaso(), new EstudoDeCaso()));
        when(peaRepository.findAll()).thenReturn(List.of(new Pea(), new Pea()));
        when(raiRepository.findAll()).thenReturn(List.of(new Rai()));
        when(planoAcaoRepository.findAll()).thenReturn(List.of(new PlanoAcao()));
        when(relatorioObservacaoRepository.findAll()).thenReturn(List.of());
        when(atividadeRecenteRepository.findTop50ByOrderByDataHoraDesc()).thenReturn(List.of());

        String view = controller.inicio(model);

        assertEquals("home", view);
        verify(model).addAttribute("totalAlunos", 2L);
        verify(model).addAttribute("atendimentosAgendados", 1L);
        verify(model).addAttribute("atendimentosRealizados", 1L);
        verify(model).addAttribute("atendimentosCancelados", 0L);
        verify(model).addAttribute("totalDocumentosPedagogicos", 8L);
        verify(model).addAttribute("alunosSemPei", 1L);
        verify(model).addAttribute("retornosProximosOuVencidos", 1L);
        verify(model).addAttribute("totalPendenciasUrgentes", 2L);
    }

    @Test
    void deveExibirZeroQuandoNaoExistiremRegistros() {
        when(alunoRepository.findAll()).thenReturn(List.of());
        when(agendamentoRepository.findAll()).thenReturn(List.of());
        when(relatorioAtendimentoRepository.findAll()).thenReturn(List.of());
        when(peiRepository.findAll()).thenReturn(List.of());
        when(estudoDeCasoRepository.findAll()).thenReturn(List.of());
        when(peaRepository.findAll()).thenReturn(List.of());
        when(raiRepository.findAll()).thenReturn(List.of());
        when(planoAcaoRepository.findAll()).thenReturn(List.of());
        when(relatorioObservacaoRepository.findAll()).thenReturn(List.of());
        when(atividadeRecenteRepository.findTop50ByOrderByDataHoraDesc()).thenReturn(List.of());

        String view = controller.inicio(model);

        assertEquals("home", view);
        verify(model).addAttribute("totalAlunos", 0L);
        verify(model).addAttribute("totalPendenciasUrgentes", 0L);
    }
}
