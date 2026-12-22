package com.iba.service;

import com.iba.dto.AlunoDTO;
import com.iba.dto.CursoDTO;
import com.iba.model.AlunoModel;
import com.iba.model.MatriculaModel;
import com.iba.repository.AlunoRepository;
import lombok.RequiredArgsConstructor;
import com.iba.validation.Documento;
import com.iba.audit.AuditEvents;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlunoService {

    private final AlunoRepository alunoRepository;

    private AlunoDTO resumo(AlunoModel aluno) {
        AlunoDTO dto = new AlunoDTO();
        dto.setId(aluno.getId());
        dto.setMatricula(aluno.getMatricula());
        dto.setNome(aluno.getNome());
        dto.setStatus(aluno.getStatus().name());
        dto.setDocumentoMascarado(Documento.mascara(aluno.getTipoDocumento(), aluno.getCpf(), aluno.getNumeroDocumento()));
        dto.setTotalMatriculas(aluno.getMatriculas() == null ? 0 : aluno.getMatriculas().size());
        if (aluno.getMatriculas() != null) {
            aluno.getMatriculas().stream()
                .filter(m -> m.getStatus() == MatriculaModel.StatusMatricula.CURSANDO)
                .findFirst().ifPresent(m -> {
                    CursoDTO curso = new CursoDTO();
                    curso.setId(m.getCurso().getId());
                    curso.setNome(m.getCurso().getNome());
                    dto.setCursoAtual(curso);
                });
        }
        return dto;
    }

    private AlunoDTO toDTO(AlunoModel aluno) {
        AlunoDTO dto = resumo(aluno);
        String tipo = aluno.getTipoDocumento();
        dto.setTipoDocumento(tipo);
        dto.setNacionalidade(tipo == null ? null : "CPF".equals(tipo) ? "BRASILEIRA" : "ESTRANGEIRA");
        dto.setNumeroDocumento(aluno.getNumeroDocumento());
        dto.setCpf(aluno.getCpf());
        dto.setRg(aluno.getRg());
        dto.setEmail(aluno.getEmail());
        dto.setTelefone(aluno.getTelefone());
        dto.setEndereco(aluno.getEndereco());
        dto.setCidade(aluno.getCidade());
        dto.setEstado(aluno.getEstado());
        dto.setCep(aluno.getCep());
        dto.setBairro(aluno.getBairro());
        dto.setNumero(aluno.getNumero());
        dto.setComplemento(aluno.getComplemento());
        dto.setDataNascimento(aluno.getDataNascimento());
        dto.setIdade(aluno.getIdade());
        dto.setNaturalidade(aluno.getNaturalidade());
        dto.setNomePai(aluno.getNomePai());
        dto.setNomeMae(aluno.getNomeMae());
        dto.setDataCadastro(aluno.getDataCadastro());
        return dto;
    }

    private String gerarMatricula() {
        String ano = String.valueOf(LocalDate.now().getYear());
        long count = alunoRepository.count() + 1;
        String sequencial = String.format("%05d", count);
        return "IBA" + ano + sequencial;
    }

    @Transactional(readOnly = true)
    public List<AlunoDTO> findAll() {
        return alunoRepository.findAll().stream()
                .map(this::resumo)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AlunoDTO findById(Long id) {
        AlunoModel aluno = alunoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Aluno não encontrado"));
        return toDTO(aluno);
    }

    @Transactional(readOnly = true)
    public List<AlunoDTO> searchByNome(String nome) {
        return alunoRepository.searchByNome(nome).stream()
                .map(this::resumo)
                .collect(Collectors.toList());
    }

    private void identificar(AlunoModel pessoa, AlunoDTO dados) {
        Documento doc = Documento.validar(dados.getNacionalidade(), dados.getTipoDocumento(),
                dados.getCpf(), dados.getNumeroDocumento());
        boolean duplicado = doc.cpf() != null
                ? alunoRepository.cpfEmUso(doc.cpf(), pessoa.getId())
                : alunoRepository.estrangeiroEmUso(doc.tipo(), doc.numero(), pessoa.getId());
        if (duplicado) throw new IllegalArgumentException("Documento já cadastrado.");
        pessoa.setTipoDocumento(doc.tipo());
        pessoa.setCpf(doc.cpf());
        pessoa.setNumeroDocumento(doc.estrangeiro());
    }

    @Transactional
    public AlunoDTO create(AlunoDTO alunoDTO) {
        AlunoModel aluno = new AlunoModel();
        aluno.setMatricula(gerarMatricula());
        aluno.setNome(alunoDTO.getNome());
        identificar(aluno, alunoDTO);
        aluno.setRg(alunoDTO.getRg());
        aluno.setEmail(alunoDTO.getEmail());
        aluno.setTelefone(alunoDTO.getTelefone());
        aluno.setEndereco(alunoDTO.getEndereco());
        aluno.setCidade(alunoDTO.getCidade());
        aluno.setEstado(alunoDTO.getEstado());
        aluno.setCep(alunoDTO.getCep());
        aluno.setBairro(alunoDTO.getBairro());
        aluno.setNumero(alunoDTO.getNumero());
        aluno.setComplemento(alunoDTO.getComplemento());
        aluno.setDataNascimento(alunoDTO.getDataNascimento());
        aluno.setNaturalidade(alunoDTO.getNaturalidade());
        aluno.setNomePai(alunoDTO.getNomePai());
        aluno.setNomeMae(alunoDTO.getNomeMae());
        aluno.setStatus(AlunoModel.StatusAluno.ATIVO);

        AlunoModel saved = alunoRepository.save(aluno);
        AuditEvents.afterCommit("CREATE", "aluno", saved.getId());
        return toDTO(saved);
    }

    @Transactional
    public AlunoDTO update(Long id, AlunoDTO alunoDTO) {
        AlunoModel aluno = alunoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Aluno não encontrado"));

        if (alunoDTO.getNome() != null) aluno.setNome(alunoDTO.getNome());
        identificar(aluno, alunoDTO);
        if (alunoDTO.getRg() != null) aluno.setRg(alunoDTO.getRg());
        if (alunoDTO.getEmail() != null) aluno.setEmail(alunoDTO.getEmail());
        if (alunoDTO.getTelefone() != null) aluno.setTelefone(alunoDTO.getTelefone());
        if (alunoDTO.getEndereco() != null) aluno.setEndereco(alunoDTO.getEndereco());
        if (alunoDTO.getCidade() != null) aluno.setCidade(alunoDTO.getCidade());
        if (alunoDTO.getEstado() != null) aluno.setEstado(alunoDTO.getEstado());
        if (alunoDTO.getCep() != null) aluno.setCep(alunoDTO.getCep());
        if (alunoDTO.getBairro() != null) aluno.setBairro(alunoDTO.getBairro());
        if (alunoDTO.getNumero() != null) aluno.setNumero(alunoDTO.getNumero());
        if (alunoDTO.getComplemento() != null) aluno.setComplemento(alunoDTO.getComplemento());
        if (alunoDTO.getDataNascimento() != null) aluno.setDataNascimento(alunoDTO.getDataNascimento());
        if (alunoDTO.getNaturalidade() != null) aluno.setNaturalidade(alunoDTO.getNaturalidade());
        if (alunoDTO.getNomePai() != null) aluno.setNomePai(alunoDTO.getNomePai());
        if (alunoDTO.getNomeMae() != null) aluno.setNomeMae(alunoDTO.getNomeMae());

        AlunoModel saved = alunoRepository.save(aluno);
        AuditEvents.afterCommit("UPDATE", "aluno", saved.getId());
        return toDTO(saved);
    }

    @Transactional
    public AlunoDTO updateStatus(Long id, String status) {
        AlunoModel aluno = alunoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Aluno não encontrado"));
        
        aluno.setStatus(AlunoModel.StatusAluno.valueOf(status));
        AlunoModel saved = alunoRepository.save(aluno);
        AuditEvents.afterCommit("STATUS", "aluno", saved.getId());
        return toDTO(saved);
    }

    @Transactional
    public void delete(Long id) {
        AlunoModel aluno = alunoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Aluno não encontrado"));
        
        // Histórico concluído também é documento acadêmico. Desligue o aluno
        // em vez de apagar matrículas e notas por cascata.
        if (aluno.getMatriculas() != null && !aluno.getMatriculas().isEmpty()) {
            throw new IllegalArgumentException("Aluno possui histórico acadêmico. Altere o status em vez de excluir.");
        }
        
        alunoRepository.deleteById(id);
        AuditEvents.afterCommit("DELETE", "aluno", id);
    }
}