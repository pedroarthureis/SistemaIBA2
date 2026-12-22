package com.iba.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.Period;

@Entity
@Table(name = "professor", uniqueConstraints = @UniqueConstraint(
    name = "uk_professor_estrangeiro", columnNames = {"tipo_documento", "numero_documento"}))
@Data
@lombok.ToString(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@AllArgsConstructor
public class ProfessorModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @lombok.ToString.Include
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(unique = true)
    private String cpf;

    @Column(name = "tipo_documento", length = 10)
    private String tipoDocumento;

    @Column(name = "numero_documento", length = 30)
    private String numeroDocumento;

    // Os cadastros legados só tinham CPF. Sem documento, exigimos regularização ao editar.
    public String getTipoDocumento() {
        return tipoDocumento == null && cpf != null && !cpf.isBlank() ? "CPF" : tipoDocumento;
    }

    private String rg;
    
    private String email;
    
    private String telefone;
    
    private String endereco;
    
    private String cidade;
    
    private String estado;
    
    private String cep;
    
    private String bairro;
    
    private String numero;
    
    private String complemento;
    
    private LocalDate dataNascimento;
    
    private String area;
    
    private String especializacao;
    
    private LocalDate dataContratacao;
    
    @Enumerated(EnumType.STRING)
    private StatusProfessor status = StatusProfessor.ATIVO;
    
    @Transient
    private Integer idade;

    public Integer getIdade() {
        if (dataNascimento == null) return null;
        return Period.between(dataNascimento, LocalDate.now()).getYears();
    }
    
    @PrePersist
    protected void onCreate() {
        if (dataContratacao == null) {
            dataContratacao = LocalDate.now();
        }
    }
    
    public enum StatusProfessor {
        ATIVO, AFASTADO, DESLIGADO
    }
}