package br.com.gestaoreceitas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Ingrediente com seu preço de compra.
 *
 * Exemplo: farinha comprada em pacote de 1 kg por R$ 8,00 ->
 * unidadeMedida = KG, quantidadeCompra = 1, precoCompra = 8.00.
 *
 * Ingredientes vinculados a receitas não são excluídos fisicamente:
 * usa-se o campo "ativo" (desativação lógica).
 */
@Entity
@Table(name = "ingredientes",
        uniqueConstraints = @UniqueConstraint(name = "uk_ingredientes_nome", columnNames = "nome"))
public class Ingrediente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade_medida", nullable = false, length = 10, columnDefinition = "VARCHAR(10)")
    private UnidadeMedida unidadeMedida;

    /** Preço pago pela quantidade de compra (R$). */
    @Column(name = "preco_compra", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoCompra;

    /** Quantidade correspondente ao preço de compra, na unidadeMedida. */
    @Column(name = "quantidade_compra", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeCompra;

    /** Estoque atual, na unidadeMedida (opcional). */
    @Column(name = "estoque_atual", precision = 12, scale = 3)
    private BigDecimal estoqueAtual;

    /** Estoque mínimo desejado, na unidadeMedida (opcional). Abaixo dele o sistema alerta. */
    @Column(name = "estoque_minimo", precision = 12, scale = 3)
    private BigDecimal estoqueMinimo;

    /** true = veio da carga inicial; false = criado por um usuário. */
    @Column(name = "pre_cadastrado", nullable = false)
    private boolean preCadastrado = false;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    protected Ingrediente() {
        // exigido pela JPA
    }

    public Ingrediente(String nome, UnidadeMedida unidadeMedida, BigDecimal precoCompra,
                       BigDecimal quantidadeCompra, boolean preCadastrado) {
        this.nome = nome;
        this.unidadeMedida = unidadeMedida;
        this.precoCompra = precoCompra;
        this.quantidadeCompra = quantidadeCompra;
        this.preCadastrado = preCadastrado;
    }

    @PrePersist
    void aoCriar() {
        if (dataCadastro == null) {
            dataCadastro = LocalDateTime.now();
        }
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = LocalDateTime.now();
    }

    public Long getId() {
        return id;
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

    public boolean isPreCadastrado() {
        return preCadastrado;
    }

    public void setPreCadastrado(boolean preCadastrado) {
        this.preCadastrado = preCadastrado;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public LocalDateTime getDataAtualizacao() {
        return dataAtualizacao;
    }

    @Override
    public String toString() {
        return "Ingrediente{id=" + id + ", nome='" + nome + "', unidade=" + unidadeMedida + "}";
    }
}
