package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.model.CargaInicial;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CargaInicialRepository;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carga inicial idempotente de categorias e ingredientes.
 *
 * Cada carga é identificada por uma chave e executada uma única vez
 * (registrada na tabela cargas_iniciais). Dentro da carga, itens cujo nome
 * já existe são ignorados, para não conflitar com cadastros feitos antes.
 */
@Service
public class CargaInicialService {

    public record CategoriaInicial(String nome, String descricao) {
    }

    public record IngredienteInicial(String nome, UnidadeMedida unidade, String quantidadeCompra, String precoCompra) {
    }

    private final CargaInicialRepository cargaInicialRepository;
    private final CategoriaRepository categoriaRepository;
    private final IngredienteRepository ingredienteRepository;

    public CargaInicialService(CargaInicialRepository cargaInicialRepository,
                               CategoriaRepository categoriaRepository,
                               IngredienteRepository ingredienteRepository) {
        this.cargaInicialRepository = cargaInicialRepository;
        this.categoriaRepository = categoriaRepository;
        this.ingredienteRepository = ingredienteRepository;
    }

    /**
     * @return quantidade de categorias inseridas, ou -1 se a carga já havia sido executada
     */
    @Transactional
    public int carregarCategorias(String chave, List<CategoriaInicial> categorias) {
        if (cargaInicialRepository.existsByChave(chave)) {
            return -1;
        }
        int inseridas = 0;
        for (CategoriaInicial item : categorias) {
            if (!categoriaRepository.existsByNomeIgnoreCase(item.nome())) {
                categoriaRepository.save(new Categoria(item.nome(), item.descricao()));
                inseridas++;
            }
        }
        cargaInicialRepository.save(new CargaInicial(chave));
        return inseridas;
    }

    /**
     * @return quantidade de ingredientes inseridos, ou -1 se a carga já havia sido executada
     */
    @Transactional
    public int carregarIngredientes(String chave, List<IngredienteInicial> ingredientes) {
        if (cargaInicialRepository.existsByChave(chave)) {
            return -1;
        }
        int inseridos = 0;
        for (IngredienteInicial item : ingredientes) {
            if (!ingredienteRepository.existsByNomeIgnoreCase(item.nome())) {
                ingredienteRepository.save(new Ingrediente(item.nome(), item.unidade(),
                        new BigDecimal(item.precoCompra()), new BigDecimal(item.quantidadeCompra()), true));
                inseridos++;
            }
        }
        cargaInicialRepository.save(new CargaInicial(chave));
        return inseridos;
    }
}
