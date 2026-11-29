package web.gestaoeventos.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class RecuperacaoSenhaDtos {

    private RecuperacaoSenhaDtos() {
    }

    public record SolicitarRecuperacaoRequest(
            @NotBlank @Email @Size(max = 150) String email) {
    }

    public record RedefinirSenhaRequest(
            @NotBlank @Size(min = 20, max = 100) String token,
            @NotBlank @Size(min = 8, max = 72) String novaSenha) {
    }

    public record MensagemResponse(String mensagem) {
    }
}
