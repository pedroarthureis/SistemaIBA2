const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const root = path.join(__dirname, '../../src/main/resources/static');
const ctx = vm.createContext({});
for (const js of ['utils', 'documentos']) {
    vm.runInContext(fs.readFileSync(path.join(root, 'js', js + '.js'), 'utf8'), ctx);
}

test('CPF formatado ou numérico precisa dos dois verificadores', () => {
    for (const cpf of ['52998224725', '529.982.247-25', '145.382.206-20']) assert.equal(ctx.cpfValido(cpf), true);
    for (const cpf of [null, '', '00000000000', '11111111111', '52998224724', '52998224735',
        'x52998224725', '529982247250', '529.98224725']) assert.equal(ctx.cpfValido(cpf), false);
});

function criarForm() {
    const campos = {};
    for (const id of ['nacionalidade','cpf','tipoDocumento','numeroDocumento']) {
        const group = {};
        campos[id] = {
            value: '', listeners: {}, closest: () => group,
            setCustomValidity(msg) { this.erro = msg; },
            addEventListener(nome, fn) { this.listeners[nome] = fn; },
            digitar(texto) { this.value = texto; this.listeners.input?.(); }
        };
    }
    const form = {
        querySelector: seletor => campos[seletor.slice(1)],
        reportValidity: () => Object.values(campos).every(c => !c.erro && (!c.required || c.value))
    };
    return {campos, doc: ctx.montarDocumento(form)};
}

test('trocar nacionalidade limpa o campo oculto e descarta o CPF do envio', () => {
    const {campos, doc} = criarForm();
    doc.preencher({cpf:'52998224725'});
    assert.equal(doc.ler().cpf, '52998224725');
    campos.nacionalidade.value = 'ESTRANGEIRA';
    campos.nacionalidade.listeners.change();
    assert.equal(campos.cpf.disabled, true);
    assert.equal(campos.cpf.value, '');
    assert.equal(doc.ler(), null);
    campos.tipoDocumento.value = 'RNE';
    campos.numeroDocumento.digitar('ab-1234');
    assert.equal(doc.ler().cpf, null);
    assert.equal(doc.ler().numeroDocumento, 'ab-1234');
});

test('edição estrangeira, limpeza e correção de CPF usam o mesmo formulário', () => {
    const {campos, doc} = criarForm();
    doc.preencher({nacionalidade:'ESTRANGEIRA', tipoDocumento:'PASSAPORTE', numeroDocumento:'P1234'});
    assert.equal(doc.ler().tipoDocumento, 'PASSAPORTE');
    doc.preencher();
    assert.equal(campos.numeroDocumento.disabled, true);
    assert.equal(campos.numeroDocumento.value, '');
    campos.cpf.digitar('00000000000');
    assert.equal(doc.ler(), null);
    campos.cpf.digitar('145.382.206-20');
    assert.equal(doc.ler().cpf, '14538220620');
    assert.equal(doc.ler().numeroDocumento, null);
});

for (const pagina of ['alunos','professores']) {
    test(pagina + ' oferece as opções da banca e exibe documento mascarado na lista', () => {
        const html = fs.readFileSync(path.join(root,'pages',pagina+'.html'),'utf8');
        const js = fs.readFileSync(path.join(root,'js/pages',pagina+'.js'),'utf8');
        for (const valor of ['BRASILEIRA','ESTRANGEIRA','RNE','PASSAPORTE']) assert.ok(html.includes('value="'+valor+'"'));
        assert.match(js, /documento\.ler\(\)/);
        assert.match(js, /documentoMascarado/);
        assert.doesNotMatch(js, /<td>.*\.cpf/);
    });
}
