package br.com.meuconcurso.simulados.domain.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.simulados.domain.model.RespostaAlternativa;

public interface RespostaAlternativaRepository extends JpaRepository<RespostaAlternativa, Long> {

    @Query("select ra from RespostaAlternativa ra where ra.resposta.id in :idsResposta")
    List<RespostaAlternativa> listarDasRespostas(Collection<Long> idsResposta);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("delete from RespostaAlternativa ra where ra.resposta.id = :idResposta")
    int removerDaResposta(Long idResposta);
}
