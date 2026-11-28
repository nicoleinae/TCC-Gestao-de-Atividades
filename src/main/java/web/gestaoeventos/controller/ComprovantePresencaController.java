package web.gestaoeventos.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import web.gestaoeventos.dto.ComprovantePresencaDtos;
import web.gestaoeventos.service.ComprovantePresencaService;

import java.util.List;

@RestController
public class ComprovantePresencaController {

    private final ComprovantePresencaService comprovantePresencaService;

    public ComprovantePresencaController(ComprovantePresencaService comprovantePresencaService) {
        this.comprovantePresencaService = comprovantePresencaService;
    }

    @GetMapping("/comprovantes-presenca/meus")
    public List<ComprovantePresencaDtos.ComprovantePresencaResponse> listarMeus(
            Authentication authentication) {
        return comprovantePresencaService.listarDoParticipante(authentication.getName());
    }

    @PostMapping("/atividades/{atividadeId}/comprovantes-presenca")
    public List<ComprovantePresencaDtos.ComprovantePresencaResponse> emitirParaAtividade(
            Authentication authentication,
            @PathVariable Long atividadeId) {
        return comprovantePresencaService.emitirParaAtividade(
                authentication.getName(),
                atividadeId);
    }

    @GetMapping("/inscricoes/{inscricaoId}/comprovante-presenca")
    public ComprovantePresencaDtos.ComprovantePresencaResponse buscarPorInscricao(
            Authentication authentication,
            @PathVariable Long inscricaoId) {
        return comprovantePresencaService.buscarPorInscricao(authentication.getName(), inscricaoId);
    }

    @GetMapping("/comprovantes-presenca/{comprovantePresencaId}/arquivo")
    public ResponseEntity<byte[]> baixarArquivo(
            Authentication authentication,
            @PathVariable Long comprovantePresencaId) {
        byte[] arquivo = comprovantePresencaService.baixarArquivo(
                authentication.getName(),
                comprovantePresencaId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("comprovante-presenca-" + comprovantePresencaId + ".pdf")
                                .build()
                                .toString())
                .body(arquivo);
    }

    @GetMapping("/comprovantes-presenca/validar/{codigoValidacao}")
    public ComprovantePresencaDtos.ValidacaoComprovantePresencaResponse validar(
            @PathVariable String codigoValidacao) {
        return comprovantePresencaService.validar(codigoValidacao);
    }
}
