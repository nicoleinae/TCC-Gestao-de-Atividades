package web.gestaoeventos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import web.gestaoeventos.entity.enums.Sexo;

import java.time.LocalDate;
import java.util.Set;

public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    public record UsuarioResponse(
            Long id,
            String nome,
            String cpf,
            LocalDate dataNascimento,
            Sexo sexo,
            String email,
            String telefone,
            boolean ativo,
            Set<Long> instituicaoIds) {
    }

    public record AtualizarUsuarioRequest(
            @NotBlank @Size(max = 150) String nome,
            Sexo sexo,
            @Size(max = 20) String telefone,
            @Size(max = 255) String logradouro,
            @Size(max = 20) String numero,
            @Size(max = 100) String complemento,
            @Size(max = 100) String bairro,
            @Size(max = 100) String cidade,
            @Size(min = 2, max = 2) String estado,
            @Pattern(regexp = "\\d{8}", message = "CEP deve conter exatamente 8 dígitos") String cep) {
    }

    public record UsuarioMeResponse(
            Long id,
            String nome,
            Sexo sexo,
            String telefone,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String estado,
            String cep) {
    }
}
