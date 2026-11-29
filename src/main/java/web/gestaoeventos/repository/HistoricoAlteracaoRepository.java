package web.gestaoeventos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import web.gestaoeventos.entity.HistoricoAlteracao;

public interface HistoricoAlteracaoRepository extends JpaRepository<HistoricoAlteracao, Long> {
}
