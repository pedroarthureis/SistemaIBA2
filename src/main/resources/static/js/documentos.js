'use strict';

function cpfValido(texto) {
    const valor = String(texto ?? '').trim();
    if (!/^(?:[0-9]{11}|[0-9]{3}\.[0-9]{3}\.[0-9]{3}-[0-9]{2})$/.test(valor)) return false;
    const digitos = valor.replace(/\D/g, '');
    if (/^(\d)\1{10}$/.test(digitos)) return false;
    for (const posicao of [9, 10]) {
        let soma = 0;
        for (let i = 0; i < posicao; i++) soma += Number(digitos[i]) * (posicao + 1 - i);
        const resto = soma % 11;
        if (Number(digitos[posicao]) !== (resto < 2 ? 0 : 11 - resto)) return false;
    }
    return true;
}

function montarDocumento(form) {
    const campo = id => form.querySelector('#' + id);
    const nacionalidade = campo('nacionalidade');
    const tipo = campo('tipoDocumento');
    const numero = campo('numeroDocumento');
    const cpf = campo('cpf');

    function atualizar() {
        const estrangeira = nacionalidade.value === 'ESTRANGEIRA';
        for (const input of [cpf, tipo, numero]) {
            const ativo = input === cpf ? !estrangeira : estrangeira;
            input.closest('.form-group').hidden = !ativo;
            input.required = ativo;
            input.disabled = !ativo;
            if (!ativo) input.value = '';
            input.setCustomValidity('');
        }
    }

    function preencher(dados = {}) {
        nacionalidade.value = dados.nacionalidade || 'BRASILEIRA';
        cpf.value = dados.cpf ? formatCPF(dados.cpf) : '';
        tipo.value = dados.tipoDocumento || '';
        numero.value = dados.numeroDocumento || '';
        atualizar();
    }

    function ler() {
        const brasileira = nacionalidade.value === 'BRASILEIRA';
        if (brasileira && !cpfValido(cpf.value)) {
            cpf.setCustomValidity('CPF inválido. Confira os 11 dígitos.');
        } else if (!brasileira) {
            const texto = numero.value.trim();
            const limpo = texto.replace(/[ .-]/g, '');
            if (!/^[a-zA-Z0-9]+(?:[ .-][a-zA-Z0-9]+)*$/.test(texto) || limpo.length < 3 || limpo.length > 30) {
                numero.setCustomValidity('Use de 3 a 30 letras ou dígitos no passaporte ou RNE.');
            }
        }
        if (!form.reportValidity()) return null;
        return {
            nacionalidade: nacionalidade.value,
            cpf: brasileira ? cpf.value.replace(/\D/g, '') : null,
            tipoDocumento: brasileira ? 'CPF' : tipo.value,
            numeroDocumento: brasileira ? null : numero.value.trim()
        };
    }

    nacionalidade.addEventListener('change', atualizar);
    cpf.addEventListener('input', () => cpf.setCustomValidity(''));
    cpf.addEventListener('blur', () => {
        if (cpfValido(cpf.value)) cpf.value = formatCPF(cpf.value);
    });
    numero.addEventListener('input', () => numero.setCustomValidity(''));
    atualizar();
    return {preencher, ler};
}
