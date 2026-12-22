'use strict';
async function prepararLogin() {
    const aviso = document.getElementById('aviso');
    const parametros = new URLSearchParams(location.search);
    if (parametros.has('erro')) aviso.textContent = 'Usuário ou senha incorretos.';
    if (parametros.has('expirou')) aviso.textContent = 'Sessão expirada. Entre novamente.';
    try {
        const resposta = await fetch('/auth/csrf', {cache: 'no-store'});
        if (!resposta.ok) throw new Error();
        document.getElementById('csrf').value = await resposta.text();
        document.querySelector('button').disabled = false;
    } catch {
        aviso.textContent = 'Não foi possível iniciar a sessão. Recarregue a página.';
    }
}
prepararLogin();
