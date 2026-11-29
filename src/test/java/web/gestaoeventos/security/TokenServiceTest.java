package web.gestaoeventos.security;

import org.junit.jupiter.api.Test;
import web.gestaoeventos.entity.Usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TokenServiceTest {

    @Test
    void geraEValidaTokenJwtAssinado() {
        TokenService service = new TokenService("segredo-de-teste-muito-forte", 60_000L);
        Usuario usuario = new Usuario();
        usuario.setEmail("maria@example.com");

        String token = service.gerar(usuario);

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
        assertEquals("maria@example.com", service.emailSeValido(token));
    }

    @Test
    void rejeitaTokenComAssinaturaAdulteradaOuOutroSegredo() {
        TokenService emissor = new TokenService("segredo-original", 60_000L);
        TokenService validador = new TokenService("segredo-diferente", 60_000L);
        Usuario usuario = new Usuario();
        usuario.setEmail("maria@example.com");

        String token = emissor.gerar(usuario);

        assertNull(validador.emailSeValido(token));
        assertNull(emissor.emailSeValido(token + "x"));
    }

    @Test
    void rejeitaTokenExpiradoOuMalformado() {
        TokenService expirado = new TokenService("segredo-de-teste", -1_000L);
        Usuario usuario = new Usuario();
        usuario.setEmail("maria@example.com");

        String token = expirado.gerar(usuario);

        assertNull(expirado.emailSeValido(token));
        assertNull(expirado.emailSeValido("token-invalido"));
        assertNull(expirado.emailSeValido("a.b.c"));
    }
}
