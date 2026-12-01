package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Formulário web de ingrediente (as regras de negócio ficam no IngredienteService). */
public class IngredienteForm {

    @NotBlank(message = "Informe o nome do ingrediente.")
    @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
    private String nome;

    @NotNull(message = "Selecione a unidade de medida.")
    private UnidadeMedida unidadeMedida;

    @NotNull(message = "Informe o preço de compra.")
    @DecimalMin(value = "0.0", inclusive = false, message = "O preço de compra deve ser maior que zero.")
    @Digits(integer = 10, fraction = 2, message = "Use no máximo 2 casas decimais.")
    private BigDecimal precoCompra;

    @NotNull(message = "Informe a quantidade correspondente ao preço.")
    @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade de compra deve ser maior que zero.")
    @Digits(integer = 9, fraction = 3, message = "Use no máximo 3 casas decimais.")
    private BigDecimal quantidadeCompra;

    @DecimalMin(value = "0.0", message = "O estoque não pode ser negativo.")
    @Digits(integer = 9, fraction = 3, message = "Use no máximo 3 casas decimais.")
    private BigDecimal estoqueAtual;

    @DecimalMin(value = "0.0", message = "O estoque mínimo não pode ser negativo.")
    @Digits(integer = 9, fraction = 3, message = "Use no máximo 3 casas decimais.")
    private BigDecimal estoqueMinimo;

    public static IngredienteForm de(Ingrediente ingrediente) {
        IngredienteForm form = new IngredienteForm();
        form.setNome(ingrediente.getNome());
        form.setUnidadeMedida(ingrediente.getUnidadeMedida());
        form.setPrecoCompra(ingrediente.getPrecoCompra());
        form.setQuantidadeCompra(ingrediente.getQuantidadeCompra());
        form.setEstoqueAtual(ingrediente.getEstoqueAtual());
        form.setEstoqueMinimo(ingrediente.getEstoqueMinimo());
        return form;
    }

    public IngredienteRequest paraRequisicao() {
        return new IngredienteRequest(nome, unidadeMedida, precoCompra, quantidadeCompra, estoqueAtual,
                estoqueMinimo);
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public UnidadeMedida getUnidadeMedida() {
        return unidadeMedida;
    }

    public void setUnidadeMedida(UnidadeMedida unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }

    public BigDecimal getPrecoCompra() {
        return precoCompra;
    }

    public void setPrecoCompra(BigDecimal precoCompra) {
        this.precoCompra = precoCompra;
    }

    public BigDecimal getQuantidadeCompra() {
        return quantidadeCompra;
    }

    public void setQuantidadeCompra(BigDecimal quantidadeCompra) {
        this.quantidadeCompra = quantidadeCompra;
    }

    public BigDecimal getEstoqueAtual() {
        return estoqueAtual;
    }

    public void setEstoqueAtual(BigDecimal estoqueAtual) {
        this.estoqueAtual = estoqueAtual;
    }

    public BigDecimal getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public void setEstoqueMinimo(BigDecimal estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }
}
