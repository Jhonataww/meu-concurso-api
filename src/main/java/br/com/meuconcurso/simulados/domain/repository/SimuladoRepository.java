package br.com.meuconcurso.simulados.domain.repository;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.simulados.domain.model.Simulado;
import br.com.meuconcurso.simulados.domain.model.StatusSimulado;

public interface SimuladoRepository extends JpaRepository<Simulado, Long> {

    Page<Simulado> findByStatus(StatusSimulado status, Pageable pageable);

    @Query("""
            select s from Simulado s
            where s.status = br.com.meuconcurso.simulados.domain.model.StatusSimulado.PUBLICADO
              and (s.disponivelInicio is null or s.disponivelInicio <= :agora)
              and (s.disponivelFim is null or s.disponivelFim >= :agora)
            """)
    Page<Simulado> listarDisponiveis(Instant agora, Pageable pageable);
}
