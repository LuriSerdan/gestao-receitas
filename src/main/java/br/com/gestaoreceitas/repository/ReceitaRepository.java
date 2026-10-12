package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Receita;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório de receitas. Nesta etapa é usado apenas para verificar vínculos
 * de categorias; as consultas de receitas entram na etapa de receitas.
 */
public interface ReceitaRepository extends JpaRepository<Receita, Long> {

    long countByCategoriaId(Long categoriaId);
}
