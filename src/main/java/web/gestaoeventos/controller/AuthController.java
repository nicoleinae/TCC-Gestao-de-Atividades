package web.gestaoeventos.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import web.gestaoeventos.dto.CadastroDtos;
import web.gestaoeventos.dto.LoginDtos;
import web.gestaoeventos.dto.RecuperacaoSenhaDtos;
import web.gestaoeventos.service.CadastroService;
import web.gestaoeventos.service.LoginService;
import web.gestaoeventos.service.RecuperacaoSenhaService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final CadastroService cadastroService;
    private final LoginService loginService;
    private final RecuperacaoSenhaService recuperacaoSenhaService;

    public AuthController(
            CadastroService cadastroService,
            LoginService loginService,
            RecuperacaoSenhaService recuperacaoSenhaService) {
        this.cadastroService = cadastroService;
        this.loginService = loginService;
        this.recuperacaoSenhaService = recuperacaoSenhaService;
    }

    @PostMapping("/login")
    public LoginDtos.TokenResponse login(@Valid @RequestBody LoginDtos.LoginRequest request) {
        return loginService.login(request);
    }

    @PostMapping("/cadastro")
    public ResponseEntity<Void> cadastrar(
            @Valid @RequestBody CadastroDtos.CadastroRequest request) {
        cadastroService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/recuperacao-senha/solicitar")
    public RecuperacaoSenhaDtos.MensagemResponse solicitarRecuperacao(
            @Valid @RequestBody RecuperacaoSenhaDtos.SolicitarRecuperacaoRequest request) {
        return recuperacaoSenhaService.solicitarRecuperacao(request.email());
    }

    @PostMapping("/recuperacao-senha/redefinir")
    public RecuperacaoSenhaDtos.MensagemResponse redefinirSenha(
            @Valid @RequestBody RecuperacaoSenhaDtos.RedefinirSenhaRequest request) {
        return recuperacaoSenhaService.redefinirSenha(request.token(), request.novaSenha());
    }

//    @ExceptionHandler(AuthenticationException.class)
//    public ResponseEntity<Void> credenciaisInvalidas(AuthenticationException exception) {
//        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
//    }
}
