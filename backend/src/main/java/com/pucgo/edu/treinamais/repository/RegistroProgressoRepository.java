package com.pucgo.edu.treinamais.repository;

import com.pucgo.edu.treinamais.localModel.RegistroProgresso;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegistroProgressoRepository extends JpaRepository<RegistroProgresso, Long> {

    @EntityGraph(attributePaths = "fotos")
    List<RegistroProgresso> findByAlunoIdOrderByDataRegistroDescIdDesc(Long alunoId);

    @EntityGraph(attributePaths = "fotos")
    Optional<RegistroProgresso> findByIdAndAlunoId(Long id, Long alunoId);
}
