/* Gráficos (Chart.js) na paleta verde do sistema. */
window.Graficos = (function () {
    'use strict';

    const CORES = ['#2c6243', '#7fb08a', '#163024', '#cfe5d3'];
    const TEXTO = '#6b736a';
    const GRADE = '#eef0ec';

    function moeda(valor) {
        return Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
    }

    function opcoesBase(opcoes, horizontal) {
        const eixoValor = {
            beginAtZero: true,
            stacked: Boolean(opcoes.empilhado),
            grid: { color: GRADE },
            border: { display: false },
            ticks: {
                color: TEXTO,
                precision: opcoes.inteiro ? 0 : undefined,
                callback: opcoes.moeda ? (v) => moeda(v) : undefined
            }
        };
        const eixoRotulo = {
            stacked: Boolean(opcoes.empilhado),
            grid: { display: false },
            border: { display: false },
            ticks: { color: TEXTO, autoSkip: false, maxRotation: 45 }
        };
        return {
            responsive: true,
            maintainAspectRatio: false,
            indexAxis: horizontal ? 'y' : 'x',
            plugins: {
                legend: {
                    display: !horizontal,
                    position: 'bottom',
                    labels: { color: TEXTO, usePointStyle: true, boxWidth: 8 }
                },
                tooltip: {
                    mode: opcoes.empilhado ? 'index' : 'nearest',
                    callbacks: {
                        footer: opcoes.rodape,
                        label: (contexto) => {
                            const valor = horizontal ? contexto.parsed.x : contexto.parsed.y;
                            return contexto.dataset.label + ': ' + (opcoes.moeda ? moeda(valor) : valor);
                        }
                    }
                }
            },
            scales: horizontal ? { x: eixoValor, y: eixoRotulo } : { x: eixoRotulo, y: eixoValor }
        };
    }

    function criar(id, rotulos, conjuntos, opcoes, horizontal) {
        const canvas = document.getElementById(id);
        if (!canvas || !window.Chart) {
            return null;
        }
        return new Chart(canvas, {
            type: 'bar',
            data: {
                labels: rotulos,
                datasets: conjuntos.map((conjunto, i) => Object.assign({
                    backgroundColor: CORES[i % CORES.length],
                    borderRadius: 6,
                    maxBarThickness: 36
                }, conjunto))
            },
            options: opcoesBase(opcoes || {}, horizontal)
        });
    }

    return {
        barras: (id, rotulos, conjuntos, opcoes) => criar(id, rotulos, conjuntos, opcoes, false),
        barrasHorizontais: (id, rotulos, conjuntos, opcoes) => criar(id, rotulos, conjuntos, opcoes, true)
    };
})();

/** Barras empilhadas: custo (escuro) + lucro estimado (claro) = preço sugerido. */
window.Graficos.composicaoPreco = function (id, itens) {
    'use strict';
    return window.Graficos.barras(id,
        itens.map(function (i) { return i.nome; }),
        [
            { label: 'Custo dos ingredientes', data: itens.map(function (i) { return i.custoTotal; }) },
            { label: 'Lucro estimado', data: itens.map(function (i) { return i.lucroEstimado; }) }
        ],
        {
            moeda: true,
            empilhado: true,
            rodape: function (contextos) {
                const item = itens[contextos[0].dataIndex];
                return 'Preço sugerido: ' + Number(item.precoVendaSugerido)
                    .toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
            }
        });
};
