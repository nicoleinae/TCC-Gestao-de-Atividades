package web.gestaoeventos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.enums.StatusAtividade;

import java.util.List;
import java.util.Optional;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findAtividadesByAtivoTrue();

    @Query("""
            select distinct atividade
            from Atividade atividade
            where atividade.ativo = true
              and (
                atividade.status = :statusPublicada
                or atividade.instituicao.id in (
                    select instituicao.id
                    from Usuario usuario join usuario.instituicoes instituicao
                    where usuario.id = :usuarioId
                )
                or atividade.id in (
                    select vinculo.atividade.id
                    from AuxiliarAtividade vinculo
                    where vinculo.auxiliar.id = :usuarioId and vinculo.ativo = true
                )
              )
            """)
    List<Atividade> findVisiveisParaUsuario(
            @Param("usuarioId") Long usuarioId,
            @Param("statusPublicada") StatusAtividade statusPublicada);

    @Query("""
            select atividade
            from Atividade atividade
            where atividade.id = :atividadeId
              and atividade.ativo = true
              and (
                atividade.status = :statusPublicada
                or atividade.instituicao.id in (
                    select instituicao.id
                    from Usuario usuario join usuario.instituicoes instituicao
                    where usuario.id = :usuarioId
                )
                or atividade.id in (
                    select vinculo.atividade.id
                    from AuxiliarAtividade vinculo
                    where vinculo.auxiliar.id = :usuarioId and vinculo.ativo = true
                )
              )
            """)
    Optional<Atividade> findVisivelPorIdParaUsuario(
            @Param("atividadeId") Long atividadeId,
            @Param("usuarioId") Long usuarioId,
            @Param("statusPublicada") StatusAtividade statusPublicada);

    Optional<Atividade> findByIdAndAtivoTrue(Long id);

    List<Atividade> findAllByInstituicao_IdAndStatusIn(
            Long instituicaoId,
            List<StatusAtividade> statuses);
}
