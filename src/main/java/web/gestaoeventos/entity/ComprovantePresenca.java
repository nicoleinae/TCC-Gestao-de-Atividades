package web.gestaoeventos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ComprovantePresenca")
@Getter @Setter
public class ComprovantePresenca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inscricao_id", nullable = false, unique = true)
    private Inscricao inscricao;

    @Column(name = "codigo_validacao", unique = true, length = 43)
    private String codigoValidacao;

    @Column(name = "nome_participante", length = 150)
    private String nomeParticipante;

    @Column(name = "nome_atividade", length = 200)
    private String nomeAtividade;

    @Column(name = "nome_instituicao", length = 150)
    private String nomeInstituicao;

    @Column(name = "data_inicio")
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(name = "local_realizacao", length = 255)
    private String localRealizacao;

    @Column(name = "carga_horaria")
    private Integer cargaHoraria;

    @Column(name = "nome_responsavel", length = 150)
    private String nomeResponsavel;

    @Column(name = "cargo_responsavel", length = 100)
    private String cargoResponsavel;

    @CreationTimestamp
    @Column(name = "data_emissao", nullable = false, updatable = false)
    private LocalDateTime dataEmissao;

}
