package br.ifpb.edu.clai.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import br.ifpb.edu.clai.model.Disciplina;

public interface DisciplinaRepository extends MongoRepository<Disciplina, String> {
    Optional<Disciplina> findByNomeIgnoreCase(String nome);
    List<Disciplina> findAllByOrderByNomeAsc();
}
