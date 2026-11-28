package web.gestaoeventos.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import web.gestaoeventos.entity.ComprovantePresenca;

import java.util.List;
import java.util.Optional;

public interface ComprovantePresencaRepository extends JpaRepository<ComprovantePresenca, Long> {

    Optional<ComprovantePresenca> findByInscricaoId(Long inscricaoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ComprovantePresenca from ComprovantePresenca ComprovantePresenca "
            + "where ComprovantePresenca.inscricao.id = :inscricaoId")
    Optional<ComprovantePresenca> findByInscricaoIdForUpdate(
            @Param("inscricaoId") Long inscricaoId);

    Optional<ComprovantePresenca> findByIdAndInscricaoUsuarioEmailIgnoreCase(Long id, String email);

    Optional<ComprovantePresenca> findByCodigoValidacao(String codigoValidacao);

    @Query("""
            select ComprovantePresenca
            from ComprovantePresenca ComprovantePresenca
            join fetch ComprovantePresenca.inscricao inscricao
            where lower(inscricao.usuario.email) = lower(:email)
            order by ComprovantePresenca.dataEmissao desc
            """)
    List<ComprovantePresenca> findAllByParticipanteEmail(@Param("email") String email);
}
