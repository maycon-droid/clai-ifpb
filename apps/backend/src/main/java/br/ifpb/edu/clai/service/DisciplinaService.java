package br.ifpb.edu.clai.service;

import java.util.List;
import org.springframework.stereotype.Service;
import br.ifpb.edu.clai.model.Disciplina;
import br.ifpb.edu.clai.repository.DisciplinaRepository;

@Service
public class DisciplinaService {

    private final DisciplinaRepository disciplinaRepository;

    private static final List<String> DISCIPLINAS_INICIAIS = List.of(
        "Algoritmos e Lógica de Programação",
        "Análise e Projeto de Sistemas",
        "Banco de Dados",
        "Cálculo Diferencial e Integral",
        "Desenvolvimento Web",
        "Engenharia de Software",
        "Estruturas de Dados",
        "Física Geral",
        "Língua Inglesa",
        "Língua Portuguesa e Redação",
        "Matemática Aplicada",
        "Programação Orientada a Objetos",
        "Química Geral",
        "Redes de Computadores",
        "Sistemas Operacionais"
    );

    public DisciplinaService(DisciplinaRepository disciplinaRepository) {
        this.disciplinaRepository = disciplinaRepository;
    }

    public List<Disciplina> listarTodasOrdenadas() {
        if (disciplinaRepository.count() == 0) {
            for (String nome : DISCIPLINAS_INICIAIS) {
                if (disciplinaRepository.findByNomeIgnoreCase(nome).isEmpty()) {
                    disciplinaRepository.save(new Disciplina(nome, "Geral / IFPB", "Sistema CLAI"));
                }
            }
        }
        return disciplinaRepository.findAllByOrderByNomeAsc();
    }

    public Disciplina registrarSeNaoExistir(String nome, String cursoRelacionado, String criadoPor) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome da disciplina é obrigatório.");
        }
        String nomeLimpo = nome.trim();
        return disciplinaRepository.findByNomeIgnoreCase(nomeLimpo)
            .orElseGet(() -> disciplinaRepository.save(
                new Disciplina(nomeLimpo,
                    (cursoRelacionado != null && !cursoRelacionado.isBlank()) ? cursoRelacionado.trim() : "Geral / IFPB",
                    (criadoPor != null && !criadoPor.isBlank()) ? criadoPor.trim() : "Docente IFPB")
            ));
    }
}
