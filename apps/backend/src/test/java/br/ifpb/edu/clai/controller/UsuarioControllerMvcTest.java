package br.ifpb.edu.clai.controller;

import br.ifpb.edu.clai.model.PerfilUsuario;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import br.ifpb.edu.clai.service.UsuarioService;
import br.ifpb.edu.clai.service.VinculoAcompanhamentoService;
import br.ifpb.edu.clai.service.PresencaEquipeService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UsuarioController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "clai.usuarios.admin.enabled=true")
class UsuarioControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private VinculoAcompanhamentoService vinculoAcompanhamentoService;

    @MockitoBean
    private PresencaEquipeService presencaEquipeService;

    @Test
    void deveRenderizarListagemDeUsuarios() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setId("u1");
        usuario.setNome("Ana");
        usuario.setLogin("ana");
        usuario.setPerfil(PerfilUsuario.EDICAO);
        usuario.setAtivo(true);

        when(usuarioService.listarTodos())
                .thenReturn(List.of(usuario));

        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/lista"))
                .andExpect(model().attribute("equipeClai", hasSize(1)))
                .andExpect(model().attribute("pendentes", empty()))
                .andExpect(content().string(
                        containsString("Equipe CLAI")))
                .andExpect(content().string(
                        containsString("Ana")));
    }

    @Test
    void deveRenderizarFormularioDeCadastro() throws Exception {
        mockMvc.perform(get("/usuarios/novo"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/form"))
                .andExpect(content().string(
                        containsString("Cadastrar usuário")))
                .andExpect(content().string(
                        containsString("EDICAO")))
                .andExpect(content().string(
                        containsString("CONSULTA")));
    }

    @Test
    void deveRenderizarFormularioDeEdicao() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setId("u1");
        usuario.setNome("Ana Silva");
        usuario.setLogin("ana");
        usuario.setPerfil(PerfilUsuario.EDICAO);
        usuario.setAtivo(true);

        when(usuarioService.buscarPorId("u1"))
                .thenReturn(Optional.of(usuario));

        mockMvc.perform(get("/usuarios/u1/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/editar"))
                .andExpect(content().string(
                        containsString("Editar usuário")))
                .andExpect(content().string(
                        containsString("Ana Silva")));
    }

    @Test
    void deveAceitarSolicitacaoDeAcesso() throws Exception {
        mockMvc.perform(post("/usuarios/u1/aceitar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));

        verify(usuarioService).aceitarSolicitacao("u1");
    }

    @Test
    void deveExibirMensagemQuandoNaoExistiremUsuarios()
            throws Exception {

        when(usuarioService.listarTodos())
                .thenReturn(List.of());

        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/lista"))
                .andExpect(model().attribute("pendentes", empty()))
                .andExpect(model().attribute("equipeClai", empty()))
                .andExpect(model().attribute("docentes", empty()))
                .andExpect(model().attribute("coordenadores", empty()))
                .andExpect(model().attribute(
                        "profissionaisExternos", empty()))
                .andExpect(model().attribute("responsaveis", empty()))
                .andExpect(model().attribute(
                        "alunosVinculados", empty()))
                .andExpect(content().string(
                        containsString(
                                "Não há solicitações pendentes no momento.")));
    }

    @Test
    void deveCadastrarUsuarioComDadosValidos() throws Exception {
        mockMvc.perform(post("/usuarios/salvar")
                .param("nome", "Ana")
                .param("login", "ana")
                .param("senha", "senhaSegura123")
                .param("perfil", "EDICAO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));

        verify(usuarioService).cadastrar(
                "Ana",
                "ana",
                "senhaSegura123",
                PerfilUsuario.EDICAO
        );
    }

    @Test
    void naoDeveCadastrarUsuarioComNomeVazio() throws Exception {
        mockMvc.perform(post("/usuarios/salvar")
                .param("nome", "")
                .param("login", "ana")
                .param("senha", "senhaSegura123")
                .param("perfil", "EDICAO"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/form"))
                .andExpect(model().attributeHasFieldErrors(
                        "form", "nome"));

        verifyNoInteractions(usuarioService);
    }
}