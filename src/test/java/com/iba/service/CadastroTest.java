package com.iba.service;

import com.iba.dto.AlunoDTO;
import com.iba.dto.ProfessorDTO;
import com.iba.model.AlunoModel;
import com.iba.model.ProfessorModel;
import com.iba.repository.AlunoRepository;
import com.iba.repository.ProfessorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CadastroTest {
    @Mock AlunoRepository alunos;
    @Mock ProfessorRepository professores;
    @InjectMocks AlunoService alunoService;
    @InjectMocks ProfessorService professorService;

    @Test
    void naoGravaSemIdentificacao() {
        assertThrows(IllegalArgumentException.class, () -> alunoService.create(new AlunoDTO()));
        assertThrows(IllegalArgumentException.class, () -> professorService.create(new ProfessorDTO()));
        verify(alunos, never()).save(any());
        verify(professores, never()).save(any());
    }

    @Test
    void rejeitaCpfDuplicadoNaEdicaoSemAlterarCadastro() {
        AlunoModel aluno = new AlunoModel();
        aluno.setId(2L);
        aluno.setCpf("14538220620");
        when(alunos.findById(2L)).thenReturn(Optional.of(aluno));
        when(alunos.cpfEmUso("52998224725", 2L)).thenReturn(true);
        AlunoDTO dto = new AlunoDTO();
        dto.setCpf("529.982.247-25");
        assertThrows(IllegalArgumentException.class, () -> alunoService.update(2L, dto));
        assertEquals("14538220620", aluno.getCpf());
        verify(alunos, never()).save(any());
    }

    @Test
    void rejeitaPassaporteDuplicadoAposNormalizar() {
        ProfessorDTO dto = new ProfessorDTO();
        dto.setNacionalidade("ESTRANGEIRA");
        dto.setTipoDocumento("PASSAPORTE");
        dto.setNumeroDocumento("ab-123");
        when(professores.estrangeiroEmUso("PASSAPORTE", "AB123", null)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> professorService.create(dto));
        verify(professores, never()).save(any());
    }

    @Test
    void trocaParaRneRemoveCpfAnterior() {
        ProfessorModel p = new ProfessorModel();
        p.setId(9L);
        p.setCpf("52998224725");
        when(professores.findById(9L)).thenReturn(Optional.of(p));
        when(professores.save(p)).thenReturn(p);
        ProfessorDTO dto = new ProfessorDTO();
        dto.setNacionalidade("ESTRANGEIRA");
        dto.setTipoDocumento("RNE");
        dto.setNumeroDocumento("a12345");
        ProfessorDTO resultado = professorService.update(9L, dto);
        assertNull(resultado.getCpf());
        assertEquals("A12345", resultado.getNumeroDocumento());
        assertEquals("RNE •••45", resultado.getDocumentoMascarado());
    }

    @Test
    void listagemEBuscaNaoEnviamDadosPessoaisDesnecessarios() {
        AlunoModel aluno = new AlunoModel();
        aluno.setCpf("145.382.206-20");
        aluno.setEmail("exemplo@example.org");
        aluno.setNomeMae("Teste");
        when(alunos.findAll()).thenReturn(List.of(aluno));
        when(alunos.searchByNome("Ana")).thenReturn(List.of(aluno));
        for (AlunoDTO a : List.of(alunoService.findAll().get(0), alunoService.searchByNome("Ana").get(0))) {
            assertEquals("CPF •••20", a.getDocumentoMascarado());
            assertNull(a.getCpf());
            assertNull(a.getEmail());
            assertNull(a.getNomeMae());
        }
    }
}
