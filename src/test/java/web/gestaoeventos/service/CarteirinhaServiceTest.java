package web.gestaoeventos.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.repository.UsuarioRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CarteirinhaServiceTest {

    private static final String ENCRYPTION_SECRET =
            "teste-segredo-de-criptografia-da-carteirinha";

    @Test
    void criaCodigoAleatorioEArmazenaHashECodigoCriptografado() {
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario();
        usuario.setEmail("pessoa@example.com");
        when(usuarioRepository.findByEmailIgnoreCaseForUpdate("pessoa@example.com"))
                .thenReturn(Optional.of(usuario));
        CarteirinhaService service = new CarteirinhaService(usuarioRepository, ENCRYPTION_SECRET);

        var result = service.obterOuCriar("pessoa@example.com");
        String codigo = result.response().codigo();

        assertTrue(result.criada());
        assertEquals(43, codigo.length());
        assertNotEquals(codigo, usuario.getCarteirinhaHash());
        assertNotEquals(codigo, usuario.getCarteirinhaCodigoCriptografado());
        assertEquals(CarteirinhaService.hash(codigo), usuario.getCarteirinhaHash());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void chamadasPosterioresRetornamOMesmoCodigoEGetPodeRecuperaLo() {
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario();
        usuario.setEmail("pessoa@example.com");
        when(usuarioRepository.findByEmailIgnoreCaseForUpdate("pessoa@example.com"))
                .thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByEmailIgnoreCase("pessoa@example.com"))
                .thenReturn(Optional.of(usuario));
        CarteirinhaService service = new CarteirinhaService(usuarioRepository, ENCRYPTION_SECRET);

        var primeiraCriacao = service.obterOuCriar("pessoa@example.com");
        var chamadaPosterior = service.obterOuCriar("pessoa@example.com");

        assertEquals(primeiraCriacao.response(), chamadaPosterior.response());
        assertTrue(primeiraCriacao.criada());
        assertFalse(chamadaPosterior.criada());
        assertEquals(primeiraCriacao.response(), service.buscar("pessoa@example.com"));
        verify(usuarioRepository, times(1)).save(usuario);
    }

    @Test
    void criaNovoCodigoUmaVezParaCarteirinhaLegadaSemCodigoCriptografado() {
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario();
        usuario.setEmail("pessoa@example.com");
        usuario.setCarteirinhaHash(CarteirinhaService.hash("codigo-legado"));
        when(usuarioRepository.findByEmailIgnoreCaseForUpdate("pessoa@example.com"))
                .thenReturn(Optional.of(usuario));
        CarteirinhaService service = new CarteirinhaService(usuarioRepository, ENCRYPTION_SECRET);

        var result = service.obterOuCriar("pessoa@example.com");

        assertTrue(result.criada());
        assertNotEquals("codigo-legado", result.response().codigo());
        assertEquals(
                CarteirinhaService.hash(result.response().codigo()),
                usuario.getCarteirinhaHash());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void getRetornaNotFoundQuandoUsuarioAindaNaoTemCodigoRecuperavel() {
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario();
        usuario.setEmail("pessoa@example.com");
        when(usuarioRepository.findByEmailIgnoreCase("pessoa@example.com"))
                .thenReturn(Optional.of(usuario));
        CarteirinhaService service = new CarteirinhaService(usuarioRepository, ENCRYPTION_SECRET);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.buscar("pessoa@example.com"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
