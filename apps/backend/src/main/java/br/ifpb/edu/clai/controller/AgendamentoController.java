package br.ifpb.edu.clai.controller;

import java.time.LocalTime;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.ifpb.edu.clai.exception.AgendamentoInvalidoException;
import br.ifpb.edu.clai.model.Agendamento;
import br.ifpb.edu.clai.model.RelatorioAtendimento;
import br.ifpb.edu.clai.service.AgendamentoService;
import br.ifpb.edu.clai.service.AlunoService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/agendamentos")
public class AgendamentoController {
    @org.springframework.beans.factory.annotation.Autowired private br.ifpb.edu.clai.service.VinculoAcompanhamentoService vinculoAcompanhamentoService;

    private final AgendamentoService agendamentoService;
    private final AlunoService alunoService;

    public AgendamentoController(
            AgendamentoService agendamentoService,
            AlunoService alunoService) {

        this.agendamentoService = agendamentoService;
        this.alunoService = alunoService;
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("agendamento", new Agendamento());
        model.addAttribute("alunos", vinculoAcompanhamentoService.listarAlunosVinculadosUsuarioLogado());

        return "agendamentos/formulario";
    }

    @PostMapping("/salvar")
    public String salvar(
            @Valid @ModelAttribute("agendamento") Agendamento agendamento,
            BindingResult resultado,
            @RequestParam(defaultValue = "INDIVIDUAL") String tipoAtendimento,
            @RequestParam(required = false) java.util.List<String> alunosGrupoIds,
            Model model) {
        agendamento.setTipoAtendimento(tipoAtendimento);
        if ("GRUPO".equalsIgnoreCase(tipoAtendimento) && alunosGrupoIds != null && !alunosGrupoIds.isEmpty()) {
            agendamento.setAlunosIdsGrupo(alunosGrupoIds);
            if (agendamento.getAlunoId() == null || agendamento.getAlunoId().isBlank()) {
                agendamento.setAlunoId(alunosGrupoIds.get(0));
            }
        } else if (agendamento.getAlunoId() != null && !agendamento.getAlunoId().isBlank()) {
            agendamento.setAlunosIdsGrupo(java.util.List.of(agendamento.getAlunoId()));
        }

        if (resultado.hasErrors()) {
            model.addAttribute("alunos", vinculoAcompanhamentoService.listarAlunosVinculadosUsuarioLogado());
            return "agendamentos/formulario";
        }

        try {
            agendamentoService.salvar(agendamento);
        } catch (AgendamentoInvalidoException exception) {
            model.addAttribute("alunos", vinculoAcompanhamentoService.listarAlunosVinculadosUsuarioLogado());
            model.addAttribute("mensagemErro", exception.getMessage());
            return "agendamentos/formulario";
        }

        String mes = java.time.YearMonth.from(agendamento.getData()).toString();
        return "redirect:/atendimentos?mes=" + mes;
    }

