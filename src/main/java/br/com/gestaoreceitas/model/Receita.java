package br.com.gestaoreceitas.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Receita culinária.
 *
 * Os campos de custo, preço sugerido e lucro são calculados na camada service
 * e armazenados com 4 casas decimais, para não perder precisão. O arredondamento
 * para 2 casas é feito na apresentação.
 */
@Entity
@Table(name = "receitas",
        indexes = {
                @Index(name = "idx_receitas_nome", columnList = "nome"),
                @Index(name = "idx_receitas_data_criacao", columnList = "data_criacao")
        })
public class Receita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "modo_preparo", columnDefinition = "TEXT")
    private String modoPreparo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_receitas_categoria"))
    private Categoria categoria;

    /** Quantidade fixa de porções produzidas pela receita. */
    @Column(nullable = false)
    private Integer porcoes;

    /** Margem de lucro sobre o preço de venda, em % (0 <= margem < 100). */
    @Column(name = "margem_lucro", nullable = false, precision = 5, scale = 2)
    private BigDecimal margemLucro;

    @Column(name = "custo_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoTotal = BigDecimal.ZERO;

    @Column(name = "custo_por_porcao", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoPorPorcao = BigDecimal.ZERO;

    @Column(name = "preco_venda_sugerido", nullable = false, precision = 15, scale = 4)
    private BigDecimal precoVendaSugerido = BigDecimal.ZERO;

    @Column(name = "lucro_estimado", nullable = false, precision = 15, scale = 4)
    private BigDecimal lucroEstimado = BigDecimal.ZERO;

    /** Endereço de uma imagem ilustrativa (opcional). */
    @Column(name = "imagem_url", length = 500)
    private String imagemUrl;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    /**
     * Itens da receita. Ao salvar ou excluir a receita, os itens acompanham (cascade);
     * itens removidos da lista são apagados (orphanRemoval).
     */
    @OneToMany(mappedBy = "receita", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceitaIngrediente> itens = new ArrayList<>();

    protected Receita() {
        // exigido pela JPA
    }

    public Receita(String nome, Categoria categoria, Integer porcoes, BigDecimal margemLucro) {
        this.nome = nome;
        this.categoria = categoria;
        this.porcoes = porcoes;
        this.margemLucro = margemLucro;
    }

    @PrePersist
    void aoCriar() {
        if (dataCriacao == null) {
            dataCriacao = LocalDateTime.now();
        }
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = LocalDateTime.now();
    }

    /** Adiciona um item mantendo os dois lados do relacionamento consistentes. */
    public void adicionarItem(ReceitaIngrediente item) {
        item.setReceita(this);
        itens.add(item);
    }

    /** Remove um item mantendo os dois lados do relacionamento consistentes. */
    public void removerItem(ReceitaIngrediente item) {
        itens.remove(item);
        item.setReceita(null);
    }

    /** Remove todos os itens (usado ao substituir a lista em uma edição). */
    public void limparItens() {
        for (ReceitaIngrediente item : new ArrayList<>(itens)) {
            removerItem(item);
        }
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

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getModoPreparo() {
        return modoPreparo;
    }

    public void setModoPreparo(String modoPreparo) {
        this.modoPreparo = modoPreparo;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Integer getPorcoes() {
        return porcoes;
    }

    public void setPorcoes(Integer porcoes) {
        this.porcoes = porcoes;
    }

    public BigDecimal getMargemLucro() {
        return margemLucro;
    }

    public void setMargemLucro(BigDecimal margemLucro) {
        this.margemLucro = margemLucro;
    }

    public BigDecimal getCustoTotal() {
        return custoTotal;
    }

    public void setCustoTotal(BigDecimal custoTotal) {
        this.custoTotal = custoTotal;
    }

    public BigDecimal getCustoPorPorcao() {
        return custoPorPorcao;
    }

    public void setCustoPorPorcao(BigDecimal custoPorPorcao) {
        this.custoPorPorcao = custoPorPorcao;
    }

    public BigDecimal getPrecoVendaSugerido() {
        return precoVendaSugerido;
    }

    public void setPrecoVendaSugerido(BigDecimal precoVendaSugerido) {
        this.precoVendaSugerido = precoVendaSugerido;
    }

    public BigDecimal getLucroEstimado() {
        return lucroEstimado;
    }

    public void setLucroEstimado(BigDecimal lucroEstimado) {
        this.lucroEstimado = lucroEstimado;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public LocalDateTime getDataAtualizacao() {
        return dataAtualizacao;
    }

    /** Lista somente leitura; use adicionarItem/removerItem para alterar. */
    public List<ReceitaIngrediente> getItens() {
        return Collections.unmodifiableList(itens);
    }

    @Override
    public String toString() {
        return "Receita{id=" + id + ", nome='" + nome + "'}";
    }
}
