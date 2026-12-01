package br.com.gestaoreceitas.model;

/** Tipos de movimentação de estoque. */
public enum TipoMovimentacao {

    ENTRADA("Entrada"),
    SAIDA_PRODUCAO("Saída por produção"),
    AJUSTE("Ajuste");

    private final String descricao;

    TipoMovimentacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
