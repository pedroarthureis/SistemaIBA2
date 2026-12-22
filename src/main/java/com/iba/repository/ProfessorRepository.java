package com.iba.repository;

import com.iba.model.ProfessorModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface ProfessorRepository extends JpaRepository<ProfessorModel, Long> {
    Optional<ProfessorModel> findByCpf(String cpf);
    @Query("""
        select count(p) > 0 from ProfessorModel p
        where (:id is null or p.id <> :id)
        and replace(replace(trim(p.cpf), '.', ''), '-', '') = :cpf
        """)
    boolean cpfEmUso(@Param("cpf") String cpf, @Param("id") Long id);

    @Query("""
        select count(p) > 0 from ProfessorModel p
        where (:id is null or p.id <> :id)
        and p.tipoDocumento = :tipo and p.numeroDocumento = :numero
        """)
    boolean estrangeiroEmUso(@Param("tipo") String tipo, @Param("numero") String numero, @Param("id") Long id);
    Optional<ProfessorModel> findByEmail(String email);
}