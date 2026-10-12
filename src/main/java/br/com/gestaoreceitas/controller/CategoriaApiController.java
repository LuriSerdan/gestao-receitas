package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.CategoriaRequest;
import br.com.gestaoreceitas.dto.CategoriaResponse;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API de categorias. Todos os endpoints exigem login;
 * POST, PUT e DELETE exigem também o token CSRF.
 */
@RestController
@RequestMapping("/api/categorias")
public class CategoriaApiController {

    private final CategoriaService categoriaService;

    public CategoriaApiController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    /** GET /api/categorias?nome=mas */
    @GetMapping
    public List<CategoriaResponse> listar(@RequestParam(required = false) String nome) {
        return categoriaService.listar(nome).stream().map(CategoriaResponse::de).toList();
    }

    @GetMapping("/{id}")
    public CategoriaResponse buscar(@PathVariable Long id) {
        return CategoriaResponse.de(categoriaService.buscarPorId(id));
    }

    /** 201 Created, com o endereço da nova categoria no cabeçalho Location. */
    @PostMapping
    public ResponseEntity<CategoriaResponse> criar(@Valid @RequestBody CategoriaRequest dados) {
        Categoria criada = categoriaService.criar(dados);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.getId()).toUri();
        return ResponseEntity.created(local).body(CategoriaResponse.de(criada));
    }

    @PutMapping("/{id}")
    public CategoriaResponse atualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest dados) {
        return CategoriaResponse.de(categoriaService.atualizar(id, dados));
    }

    /** 204 No Content; 409 se houver receitas na categoria. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        categoriaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
