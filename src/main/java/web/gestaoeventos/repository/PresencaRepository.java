package web.gestaoeventos.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import web.gestaoeventos.entity.Presenca;

import java.util.List;

public interface PresencaRepository extends JpaRepository<Presenca, Long> {

    boolean existsByInscricaoId(Long inscricaoId);

    boolean existsByInscricaoIdAndInscricaoUsuarioId(Long inscricaoId, Long usuarioId);

    @EntityGraph(attributePaths = {
            "inscricao",
            "inscricao.usuario",
            "inscricao.atividade",
            "inscricao.atividade.instituicao",
            "inscricao.atividade.instituicao.responsavel"
    })
    List<Presenca> findAllByInscricaoAtividadeId(Long atividadeId);
}
