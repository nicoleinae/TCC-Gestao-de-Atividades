package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.LoginDtos.LoginRequest;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.repository.UsuarioRepository;
import web.gestaoeventos.security.TokenService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private TokenService tokenService;
    @Mock
    private UsuarioRepository usuarioRepository;

    private LoginService service;

    @BeforeEach
    void setUp() {
        service = new LoginService(authenticationManager, tokenService, usuarioRepository);
    }

    @Test
    void autenticaERetornaTokenBearer() {
        Authentication authentication = mock(Authentication.class);
        Usuario usuario = new Usuario();
        usuario.setEmail("maria@example.com");

        when(authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken("maria@example.com", "SenhaForte123")))
                .thenReturn(authentication);
        when(authentication.getName()).thenReturn("maria@example.com");
        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(tokenService.gerar(usuario)).thenReturn("jwt-assinado");

        var response = service.login(new LoginRequest(" Maria@Example.com ", "SenhaForte123"));

        assertEquals("jwt-assinado", response.token());
        assertEquals("Bearer", response.tipo());
    }

    @Test
    void propagaErroQuandoCredenciaisSaoInvalidas() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Credenciais inválidas"));

        assertThrows(
                BadCredentialsException.class,
                () -> service.login(new LoginRequest("maria@example.com", "SenhaErrada")));
        verify(tokenService, never()).gerar(any());
    }

    @Test
    void retorna401QuandoUsuarioNaoEncontradoAposAutenticacao() {
        Authentication authentication = mock(Authentication.class);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(authentication.getName()).thenReturn("maria@example.com");
        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.login(new LoginRequest("maria@example.com", "SenhaForte123")));

        assertEquals(401, exception.getStatusCode().value());
    }
}
