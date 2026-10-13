package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.CategoriaRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Regras de negócio de categorias. */
@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ReceitaRepository receitaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ReceitaRepository receitaRepository) {
        this.categoriaRepository = categoriaRepository;
        this.receitaRepository = receitaRepository;
    }

    /** Lista todas as categorias ou filtra pelo nome (parcial, sem diferenciar maiúsculas). */
    @Transactional(readOnly = true)
    public List<Categoria> listar(String nome) {
        String filtro = Textos.opcional(nome);
        return filtro == null
                ? categoriaRepository.findAllByOrderByNomeAsc()
                : categoriaRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(filtro);
    }

    @Transactional(readOnly = true)
    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    @Transactional
    public Categoria criar(CategoriaRequest dados) {
        String nome = Textos.normalizarNome(dados.nome());
        if (categoriaRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoDuplicadoException("nome", "Já existe uma categoria com este nome.");
        }
        return categoriaRepository.save(new Categoria(nome, Textos.opcional(dados.descricao())));
    }

    @Transactional
    public Categoria atualizar(Long id, CategoriaRequest dados) {
        Categoria categoria = buscarPorId(id);
        String nome = Textos.normalizarNome(dados.nome());
        if (categoriaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoDuplicadoException("nome", "Já existe uma categoria com este nome.");
        }
        categoria.setNome(nome);
        categoria.setDescricao(Textos.opcional(dados.descricao()));
        return categoria;
    }

    /** Exclui a categoria, desde que nenhuma receita esteja vinculada a ela. */
    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarPorId(id);
        long receitas = receitaRepository.countByCategoriaId(id);
        if (receitas > 0) {
            throw new ConflitoException("A categoria possui " + receitas + " receita(s) vinculada(s). "
                    + "Mova essas receitas para outra categoria antes de excluir.");
        }
        categoriaRepository.delete(categoria);
    }

    /** Quantidade de receitas de cada categoria (categorias sem receitas não aparecem no mapa). */
    @Transactional(readOnly = true)
    public Map<Long, Long> contarReceitasPorCategoria() {
        Map<Long, Long> contagem = new HashMap<>();
        for (Object[] linha : receitaRepository.contarPorCategoria()) {
            contagem.put((Long) linha[0], ((Number) linha[1]).longValue());
        }
        return contagem;
    }
}
