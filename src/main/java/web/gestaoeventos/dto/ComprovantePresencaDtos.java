package web.gestaoeventos.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ComprovantePresencaDtos {

    private ComprovantePresencaDtos() {
    }

    public record ComprovantePresencaResponse(
            Long id,
            Long inscricaoId,
            String codigoValidacao,
            String nomeParticipante,
            String nomeAtividade,
            String nomeInstituicao,
            LocalDateTime dataEmissao) {
    }

    public record ValidacaoComprovantePresencaResponse(
            String codigoValidacao,
            boolean valido,
            String nomeParticipante,
            String nomeAtividade,
            String nomeInstituicao,
            LocalDate dataInicio,
            LocalDate dataFim,
            Integer cargaHoraria,
            LocalDateTime dataEmissao) {
    }
}
