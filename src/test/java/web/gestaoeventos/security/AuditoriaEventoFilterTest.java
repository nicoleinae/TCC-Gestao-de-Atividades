package web.gestaoeventos.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import web.gestaoeventos.service.AuditoriaEventoService;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class AuditoriaEventoFilterTest {

    private final AuditoriaEventoService auditoriaEventoService =
            mock(AuditoriaEventoService.class);
    private final AuditoriaEventoFilter filter =
            new AuditoriaEventoFilter(auditoriaEventoService);

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registraAtorRotaMetodoEStatusDeOperacaoDeEscrita() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("colaborador@example.com", null, List.of()));
        MockHttpServletRequest request = new MockHttpServletRequest(
                "POST", "/atividades/12/comprovantes-presenca");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) ->
                ((MockHttpServletResponse) servletResponse).setStatus(200);

        filter.doFilter(request, response, chain);

        verify(auditoriaEventoService).registrar(
                "colaborador@example.com",
                "POST",
                "/atividades/12/comprovantes-presenca",
                200);
    }

    @Test
    void naoRegistraConsultasDeLeitura() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/atividades");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
        });

        verify(auditoriaEventoService, never()).registrar(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyInt());
    }
}
