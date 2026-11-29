package web.gestaoeventos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import web.gestaoeventos.entity.TokenRecuperacaoSenha;

import java.util.List;
import java.util.Optional;

public interface TokenRecuperacaoSenhaRepository extends JpaRepository<TokenRecuperacaoSenha, Long> {

    Optional<TokenRecuperacaoSenha> findByTokenHash(String tokenHash);

    List<TokenRecuperacaoSenha> findAllByLoginIdAndUsadoFalse(Long loginId);
}
