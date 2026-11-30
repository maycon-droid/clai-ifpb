package br.ifpb.edu.clai.repository;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import br.ifpb.edu.clai.model.RelatorioPeriodo;

public interface RelatorioPeriodoRepository extends MongoRepository<RelatorioPeriodo, String> {
    List<RelatorioPeriodo> findTop20ByOrderByDataGeracaoDesc();
}
