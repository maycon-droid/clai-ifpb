package br.ifpb.edu.clai.config;

import br.ifpb.edu.clai.model.PerfilUsuario;
import br.ifpb.edu.clai.model.Usuario;
import br.ifpb.edu.clai.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
public class ClaiUsuariosSeederConfig {

    private static final Logger log = LoggerFactory.getLogger(ClaiUsuariosSeederConfig.class);

    public record ContaTeste(
            String nome,
            String email,
            String senha,
            String cargo,
            String siape,
            String telefone,
            PerfilUsuario perfil
    ) {}

    public static final List<ContaTeste> CONTAS_TESTE = List.of(
            new ContaTeste(
                    "Claiviane Pereira",
                    "claiviane@email.com",
                    "Clai@2026",
                    "Coordenadora e Psicopedagoga · CLAI",
                    "1849201",
                    "(83) 99104-2026",
                    PerfilUsuario.EDICAO
            ),
            new ContaTeste(
                    "Claivertson Mendes",
                    "claivertson@email.com",
                    "Clai@2026",
                    "Psicólogo Educacional · CLAI",
                    "2194830",
                    "(83) 99218-2026",
                    PerfilUsuario.EDICAO
            ),
            new ContaTeste(
                    "Clailton Nóbrega",
                    "clailton@email.com",
                    "Clai@2026",
                    "Assistente Social · CLAI",
                    "3051742",
                    "(83) 99345-2026",
                    PerfilUsuario.EDICAO
            )
    );

    @Bean
    public ApplicationRunner seedUsuariosTesteClai(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            for (ContaTeste conta : CONTAS_TESTE) {
                usuarioRepository.findByLogin(conta.email()).ifPresentOrElse(
                        existente -> {
                            boolean alterado = false;
                            if (existente.getCargo() == null || existente.getCargo().isBlank()) {
                                existente.setCargo(conta.cargo());
                                alterado = true;
                            }
                            if (existente.getTipoVinculo() == null) {
                                existente.setTipoVinculo("SERVIDOR_CLAI");
                                alterado = true;
                            }
                            if (existente.getStatusPresenca() == null) {
                                existente.setStatusPresenca("ONLINE");
                                alterado = true;
                            }
                            if (existente.getStatusAprovacao() == null) {
                                existente.setStatusAprovacao("APROVADO");
                                alterado = true;
                            }
                            if (alterado) {
                                usuarioRepository.save(existente);
                            }
                        },
                        () -> {
                            Usuario novo = new Usuario();
                            novo.setNome(conta.nome());
                            novo.setLogin(conta.email());
                            novo.setSenhaHash(passwordEncoder.encode(conta.senha()));
                            novo.setPerfil(conta.perfil());
                            novo.setAtivo(true);
                            novo.setTipoVinculo("SERVIDOR_CLAI");
                            novo.setCargo(conta.cargo());
                            novo.setMatriculaSiape(conta.siape());
                            novo.setTelefone(conta.telefone());
                            novo.setStatusPresenca("ONLINE");
                            novo.setStatusAprovacao("APROVADO");
                            novo.setUltimoAcesso(LocalDateTime.now());
                            usuarioRepository.save(novo);
                            log.info("Conta de teste CLAI criada no MongoDB: {} ({})", conta.nome(), conta.email());
                        }
                );
            }
        };
    }
}
