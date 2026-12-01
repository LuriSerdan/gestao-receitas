/*
 * Formulário de receita:
 * - adicionar e remover linhas de ingredientes;
 * - mostrar só as unidades compatíveis com o ingrediente escolhido e as medidas
 *   caseiras dele (opções com valor "M" + id da medida);
 * - atualizar o resumo financeiro chamando POST /api/receitas/simular
 *   (o cálculo é sempre feito no servidor, na camada service).
 */
(function () {
    'use strict';

    const form = document.getElementById('form-receita');
    if (!form) {
        return;
    }

    const lista = document.getElementById('lista-itens');
    const modelo = document.getElementById('modelo-item');
    const urlSimular = form.getAttribute('data-url-simular');
    const CAMPOS = ['ingredienteId', 'quantidade', 'unidadeMedida'];

    const resumo = {
        custoTotal: document.getElementById('resumo-custo-total'),
        custoPorPorcao: document.getElementById('resumo-custo-porcao'),
        margem: document.getElementById('resumo-margem'),
        porcoes: document.getElementById('resumo-porcoes'),
        preco: document.getElementById('resumo-preco'),
        lucro: document.getElementById('resumo-lucro'),
        status: document.getElementById('resumo-status')
    };

    let temporizador = null;
    let requisicaoAtual = null;

    function linhas() {
        return Array.from(lista.querySelectorAll('[data-item]'));
    }

    function campo(linha, nome) {
        return linha.querySelector('[data-campo="' + nome + '"]');
    }

    /** Mantém os nomes itens[0].x, itens[1].x... em sequência para o Spring. */
    function reindexar() {
        linhas().forEach(function (linha, indice) {
            CAMPOS.forEach(function (nome) {
                const elemento = campo(linha, nome);
                elemento.name = 'itens[' + indice + '].' + nome;
                elemento.id = 'itens' + indice + '.' + nome;
            });
        });
    }

    const MEDIDA = /^M(\d+)$/;

    /** Habilita as unidades da mesma grandeza do ingrediente (g/kg, ml/L ou un) e as medidas caseiras dele. */
    function ajustarUnidades(linha, usarUnidadePadrao) {
        const ingrediente = campo(linha, 'ingredienteId');
        const unidade = campo(linha, 'unidadeMedida');
        const opcao = ingrediente.options[ingrediente.selectedIndex];
        const grandeza = opcao && opcao.value ? opcao.getAttribute('data-grandeza') : null;

        Array.from(unidade.options).forEach(function (o) {
            if (!o.value) {
                return;
            }
            const ingredienteDaMedida = o.getAttribute('data-ingrediente');
            const compativel = ingredienteDaMedida
                ? Boolean(grandeza) && ingredienteDaMedida === ingrediente.value
                : !grandeza || o.getAttribute('data-grandeza') === grandeza;
            o.disabled = !compativel;
            o.hidden = !compativel;
        });

        if (grandeza) {
            const atual = unidade.options[unidade.selectedIndex];
            if (usarUnidadePadrao || !atual || !atual.value || atual.disabled) {
                unidade.value = opcao.getAttribute('data-unidade');
            }
        }
    }

    function prepararLinha(linha) {
        campo(linha, 'ingredienteId').addEventListener('change', function () {
            ajustarUnidades(linha, true);
            agendarSimulacao();
        });
        campo(linha, 'quantidade').addEventListener('input', agendarSimulacao);
        campo(linha, 'unidadeMedida').addEventListener('change', agendarSimulacao);
        linha.querySelector('[data-remover-item]').addEventListener('click', function () {
            linha.remove();
            if (linhas().length === 0) {
                adicionarLinha(false);
            }
            reindexar();
            agendarSimulacao();
        });
        ajustarUnidades(linha, false);
    }

    function adicionarLinha(focar) {
        lista.appendChild(modelo.content.cloneNode(true));
        const todas = linhas();
        const nova = todas[todas.length - 1];
        prepararLinha(nova);
        reindexar();
        if (focar) {
            campo(nova, 'ingredienteId').focus();
        }
    }

    function numero(valor) {
        if (valor === null || valor === undefined || String(valor).trim() === '') {
            return null;
        }
        const n = Number(String(valor).replace(',', '.'));
        return isNaN(n) ? null : n;
    }

    function limparResumo(mensagem, erro) {
        resumo.custoTotal.textContent = '—';
        resumo.custoPorPorcao.textContent = '—';
        resumo.preco.textContent = '—';
        resumo.lucro.textContent = '—';
        linhas().forEach(function (linha) {
            linha.querySelector('[data-custo]').textContent = '—';
        });
        mostrarStatus(mensagem, erro);
    }

    function mostrarStatus(mensagem, erro) {
        resumo.status.textContent = mensagem || '';
        resumo.status.classList.toggle('erro', Boolean(erro));
    }

    function agendarSimulacao() {
        clearTimeout(temporizador);
        temporizador = setTimeout(simular, 350);
    }

    /** Pede ao servidor o cálculo com os dados atuais do formulário (nada é salvo). */
    function simular() {
        const porcoes = numero(form.elements['porcoes'].value);
        const margem = numero(form.elements['margemLucro'].value);
        resumo.porcoes.textContent = porcoes !== null ? porcoes : '—';
        resumo.margem.textContent = margem !== null ? margem.toLocaleString('pt-BR') + '%' : '—';

        const linhasValidas = [];
        const ingredientes = [];
        linhas().forEach(function (linha) {
            const id = campo(linha, 'ingredienteId').value;
            const quantidade = numero(campo(linha, 'quantidade').value);
            const unidade = campo(linha, 'unidadeMedida').value;
            linha.querySelector('[data-custo]').textContent = '—';
            if (id && quantidade !== null && quantidade > 0 && unidade) {
                linhasValidas.push(linha);
                const medida = MEDIDA.exec(unidade);
                ingredientes.push(medida
                    ? { ingredienteId: Number(id), quantidade: quantidade, medidaId: Number(medida[1]) }
                    : { ingredienteId: Number(id), quantidade: quantidade, unidadeMedida: unidade });
            }
        });

        if (porcoes === null || porcoes < 1) {
            limparResumo('Informe a quantidade de porções.', false);
            return;
        }
        if (margem === null || margem < 0 || margem >= 100) {
            limparResumo('A margem deve ser maior ou igual a 0% e menor que 100%.', true);
            return;
        }
        if (ingredientes.length === 0) {
            limparResumo('Adicione ingredientes com quantidade para ver o cálculo.', false);
            return;
        }

        if (requisicaoAtual) {
            requisicaoAtual.abort();
        }
        requisicaoAtual = new AbortController();
        mostrarStatus('Calculando...', false);

        fetch(urlSimular, {
            method: 'POST',
            headers: window.cabecalhosCsrf(),
            body: JSON.stringify({ porcoes: porcoes, margemLucro: margem, ingredientes: ingredientes }),
            signal: requisicaoAtual.signal,
            credentials: 'same-origin'
        })
            .then(function (resposta) {
                return resposta.json().then(function (corpo) {
                    return { ok: resposta.ok, corpo: corpo };
                });
            })
            .then(function (resultado) {
                if (!resultado.ok) {
                    const campos = resultado.corpo.campos || {};
                    const primeiro = Object.values(campos)[0];
                    limparResumo(primeiro || resultado.corpo.mensagem || 'Não foi possível calcular.', true);
                    return;
                }
                const r = resultado.corpo;
                resumo.custoTotal.textContent = window.formatarMoeda(r.custoTotal);
                resumo.custoPorPorcao.textContent = window.formatarMoeda(r.custoPorPorcao);
                resumo.preco.textContent = window.formatarMoeda(r.precoVendaSugerido);
                resumo.lucro.textContent = window.formatarMoeda(r.lucroEstimado);
                linhasValidas.forEach(function (linha, i) {
                    const item = r.ingredientes[i];
                    linha.querySelector('[data-custo]').textContent = item ? window.formatarMoeda(item.custo) : '—';
                });
                mostrarStatus('Valores calculados com os preços atuais dos ingredientes.', false);
            })
            .catch(function (erro) {
                if (erro.name !== 'AbortError') {
                    mostrarStatus('Não foi possível calcular agora. Os valores serão calculados ao salvar.', true);
                }
            });
    }

    // Ao enviar: descarta linhas totalmente vazias e renumera os campos
    form.addEventListener('submit', function () {
        linhas().forEach(function (linha) {
            const vazia = !campo(linha, 'ingredienteId').value && !campo(linha, 'quantidade').value;
            if (vazia && linhas().length > 1) {
                linha.remove();
            }
        });
        reindexar();
    });

    document.getElementById('adicionar-item').addEventListener('click', function () {
        adicionarLinha(true);
    });
    form.elements['porcoes'].addEventListener('input', agendarSimulacao);
    form.elements['margemLucro'].addEventListener('input', agendarSimulacao);

    linhas().forEach(prepararLinha);
    reindexar();
    simular();
})();
