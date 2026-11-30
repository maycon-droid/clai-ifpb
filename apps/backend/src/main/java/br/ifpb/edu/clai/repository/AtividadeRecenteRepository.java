package br.ifpb.edu.clai.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.ifpb.edu.clai.model.AtividadeRecente;

public interface AtividadeRecenteRepository extends MongoRepository<AtividadeRecente, String> {

    List<AtividadeRecente> findTop6ByOrderByDataHoraDesc();

    List<AtividadeRecente> findTop50ByOrderByDataHoraDesc();
}
