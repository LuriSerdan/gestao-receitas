package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.ReceitaIngrediente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceitaIngredienteRepository extends JpaRepository<ReceitaIngrediente, Long> {

    /** Quantidade de receitas que usam o ingrediente (cada receita tem o ingrediente no máximo uma vez). */
    long countByIngredienteId(Long ingredienteId);

    /** Quantidade de itens de receita que usam a medida caseira. */
    long countByMedidaId(Long medidaId);
}
