const API_BASE_URL = '/api';

async function csrf() {
    const resposta = await fetch('/auth/csrf', {cache: 'no-store'});
    if (!resposta.ok) throw new Error('Não foi possível validar a sessão.');
    return resposta.text();
}

async function sair() {
    try {
        const resposta = await fetch('/logout', {method: 'POST', headers: {'X-CSRF-TOKEN': await csrf()}});
        if (!resposta.ok) throw new Error();
        sessionStorage.removeItem('matriculaSelecionadaId');
        window.location.replace('/login.html');
    } catch {
        showAlert('Não foi possível encerrar a sessão. Tente novamente.', 'error');
    }
}

async function apiRequest(endpoint, method = 'GET', data = null) {
    const options = {
        method: method,
        headers: {
            'Content-Type': 'application/json',
        }
    };

    if (!['GET', 'HEAD', 'OPTIONS'].includes(method.toUpperCase())) {
        options.headers['X-CSRF-TOKEN'] = await csrf();
    }

    if (data) {
        options.body = JSON.stringify(data);
    }

    const response = await fetch(`${API_BASE_URL}${endpoint}`, options);

    if (response.status === 401) {
        window.location.replace('/login.html?expirou');
        throw new Error('Sessão expirada.');
    }
    if (response.status === 403) throw new Error('Acesso recusado. Recarregue a página e confira a origem configurada.');
    if (!response.ok) {
        const raw = await response.text();
        let errorMessage = `Erro HTTP ${response.status}`;
        if (raw) {
            try {
                const parsed = JSON.parse(raw);
                if (typeof parsed.message === 'string') errorMessage = parsed.message;
            } catch (_) {
                // Mensagens não JSON não devem injetar HTML no alerta.
                errorMessage = raw.slice(0, 250);
            }
        }
        throw new Error(errorMessage);
    }

    if (method === 'DELETE' || response.status === 204) {
        return null;
    }

    return await response.json();

}

// ============================================
// ALUNOS API
// ============================================
const AlunoAPI = {
    getAll: () => apiRequest('/alunos'),
    getById: (id) => apiRequest(`/alunos/${id}`),
    search: (nome) => apiRequest(`/alunos/search?nome=${encodeURIComponent(nome)}`),
    create: (data) => apiRequest('/alunos', 'POST', data),
    update: (id, data) => apiRequest(`/alunos/${id}`, 'PUT', data),
    updateStatus: (id, status) => apiRequest(`/alunos/${id}/status?status=${status}`, 'PATCH'),
    delete: (id) => apiRequest(`/alunos/${id}`, 'DELETE')
};

// ============================================
// CURSOS API
// ============================================
const CursoAPI = {
    getAll: () => apiRequest('/cursos'),
    getById: (id) => apiRequest(`/cursos/${id}`),
    create: (data) => apiRequest('/cursos', 'POST', data),
    update: (id, data) => apiRequest(`/cursos/${id}`, 'PUT', data),
    delete: (id) => apiRequest(`/cursos/${id}`, 'DELETE')
};

// ============================================
// MATÉRIAS API
// ============================================
const MateriaAPI = {
    getAll: () => apiRequest('/materias'),
    getById: (id) => apiRequest(`/materias/${id}`),
    create: (data) => apiRequest('/materias', 'POST', data),
    update: (id, data) => apiRequest(`/materias/${id}`, 'PUT', data),
    delete: (id) => apiRequest(`/materias/${id}`, 'DELETE')
};

// ============================================
// PROFESSORES API
// ============================================
const ProfessorAPI = {
    getAll: () => apiRequest('/professores'),
    getById: (id) => apiRequest(`/professores/${id}`),
    create: (data) => apiRequest('/professores', 'POST', data),
    update: (id, data) => apiRequest(`/professores/${id}`, 'PUT', data),
    delete: (id) => apiRequest(`/professores/${id}`, 'DELETE')
};

// ============================================
// MATRÍCULAS API
// ============================================
const MatriculaAPI = {
    getAll: () => apiRequest('/matriculas'),
    getById: (id) => apiRequest(`/matriculas/${id}`),
    getByAluno: (alunoId) => apiRequest(`/matriculas/aluno/${alunoId}`),
    getByCursoAndPeriodo: (cursoId, ano, semestre) => apiRequest(`/matriculas/curso/${cursoId}/ano/${ano}/semestre/${semestre}`),
    getAtivasByCurso: (cursoId) => apiRequest(`/matriculas/curso/${cursoId}/ativas`),
    create: (data) => apiRequest('/matriculas', 'POST', data),
    updateMaterias: (id, ids) => apiRequest(`/matriculas/${id}/materias`, 'PUT', ids),
    updateStatus: (id, status) => apiRequest(`/matriculas/${id}/status?status=${status}`, 'PATCH'),
    delete: (id) => apiRequest(`/matriculas/${id}`, 'DELETE')
};

// ============================================
// NOTAS API
// ============================================
const NotaAPI = {
    getAll: () => apiRequest('/notas'),
    getByMatricula: (matriculaId) => apiRequest(`/notas/matricula/${matriculaId}`),
    getByAluno: (alunoId) => apiRequest(`/notas/aluno/${alunoId}`),
    getByMateria: (materiaId) => apiRequest(`/notas/materia/${materiaId}`),
    save: (data) => apiRequest('/notas', 'POST', data),
    delete: (id) => apiRequest(`/notas/${id}`, 'DELETE')
};

// ============================================
// DOAÇÕES API
// ============================================
const DoacaoAPI = {
    getAll: () => apiRequest('/doacoes'),
    getById: (id) => apiRequest(`/doacoes/${id}`),
    create: (data) => apiRequest('/doacoes', 'POST', data),
    update: (id, data) => apiRequest(`/doacoes/${id}`, 'PUT', data),
    delete: (id) => apiRequest(`/doacoes/${id}`, 'DELETE'),
    getDashboard: () => apiRequest('/doacoes/dashboard')
};

// ============================================
// DASHBOARD API
// ============================================
const DashboardAPI = {
    getData: () => apiRequest('/dashboard')
};

// ============================================
// RELATÓRIOS API
// ============================================
const RelatorioAPI = {
    getIndicadores: () => apiRequest('/relatorios/indicadores'),
    getBoletim: (alunoId) => apiRequest(`/relatorios/boletim/${alunoId}`),
    getRendimentoCursos: () => apiRequest('/relatorios/rendimento-cursos'),
    getTaxaAprovacao: () => apiRequest('/relatorios/taxa-aprovacao')
};

// ============================================
// ENDEREÇO API (ViaCEP)
// ============================================
const EnderecoAPI = {
    buscarCep: (cep) => apiRequest(`/endereco/cep/${cep}`)
};