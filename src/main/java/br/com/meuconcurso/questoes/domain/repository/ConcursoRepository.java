package br.com.meuconcurso.questoes.domain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import br.com.meuconcurso.questoes.domain.model.Concurso;

public interface ConcursoRepository extends JpaRepository<Concurso, Long>, JpaSpecificationExecutor<Concurso> {

    boolean existsByReferenciaIgnoreCase(String referencia);

    boolean existsByReferenciaIgnoreCaseAndIdNot(String referencia, Long id);
}
