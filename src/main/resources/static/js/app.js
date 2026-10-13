/* Comportamentos comuns das páginas internas. */
(function () {
    'use strict';

    /** Cabeçalhos com o token CSRF para chamadas fetch() à API. */
    window.cabecalhosCsrf = function () {
        const token = document.querySelector('meta[name="_csrf"]');
        const header = document.querySelector('meta[name="_csrf_header"]');
        const cabecalhos = { 'Content-Type': 'application/json', 'Accept': 'application/json' };
        if (token && header) {
            cabecalhos[header.content] = token.content;
        }
        return cabecalhos;
    };

    /** Formata um número como moeda brasileira (R$ 1.234,56). */
    window.formatarMoeda = function (valor) {
        if (valor === null || valor === undefined || isNaN(valor)) {
            return '—';
        }
        return Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
    };

    document.addEventListener('DOMContentLoaded', function () {
        // Menu lateral no celular
        document.querySelectorAll('[data-abrir-menu]').forEach(function (botao) {
            botao.addEventListener('click', function () {
                document.body.classList.add('menu-aberto');
            });
        });
        document.querySelectorAll('[data-fechar-menu]').forEach(function (fundo) {
            fundo.addEventListener('click', function () {
                document.body.classList.remove('menu-aberto');
            });
        });
        document.addEventListener('keydown', function (evento) {
            if (evento.key === 'Escape') {
                document.body.classList.remove('menu-aberto');
            }
        });

        // Confirmação de exclusão: botões com data-excluir-url e data-excluir-nome
        const modalElemento = document.getElementById('modal-excluir');
        if (modalElemento && window.bootstrap) {
            const modal = new bootstrap.Modal(modalElemento);
            const form = document.getElementById('form-excluir');
            const nome = modalElemento.querySelector('[data-excluir-nome]');

            document.querySelectorAll('[data-excluir-url]').forEach(function (botao) {
                botao.addEventListener('click', function (evento) {
                    evento.preventDefault();
                    form.action = botao.getAttribute('data-excluir-url');
                    nome.textContent = botao.getAttribute('data-excluir-nome') || 'este registro';
                    modal.show();
                });
            });
        }

        // Mensagens de sucesso somem sozinhas após alguns segundos
        document.querySelectorAll('.mensagens .alert-success').forEach(function (alerta) {
            setTimeout(function () {
                if (window.bootstrap) {
                    bootstrap.Alert.getOrCreateInstance(alerta).close();
                }
            }, 5000);
        });
    });
})();
