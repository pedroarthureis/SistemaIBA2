// Cálculos sobre grupos de matrículas. Soma as contagens antes de calcular as taxas.
const Indicadores = (() => {
    function somar(linhas) {
        const resumo = {total: 0, aprovadas: 0, reprovadas: 0, cursando: 0, trancadas: 0};
        const campos = Object.keys(resumo);
        for (const linha of linhas) {
            for (const campo of campos) resumo[campo] += linha[campo];
        }
        resumo.concluidas = resumo.aprovadas + resumo.reprovadas;
        resumo.semSituacao = resumo.total - resumo.concluidas - resumo.cursando - resumo.trancadas;
        resumo.taxa = resumo.concluidas ? resumo.aprovadas / resumo.concluidas : null;
        return resumo;
    }

    function filtrar(dados, curso = '', ano = '', semestre = '') {
        const linhas = dados.filter(d => (!curso || String(d.cursoId) === curso)
            && (!ano || String(d.ano) === ano) && (!semestre || String(d.semestre) === semestre));
        const grupos = new Map();
        for (const linha of linhas) {
            const chave = linha.ano + '/' + linha.semestre;
            if (!grupos.has(chave)) grupos.set(chave, []);
            grupos.get(chave).push(linha);
        }
        const periodos = Array.from(grupos, ([periodo, grupo]) => ({periodo, ...somar(grupo)}))
            .sort((a, b) => b.periodo.localeCompare(a.periodo, 'pt-BR', {numeric: true}));
        return {linhas, periodos, resumo: somar(linhas)};
    }
    return {somar, filtrar};
})();