    @GetMapping("/{id}")
    public String visualizar(
            @PathVariable String id,
            Model model) {

        Agendamento agendamento = agendamentoService.buscarPorId(id);

        model.addAttribute("agendamento", agendamento);
        model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento));
        model.addAttribute("aluno",
                alunoService.buscarPorId(agendamento.getAlunoId()).orElse(null));

        model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento));
        return "agendamentos/detalhes";
    }

    @GetMapping("/{id}/editar")
    public String editar(
            @PathVariable String id,
            Model model) {

        Agendamento agendamento = agendamentoService.buscarPorId(id);
        if (!vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento)) {
            return "redirect:/agendamentos/" + id + "?erroPermissao=1";
        }

        model.addAttribute("agendamento", agendamento);
        model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento));
        model.addAttribute("alunos", vinculoAcompanhamentoService.listarAlunosVinculadosUsuarioLogado());

        return "agendamentos/formulario";
    }

    @PostMapping("/{id}/editar")
    public String atualizar(
            @PathVariable String id,
            @Valid @ModelAttribute("agendamento") Agendamento agendamento,
            BindingResult resultado,
            Model model) {

        agendamento.setId(id);

        if (resultado.hasErrors()) {
            model.addAttribute("alunos", vinculoAcompanhamentoService.listarAlunosVinculadosUsuarioLogado());
            return "agendamentos/formulario";
        }

        try {
            agendamentoService.atualizar(id, agendamento);
        } catch (AgendamentoInvalidoException exception) {
            model.addAttribute("alunos", vinculoAcompanhamentoService.listarAlunosVinculadosUsuarioLogado());
            model.addAttribute("mensagemErro", exception.getMessage());
            return "agendamentos/formulario";
        }

        return "redirect:/atendimentos";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable String id) {
        Agendamento agendamento = agendamentoService.buscarPorId(id);
        if (!vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento)) {
            return "redirect:/agendamentos/" + id + "?erroPermissao=1";
        }
        if (!vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento)) {
            return "redirect:/agendamentos/" + id + "?erroPermissao=1";
        }
        agendamentoService.cancelar(id);

        return "redirect:/atendimentos";
    }

    @GetMapping("/{id}/finalizar")
    public String exibirFormularioFinalizacao(
            @PathVariable String id,
            Model model) {

        Agendamento agendamento = agendamentoService.buscarPorId(id);
        if (!vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento)) {
            return "redirect:/agendamentos/" + id + "?erroPermissao=1";
        }

        RelatorioAtendimento relatorio = new RelatorioAtendimento();
        relatorio.setAlunoId(agendamento.getAlunoId());
        relatorio.setDataAtendimento(agendamento.getData());
        relatorio.setProfissionalResponsavel(
                agendamento.getProfissionalResponsavel());
        relatorio.setModalidade(agendamento.getModalidade());

        model.addAttribute("agendamento", agendamento);
        model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento));
        java.util.List<br.ifpb.edu.clai.model.Aluno> participantes = new java.util.ArrayList<>();
        java.util.Set<String> idsPart = new java.util.LinkedHashSet<>();
        if (agendamento.getAlunoId() != null) idsPart.add(agendamento.getAlunoId());
        if (agendamento.getAlunosIdsGrupo() != null) idsPart.addAll(agendamento.getAlunosIdsGrupo());
        for (String pid : idsPart) alunoService.buscarPorId(pid).ifPresent(participantes::add);
        String nomesGrupo = participantes.stream().map(br.ifpb.edu.clai.model.Aluno::getNome).collect(java.util.stream.Collectors.joining(", "));
        model.addAttribute("aluno", participantes.isEmpty() ? null : participantes.get(0));
        model.addAttribute("participantesGrupo", participantes);
        model.addAttribute("nomesParticipantesGrupo", nomesGrupo);
        model.addAttribute("relatorio", relatorio);

        return "agendamentos/finalizar";
    }

    @PostMapping("/{id}/finalizar")
    public String finalizar(
            @PathVariable String id,
            @Valid @ModelAttribute("relatorio") RelatorioAtendimento relatorio,
            BindingResult resultado,
            @RequestParam(defaultValue = "false") boolean adicionarAAgenda,
            @RequestParam(required = false) LocalTime horaInicio,
            @RequestParam(required = false) LocalTime horaFim,
            @RequestParam(required = false) String cor,
            Model model) {

        Agendamento agendamento = agendamentoService.buscarPorId(id);
        if (!vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento)) {
            return "redirect:/agendamentos/" + id + "?erroPermissao=1";
        }

        model.addAttribute("adicionarAAgenda", adicionarAAgenda);
        model.addAttribute("horaInicio", horaInicio);
        model.addAttribute("horaFim", horaFim);
        model.addAttribute("cor", cor);


        if (resultado.hasErrors()) {
            model.addAttribute("agendamento", agendamento);
        model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento));
            model.addAttribute("aluno",
                    alunoService.buscarPorId(agendamento.getAlunoId()).orElse(null));
            return "agendamentos/finalizar";
        }

        try {
            agendamentoService.finalizar(
                    id, relatorio, adicionarAAgenda, horaInicio, horaFim, cor);
            if (adicionarAAgenda && relatorio.getDataProximoAcompanhamento() != null) {
                String mes = java.time.YearMonth
                        .from(relatorio.getDataProximoAcompanhamento()).toString();
                return "redirect:/atendimentos?mes=" + mes;
            }

            return "redirect:/atendimentos";

        } catch (AgendamentoInvalidoException exception) {
            model.addAttribute("agendamento", agendamento);
        model.addAttribute("podeEditar", vinculoAcompanhamentoService.usuarioPodeGerenciarAgendamento(agendamento));
            model.addAttribute("aluno",
                    alunoService.buscarPorId(agendamento.getAlunoId()).orElse(null));
            model.addAttribute("mensagemErro", exception.getMessage());
            return "agendamentos/finalizar";
        }
    }

}
