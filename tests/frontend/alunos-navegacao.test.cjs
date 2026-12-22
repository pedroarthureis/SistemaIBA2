const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const script = fs.readFileSync(
  path.join(__dirname, '../../src/main/resources/static/js/pages/alunos.js'),
  'utf8'
);

test('alunos nao inicializa fora da propria pagina', () => {
  const context = vm.createContext({
    window: {},
    document: { getElementById: () => null }
  });

  assert.doesNotThrow(() => vm.runInContext(script, context));
});

for (const operacao of ['carregarAlunos', 'buscarAlunos']) {
  test(`${operacao} ignora resposta apos sair da pagina`, async () => {
    const tbody = { innerHTML: '', isConnected: true };
    const campo = { value: 'Teste', addEventListener() {} };
    const alertas = [];

    let resolver;
    const resposta = new Promise(resolve => {
      resolver = resolve;
    });

    const api = {
      getAll: async () => [],
      search: () => resposta
    };

    const context = vm.createContext({
      window: {},
      document: {
        getElementById(id) {
          return id === 'alunosList' ? tbody : campo;
        }
      },
      montarDocumento: () => ({}),
      AlunoAPI: api,
      showAlert: mensagem => alertas.push(mensagem)
    });

    vm.runInContext(script, context);
    await new Promise(resolve => setImmediate(resolve));

    api.getAll = () => resposta;

    tbody.innerHTML = 'conteudo original';

    const consulta = context.window[operacao]();

    tbody.isConnected = false;

    resolver([]);
    await consulta;

    assert.equal(tbody.innerHTML, 'conteudo original');
    assert.equal(alertas.length, 0);
  });
}
