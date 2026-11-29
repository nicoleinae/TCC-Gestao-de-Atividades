package web.gestaoeventos.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.RecuperacaoSenhaDtos.MensagemResponse;
import web.gestaoeventos.entity.Login;
import web.gestaoeventos.entity.TokenRecuperacaoSenha;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.repository.LoginRepository;
import web.gestaoeventos.repository.TokenRecuperacaoSenhaRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
public class RecuperacaoSenhaService {

    private static final String MENSAGEM_SOLICITACAO =
            "Se o e-mail estiver cadastrado, enviamos as instruções para redefinir sua senha.";

    private final LoginRepository loginRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final HistoricoAlteracaoService historicoAlteracaoService;
    private final long expirationMinutes;
    private final String frontendBaseUrl;
    private final SecureRandom secureRandom = new SecureRandom();

    public RecuperacaoSenhaService(
            LoginRepository loginRepository,
            TokenRecuperacaoSenhaRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            HistoricoAlteracaoService historicoAlteracaoService,
            @Value("${app.security.password-reset-expiration-minutes:30}") long expirationMinutes,
            @Value("${app.comprovantes-presenca.url-base:http://localhost:3000}") String frontendBaseUrl) {
        this.loginRepository = loginRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.historicoAlteracaoService = historicoAlteracaoService;
        this.expirationMinutes = expirationMinutes;
        this.frontendBaseUrl = removerBarraFinal(frontendBaseUrl);
    }

    @Transactional
    public MensagemResponse solicitarRecuperacao(String email) {
        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        loginRepository.findByEmailIgnoreCase(emailNormalizado)
                .filter(login -> login.getUsuario() != null && login.getUsuario().isAtivo())
                .ifPresent(this::gerarERegistrarToken);
        return new MensagemResponse(MENSAGEM_SOLICITACAO);
    }

    @Transactional
    public MensagemResponse redefinirSenha(String token, String novaSenha) {
        String tokenLimpo = token.trim();
        TokenRecuperacaoSenha registro = tokenRepository.findByTokenHash(hash(tokenLimpo))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Token de recuperação inválido ou expirado"));

        if (registro.isUsado()
                || registro.getExpiraEm().isBefore(LocalDateTime.now())
                || registro.getLogin() == null
                || registro.getLogin().getUsuario() == null
                || !registro.getLogin().getUsuario().isAtivo()) {
            log.warn("Tentativa de redefinição de senha com token inválido, expirado ou já utilizado");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Token de recuperação inválido ou expirado");
        }

        Login login = registro.getLogin();
        login.setSenha(passwordEncoder.encode(novaSenha));
        loginRepository.save(login);

        registro.setUsado(true);
        tokenRepository.save(registro);

        historicoAlteracaoService.registrar(
                "Login",
                login.getId(),
                AcaoAuditoria.ATUALIZAR,
                login.getEmail(),
                null,
                Map.of("evento", "REDEFINICAO_SENHA"));

        log.info("Senha redefinida com sucesso: loginId={}", login.getId());
        return new MensagemResponse("Senha redefinida com sucesso.");
    }

    private void gerarERegistrarToken(Login login) {
        List<TokenRecuperacaoSenha> pendentes =
                tokenRepository.findAllByLoginIdAndUsadoFalse(login.getId());
        if (!pendentes.isEmpty()) {
            pendentes.forEach(item -> item.setUsado(true));
            tokenRepository.saveAll(pendentes);
        }

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String tokenPlano = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        TokenRecuperacaoSenha novoToken = new TokenRecuperacaoSenha();
        novoToken.setLogin(login);
        novoToken.setTokenHash(hash(tokenPlano));
        novoToken.setExpiraEm(LocalDateTime.now().plusMinutes(expirationMinutes));
        novoToken.setUsado(false);
        tokenRepository.save(novoToken);

        String link = frontendBaseUrl + "/redefinir-senha?token=" + tokenPlano;
        log.info(
                "[SIMULACAO EMAIL - RECUPERACAO DE SENHA] Para: {} | Codigo: {} | Link: {} | Expira em: {} min",
                login.getEmail(),
                tokenPlano,
                link,
                expirationMinutes);
    }

    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 não está disponível", exception);
        }
    }

    private static String removerBarraFinal(String url) {
        String result = url.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
