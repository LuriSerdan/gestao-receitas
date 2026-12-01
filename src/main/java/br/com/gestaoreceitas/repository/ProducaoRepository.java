package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Producao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProducaoRepository extends JpaRepository<Producao, Long> {

    /** Todas as produções com a receita, das mais recentes para as mais antigas. */
    @Query("select p from Producao p join fetch p.receita order by p.dataProducao desc, p.id desc")
    List<Producao> listarComReceita();

    long countByReceitaId(Long receitaId);
}
