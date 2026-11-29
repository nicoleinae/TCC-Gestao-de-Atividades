package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.entity.Login;
import web.gestaoeventos.entity.TokenRecuperacaoSenha;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.repository.LoginRepository;
import web.gestaoeventos.repository.TokenRecuperacaoSenhaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecuperacaoSenhaServiceTest {

    @Mock
    private LoginRepository loginRepository;
    @Mock
    private TokenRecuperacaoSenhaRepository tokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private HistoricoAlteracaoService historicoAlteracaoService;

    private RecuperacaoSenhaService service;

    @BeforeEach
    void setUp() {
        service = new RecuperacaoSenhaService(
                loginRepository,
                tokenRepository,
                passwordEncoder,
                historicoAlteracaoService,
                30,
                "http://localhost:3000");
    }

    @Test
    void solicitaRecuperacaoParaContaAtivaInvalidaTokensPendentesESalvaHash() {
        Usuario usuario = new Usuario();
        usuario.setAtivo(true);
        Login login = new Login();
        login.setId(7L);
        login.setEmail("maria@example.com");
        login.setUsuario(usuario);

        TokenRecuperacaoSenha anterior = new TokenRecuperacaoSenha();
        anterior.setUsado(false);

        when(loginRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(login));
        when(tokenRepository.findAllByLoginIdAndUsadoFalse(7L))
                .thenReturn(List.of(anterior));

        var response = service.solicitarRecuperacao(" Maria@Example.com ");

        assertNotNull(response.mensagem());
        assertTrue(anterior.isUsado());
        verify(tokenRepository).saveAll(List.of(anterior));

        ArgumentCaptor<TokenRecuperacaoSenha> captor =
                ArgumentCaptor.forClass(TokenRecuperacaoSenha.class);
        verify(tokenRepository).save(captor.capture());
        TokenRecuperacaoSenha novo = captor.getValue();
        assertEquals(64, novo.getTokenHash().length());
        assertFalse(novo.isUsado());
        assertTrue(novo.getExpiraEm().isAfter(LocalDateTime.now().plusMinutes(25)));
    }

    @Test
    void retornaMensagemGenericaSemSalvarQuandoEmailNaoExiste() {
        when(loginRepository.findByEmailIgnoreCase("desconhecido@example.com"))
                .thenReturn(Optional.empty());

        var response = service.solicitarRecuperacao("desconhecido@example.com");

        assertNotNull(response.mensagem());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void redefineSenhaComTokenValidoEMarcaTokenComoUsado() {
        String tokenPlano = "A".repeat(43);
        Usuario usuario = new Usuario();
        usuario.setAtivo(true);
        Login login = new Login();
        login.setId(7L);
        login.setEmail("maria@example.com");
        login.setUsuario(usuario);

        TokenRecuperacaoSenha registro = new TokenRecuperacaoSenha();
        registro.setLogin(login);
        registro.setTokenHash(RecuperacaoSenhaService.hash(tokenPlano));
        registro.setExpiraEm(LocalDateTime.now().plusMinutes(15));
        registro.setUsado(false);

        when(tokenRepository.findByTokenHash(RecuperacaoSenhaService.hash(tokenPlano)))
                .thenReturn(Optional.of(registro));
        when(passwordEncoder.encode("NovaSenha123")).thenReturn("$2a$12$novoHash");

        var response = service.redefinirSenha(tokenPlano, "NovaSenha123");

        assertEquals("Senha redefinida com sucesso.", response.mensagem());
        assertEquals("$2a$12$novoHash", login.getSenha());
        assertTrue(registro.isUsado());
        verify(loginRepository).save(login);
        verify(tokenRepository).save(registro);
        verify(historicoAlteracaoService).registrar(
                "Login",
                7L,
                AcaoAuditoria.ATUALIZAR,
                "maria@example.com",
                null,
                Map.of("evento", "REDEFINICAO_SENHA"));
    }

    @Test
    void rejeitaTokenExpirado() {
        String tokenPlano = "B".repeat(43);
        Usuario usuario = new Usuario();
        usuario.setAtivo(true);
        Login login = new Login();
        login.setUsuario(usuario);

        TokenRecuperacaoSenha registro = new TokenRecuperacaoSenha();
        registro.setLogin(login);
        registro.setExpiraEm(LocalDateTime.now().minusMinutes(1));
        registro.setUsado(false);

        when(tokenRepository.findByTokenHash(RecuperacaoSenhaService.hash(tokenPlano)))
                .thenReturn(Optional.of(registro));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.redefinirSenha(tokenPlano, "NovaSenha123"));

        assertEquals(400, exception.getStatusCode().value());
        verify(loginRepository, never()).save(any());
    }

    @Test
    void rejeitaTokenJaUtilizado() {
        String tokenPlano = "C".repeat(43);
        Usuario usuario = new Usuario();
        usuario.setAtivo(true);
        Login login = new Login();
        login.setUsuario(usuario);

        TokenRecuperacaoSenha registro = new TokenRecuperacaoSenha();
        registro.setLogin(login);
        registro.setExpiraEm(LocalDateTime.now().plusMinutes(15));
        registro.setUsado(true);

        when(tokenRepository.findByTokenHash(RecuperacaoSenhaService.hash(tokenPlano)))
                .thenReturn(Optional.of(registro));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.redefinirSenha(tokenPlano, "NovaSenha123"));

        assertEquals(400, exception.getStatusCode().value());
        verify(loginRepository, never()).save(any());
    }
}
