package br.ifpb.edu.clai.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.ifpb.edu.clai.model.Agendamento;
import br.ifpb.edu.clai.model.StatusAgendamento;

public interface AgendamentoRepository extends MongoRepository<Agendamento, String> {

    List<Agendamento> findByDataAndProfissionalResponsavelAndStatusNot(
            LocalDate data,
            String profissionalResponsavel,
            StatusAgendamento status);

    List<Agendamento> findByDataAndAlunoIdAndStatusNot(
            LocalDate data,
            String alunoId,
            StatusAgendamento status);

    @org.springframework.data.mongodb.repository.Query(
            value = "{ 'data': { '$gte': ?0, '$lte': ?1 } }",
            sort = "{ 'data': 1, 'horaInicio': 1 }")
    List<Agendamento> findByDataGreaterThanEqualAndDataLessThanEqualOrderByDataAscHoraInicioAsc(
            LocalDate inicio,
            LocalDate fim);

    List<Agendamento> findByDataOrderByHoraInicioAsc(LocalDate data);
}
