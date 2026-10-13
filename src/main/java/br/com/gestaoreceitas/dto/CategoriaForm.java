package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Categoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formulário web de categoria (as regras de negócio ficam no CategoriaService). */
public class CategoriaForm {

    @NotBlank(message = "Informe o nome da categoria.")
    @Size(max = 80, message = "O nome deve ter no máximo 80 caracteres.")
    private String nome;

    @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")
    private String descricao;

    public static CategoriaForm de(Categoria categoria) {
        CategoriaForm form = new CategoriaForm();
        form.setNome(categoria.getNome());
        form.setDescricao(categoria.getDescricao());
        return form;
    }

    public CategoriaRequest paraRequisicao() {
        return new CategoriaRequest(nome, descricao);
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }
}
