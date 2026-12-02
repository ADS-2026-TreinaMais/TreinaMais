package pucgoedu.treinamais.repository;

import pucgoedu.treinamais.localModel.AlunoTreino;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlunoTreinoRepository extends JpaRepository<AlunoTreino, Long> {
    List<AlunoTreino> findByAlunoId(Long alunoId);
    List<AlunoTreino> findByAlunoIdAndAtivoTrue(Long alunoId);
    List<AlunoTreino> findByTreinoId(Long treinoId);
    java.util.Optional<AlunoTreino> findByAlunoIdAndTreinoId(Long alunoId, Long treinoId);
    boolean existsByAlunoIdAndTreinoIdAndAtivoTrue(Long alunoId, Long treinoId);
    void deleteByAlunoIdAndTreinoId(Long alunoId, Long treinoId);
    void deleteByAlunoIdAndTreinoProfessorId(Long alunoId, Long professorId);
}
