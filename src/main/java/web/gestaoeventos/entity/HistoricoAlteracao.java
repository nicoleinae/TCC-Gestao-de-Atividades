package web.gestaoeventos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import web.gestaoeventos.entity.enums.AcaoAuditoria;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "HistoricoAlteracao",
        indexes = {
                @Index(name = "idx_historico_entidade", columnList = "entidade, entidade_id"),
                @Index(name = "idx_historico_ocorrido_em", columnList = "ocorrido_em")
        }
)
@Getter
@Setter
public class HistoricoAlteracao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entidade", nullable = false, length = 60)
    private String entidade;

    @Column(name = "entidade_id", nullable = false)
    private Long entidadeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "acao", nullable = false, length = 20)
    private AcaoAuditoria acao;

    @Column(name = "ator_email", length = 150)
    private String atorEmail;

    @Lob
    @Column(name = "dados_anteriores", columnDefinition = "LONGTEXT")
    private String dadosAnteriores;

    @Lob
    @Column(name = "dados_novos", columnDefinition = "LONGTEXT")
    private String dadosNovos;

    @CreationTimestamp
    @Column(name = "ocorrido_em", nullable = false, updatable = false)
    private LocalDateTime ocorridoEm;
}
