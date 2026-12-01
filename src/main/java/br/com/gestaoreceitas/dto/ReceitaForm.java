package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Formulário web de receita. Os campos do formulário seguem os nomes
 * nome, categoriaId, porcoes, margemLucro e itens[0].ingredienteId, itens[0].quantidade...
 *
 * Não existem campos de custo: os valores financeiros são sempre calculados pelo sistema.
 */
public class ReceitaForm {

    @NotBlank(message = "Informe o nome da receita.")
    @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
    private String nome;

    @Size(max = 5000, message = "A descrição deve ter no máximo 5000 caracteres.")
    private String descricao;

    @Size(max = 20000, message = "O modo de preparo deve ter no máximo 20000 caracteres.")
    private String modoPreparo;

    @NotNull(message = "Selecione a categoria.")
    private Long categoriaId;

    @NotNull(message = "Informe a quantidade de porções.")
    @Min(value = 1, message = "A receita deve render pelo menos 1 porção.")
    @Max(value = 10000, message = "A quantidade de porções deve ser no máximo 10000.")
    private Integer porcoes;

    @NotNull(message = "Informe a margem de lucro.")
    @DecimalMin(value = "0.0", message = "A margem de lucro não pode ser negativa.")
    @DecimalMax(value = "100.0", inclusive = false, message = "A margem de lucro deve ser menor que 100%.")
    @Digits(integer = 3, fraction = 2, message = "Use no máximo 2 casas decimais.")
    private BigDecimal margemLucro;

    @Size(max = 500, message = "O endereço da imagem deve ter no máximo 500 caracteres.")
    private String imagemUrl;

    @Valid
    @NotEmpty(message = "Adicione pelo menos um ingrediente.")
    private List<Item> itens = new ArrayList<>();

    /**
     * Uma linha de ingrediente do formulário.
     *
     * O campo unidadeMedida recebe o código da unidade (G, KG, ML, L, UN) ou,
     * para medida caseira, "M" seguido do id da medida (ex.: "M12").
     */
    public static class Item {

        private static final String PREFIXO_MEDIDA = "M";

        @NotNull(message = "Selecione o ingrediente.")
        private Long ingredienteId;

        @NotNull(message = "Informe a quantidade.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "Use no máximo 3 casas decimais.")
        private BigDecimal quantidade;

        @NotBlank(message = "Selecione a unidade.")
        private String unidadeMedida;

        public Item() {
        }

        public Item(Long ingredienteId, BigDecimal quantidade, UnidadeMedida unidadeMedida) {
            this.ingredienteId = ingredienteId;
            this.quantidade = quantidade;
            this.unidadeMedida = unidadeMedida != null ? unidadeMedida.name() : null;
        }

        public static Item de(ReceitaIngrediente item) {
            Item linha = new Item(item.getIngrediente().getId(), item.getQuantidade(), item.getUnidadeMedida());
            if (item.getMedida() != null) {
                linha.setUnidadeMedida(PREFIXO_MEDIDA + item.getMedida().getId());
            }
            return linha;
        }

        /** Id da medida caseira escolhida, ou null se foi escolhida uma unidade. */
        public Long medidaId() {
            if (unidadeMedida == null || !unidadeMedida.matches(PREFIXO_MEDIDA + "\\d{1,18}")) {
                return null;
            }
            return Long.valueOf(unidadeMedida.substring(PREFIXO_MEDIDA.length()));
        }

        /** Unidade escolhida, ou null se foi escolhida uma medida caseira (ou o valor é inválido). */
        public UnidadeMedida unidade() {
            if (unidadeMedida == null || medidaId() != null) {
                return null;
            }
            try {
                return UnidadeMedida.valueOf(unidadeMedida);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        public ItemReceitaRequest paraRequisicao() {
            return new ItemReceitaRequest(ingredienteId, quantidade, unidade(), medidaId());
        }

        public Long getIngredienteId() {
            return ingredienteId;
        }

        public void setIngredienteId(Long ingredienteId) {
            this.ingredienteId = ingredienteId;
        }

        public BigDecimal getQuantidade() {
            return quantidade;
        }

        public void setQuantidade(BigDecimal quantidade) {
            this.quantidade = quantidade;
        }

        public String getUnidadeMedida() {
            return unidadeMedida;
        }

        public void setUnidadeMedida(String unidadeMedida) {
            this.unidadeMedida = unidadeMedida;
        }
    }

    /** Formulário novo, com uma linha de ingrediente em branco e margem sugerida de 30%. */
    public static ReceitaForm novo() {
        ReceitaForm form = new ReceitaForm();
        form.setPorcoes(1);
        form.setMargemLucro(new BigDecimal("30"));
        form.getItens().add(new Item());
        return form;
    }

    public static ReceitaForm de(Receita receita) {
        ReceitaForm form = new ReceitaForm();
        form.setNome(receita.getNome());
        form.setDescricao(receita.getDescricao());
        form.setModoPreparo(receita.getModoPreparo());
        form.setCategoriaId(receita.getCategoria().getId());
        form.setPorcoes(receita.getPorcoes());
        form.setMargemLucro(receita.getMargemLucro());
        form.setImagemUrl(receita.getImagemUrl());
        for (ReceitaIngrediente item : receita.getItens()) {
            form.getItens().add(Item.de(item));
        }
        return form;
    }

    public ReceitaRequest paraRequisicao() {
        List<ItemReceitaRequest> ingredientes = itens.stream()
                .map(Item::paraRequisicao)
                .toList();
        return new ReceitaRequest(nome, descricao, modoPreparo, categoriaId, porcoes, margemLucro, imagemUrl,
                ingredientes);
    }

    /** IDs dos ingredientes presentes no formulário. */
    public List<Long> idsIngredientes() {
        return itens.stream().map(Item::getIngredienteId).filter(id -> id != null).toList();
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

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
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

    public String getImagemUrl() {
        return imagemUrl;
    }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl;
    }

    public List<Item> getItens() {
        return itens;
    }

    public void setItens(List<Item> itens) {
        this.itens = itens;
    }
}
