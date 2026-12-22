(function () {
"use strict";
const painel = document.getElementById('indicadores');
if (!painel) return;
const campo = id => painel.querySelector('#ind' + id);
const filtros = [campo('Curso'), campo('Ano'), campo('Semestre')];
const percentual = new Intl.NumberFormat('pt-BR', {style: 'percent', maximumFractionDigits: 1});
const taxa = valor => valor === null ? 'Sem conclusões' : percentual.format(valor);
let dados = [];

function renderizar() {
    const {linhas, periodos, resumo} = Indicadores.filtrar(dados, ...filtros.map(f => f.value));
    campo('Painel').hidden = !linhas.length;
    campo('Aviso').hidden = !!linhas.length;
    campo('Csv').disabled = !linhas.length;
    campo('Limpar').disabled = filtros.every(f => !f.value);
    if (!linhas.length) {
        campo('Aviso').textContent = dados.length
            ? 'Nenhuma matrícula para os filtros selecionados. Tente outro período.'
            : 'Ainda não há matrículas. Os indicadores aparecerão após o primeiro cadastro.';
        return;
    }
    campo('Total').textContent = resumo.total;
    campo('Cursando').textContent = resumo.cursando;
    campo('Trancadas').textContent = resumo.trancadas;
    campo('Concluidas').textContent = resumo.concluidas;
    campo('Taxa').textContent = resumo.taxa === null ? '—' : taxa(resumo.taxa);
    campo('Leitura').textContent = (resumo.concluidas
        ? 'O cálculo inclui ' + resumo.aprovadas + (resumo.aprovadas === 1 ? ' aprovação em ' : ' aprovações em ')
            + resumo.concluidas + (resumo.concluidas === 1 ? ' matrícula concluída.' : ' matrículas concluídas.')
        : 'Sem conclusões neste recorte. A taxa fica disponível após o primeiro resultado final.')
        + (resumo.semSituacao ? ' Sem situação registrada (' + resumo.semSituacao + ').' : '');

    campo('Grafico').replaceChildren(...periodos.map(p => {
        const linha = document.createElement('div');
        linha.className = 'ind-periodo';
        const periodo = document.createElement('strong');
        periodo.textContent = p.periodo;
        const trilho = document.createElement('div');
        trilho.className = 'ind-trilho';
        trilho.setAttribute('aria-hidden', 'true');
        if (p.taxa !== null) {
            const barra = document.createElement('div');
            barra.style.width = (100 * p.taxa) + '%';
            trilho.appendChild(barra);
        } else {
            trilho.classList.add('sem-resultado');
        }
        const valor = document.createElement('span');
        valor.textContent = taxa(p.taxa) + (p.concluidas ? ' · ' + p.aprovadas + ' de ' + p.concluidas : '');
        linha.append(periodo, trilho, valor);
        return linha;
    }));

    const corpo = campo('Tabela').tBodies[0];
    corpo.replaceChildren();
    for (const r of linhas) {
        const tr = corpo.insertRow();
        const calculo = Indicadores.somar([r]);
        for (const valor of [r.curso, r.ano + '/' + r.semestre, r.total, r.cursando, r.trancadas,
                r.aprovadas, r.reprovadas, calculo.semSituacao, taxa(calculo.taxa)]) {
            tr.insertCell().textContent = valor;
        }
    }
}

async function iniciar() {
    try {
        dados = await RelatorioAPI.getIndicadores();
        if (!painel.isConnected) return;
        const cursos = new Map(dados.map(d => [d.cursoId, d.curso]));
        for (const [id, nome] of [...cursos].sort((a,b) => a[1].localeCompare(b[1], 'pt-BR'))) {
            campo('Curso').add(new Option(nome, id));
        }
        for (const ano of new Set(dados.map(d => d.ano))) campo('Ano').add(new Option(ano, ano));
        for (const filtro of filtros) {
            filtro.disabled = !dados.length;
            filtro.addEventListener('change', renderizar);
        }
        campo('Limpar').addEventListener('click', () => {
            filtros.forEach(f => { f.value = ''; });
            renderizar();
        });
        campo('Csv').addEventListener('click', () => exportToCSV('indTabela', 'indicadores-iba.csv'));
        renderizar();
    } catch {
        if (!painel.isConnected) return;
        campo('Painel').hidden = true;
        campo('Aviso').hidden = false;
        campo('Aviso').textContent = 'Não foi possível carregar os indicadores. Recarregue a página para tentar de novo.';
    }
}
iniciar();
})();
