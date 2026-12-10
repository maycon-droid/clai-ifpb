package br.ifpb.edu.clai.repository;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import br.ifpb.edu.clai.model.NotificacaoClai;

public interface NotificacaoClaiRepository extends MongoRepository<NotificacaoClai, String> {
    List<NotificacaoClai> findTop30ByOrderByDataHoraDesc();
    long countByLidaFalse();
    List<NotificacaoClai> findByLidaFalse();
}
