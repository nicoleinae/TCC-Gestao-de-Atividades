package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.CadastroDtos.CadastroRequest;
import web.gestaoeventos.entity.Login;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.Sexo;
import web.gestaoeventos.mapper.AuthMapper;
import web.gestaoeventos.repository.LoginRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CadastroServiceTest {

    @Mock
    private LoginRepository loginRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private AuthMapper authMapper;

    private CadastroService service;

    @BeforeEach
    void setUp() {
        service = new CadastroService(
                loginRepository,
                passwordEncoder,
                usuarioRepository,
                authMapper);
    }

    @Test
    void cadastraUsuarioELoginComSenhaCodificada() {
        CadastroRequest request = requestPadrao();
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        Login login = new Login();

        when(authMapper.normalizarEmail(request.email())).thenReturn("maria@example.com");
        when(authMapper.normalizarCpf(request.cpf())).thenReturn("12345678901");
        when(usuarioRepository.existsByEmailIgnoreCase("maria@example.com")).thenReturn(false);
        when(loginRepository.existsByEmailIgnoreCase("maria@example.com")).thenReturn(false);
        when(usuarioRepository.existsByCpf("12345678901")).thenReturn(false);
        when(authMapper.toUsuario(request)).thenReturn(usuario);
        when(usuarioRepository.save(usuario)).thenReturn(usuario);
        when(passwordEncoder.encode("SenhaForte123")).thenReturn("$2a$12$hash");
        when(authMapper.toLogin(usuario, "maria@example.com", "$2a$12$hash")).thenReturn(login);

        service.cadastrar(request);

        verify(usuarioRepository).save(usuario);
        verify(passwordEncoder).encode("SenhaForte123");
        verify(loginRepository).save(login);
    }

    @Test
    void rejeitaCadastroQuandoEmailJaExiste() {
        CadastroRequest request = requestPadrao();
        when(authMapper.normalizarEmail(request.email())).thenReturn("maria@example.com");
        when(authMapper.normalizarCpf(request.cpf())).thenReturn("12345678901");
        when(usuarioRepository.existsByEmailIgnoreCase("maria@example.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.cadastrar(request));

        assertEquals(409, exception.getStatusCode().value());
        verify(usuarioRepository, never()).save(any());
        verify(loginRepository, never()).save(any());
    }

    @Test
    void rejeitaCadastroQuandoCpfJaExiste() {
        CadastroRequest request = requestPadrao();
        when(authMapper.normalizarEmail(request.email())).thenReturn("maria@example.com");
        when(authMapper.normalizarCpf(request.cpf())).thenReturn("12345678901");
        when(usuarioRepository.existsByEmailIgnoreCase("maria@example.com")).thenReturn(false);
        when(loginRepository.existsByEmailIgnoreCase("maria@example.com")).thenReturn(false);
        when(usuarioRepository.existsByCpf("12345678901")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.cadastrar(request));

        assertEquals(409, exception.getStatusCode().value());
        verify(usuarioRepository, never()).save(any());
        verify(loginRepository, never()).save(any());
    }

    private CadastroRequest requestPadrao() {
        return new CadastroRequest(
                "Maria Silva",
                "12345678901",
                LocalDate.of(1995, 5, 20),
                Sexo.FEMININO,
                "Maria@Example.com",
                "SenhaForte123",
                "11999999999",
                "Rua Central",
                "100",
                null,
                "Centro",
                "Sao Paulo",
                "SP",
                "01001000");
    }
}
