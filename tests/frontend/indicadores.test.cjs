const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const src = fs.readFileSync(path.join(__dirname, '../../src/main/resources/static/js/indicadores.js'), 'utf8');
const {filtrar} = vm.runInNewContext(src + '\nIndicadores');
const dados = [
    {cursoId: 1, ano: 2025, semestre: 2, total: 8, aprovadas: 3, reprovadas: 1, cursando: 2, trancadas: 2},
    {cursoId: 2, ano: 2025, semestre: 2, total: 1, aprovadas: 0, reprovadas: 1, cursando: 0, trancadas: 0},
    {cursoId: 1, ano: 2026, semestre: 1, total: 3, aprovadas: 0, reprovadas: 0, cursando: 1, trancadas: 1}
];

test('a taxa usa os totais de aprovações e conclusões, sem fazer média de percentuais', () => {
    const {resumo, periodos} = filtrar(dados);
    assert.equal(resumo.taxa, 3 / 5);
    assert.equal(resumo.total, 12);
    assert.equal(resumo.semSituacao, 1);
    assert.equal(periodos.length, 2);
    assert.equal(periodos[0].periodo, '2026/1');
    assert.equal(periodos[1].taxa, 3 / 5);
});

test('filtros de curso, ano e semestre atuam em conjunto', () => {
    const resultado = filtrar(dados, '1', '2025', '2');
    assert.equal(resultado.linhas.length, 1);
    assert.equal(resultado.resumo.taxa, 0.75);
    assert.equal(resultado.resumo.trancadas, 2);
    assert.equal(filtrar(dados, '1', '2025', '1').linhas.length, 0);
});

test('zero aprovações difere de ausência de conclusões ou de matrículas', () => {
    assert.equal(filtrar(dados, '2').resumo.taxa, 0);
    assert.equal(filtrar(dados, '1', '2026').resumo.taxa, null);
    assert.equal(filtrar([]).resumo.taxa, null);
    assert.equal(filtrar([]).periodos.length, 0);
});
