package br.ifpb.edu.clai.service;

import java.util.List;
import org.springframework.stereotype.Service;
import br.ifpb.edu.clai.model.NotificacaoClai;
import br.ifpb.edu.clai.repository.NotificacaoClaiRepository;

@Service
public class NotificacaoClaiService {

    private final NotificacaoClaiRepository repository;

    public NotificacaoClaiService(NotificacaoClaiRepository repository) {
        this.repository = repository;
    }

    public NotificacaoClai registrar(String tipo, String titulo, String mensagem,
                                     String autorNome, String autorPapel,
                                     String alunoId, String alunoNome, String linkDestino) {
        NotificacaoClai n = new NotificacaoClai(tipo, titulo, mensagem, autorNome, autorPapel, alunoId, alunoNome, linkDestino);
        return repository.save(n);
    }

    public List<NotificacaoClai> listarRecentes() {
        return repository.findTop30ByOrderByDataHoraDesc();
    }

    public long contarNaoLidas() {
        return repository.countByLidaFalse();
    }

    public void marcarComoLida(String id) {
        repository.findById(id).ifPresent(n -> {
            n.setLida(true);
            repository.save(n);
        });
    }

    public void marcarComoLidaEConcluida(String id) {
        repository.findById(id).ifPresent(n -> {
            n.setLida(true);
            n.setConcluida(true);
            repository.save(n);
        });
    }

    public void marcarTodasComoLidas() {
        List<NotificacaoClai> naoLidas = repository.findByLidaFalse();
        for (NotificacaoClai n : naoLidas) {
            n.setLida(true);
        }
        repository.saveAll(naoLidas);
    }
}
