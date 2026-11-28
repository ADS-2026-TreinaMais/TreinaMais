package com.pucgo.edu.treinamais.repository;

import com.pucgo.edu.treinamais.localModel.FotoAluno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FotoAlunoRepository extends JpaRepository<FotoAluno, Long> {
}
