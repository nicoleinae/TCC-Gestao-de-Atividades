package web.gestaoeventos.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import web.gestaoeventos.service.AuditoriaEventoService;

import java.io.IOException;

public class AuditoriaEventoFilter extends OncePerRequestFilter {

    private final AuditoriaEventoService auditoriaEventoService;

    public AuditoriaEventoFilter(AuditoriaEventoService auditoriaEventoService) {
        this.auditoriaEventoService = auditoriaEventoService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (isOperacaoDeEscrita(request.getMethod())) {
                Authentication authentication =
                        SecurityContextHolder.getContext().getAuthentication();
                String ator = authentication != null
                        && authentication.isAuthenticated()
                        && !"anonymousUser".equals(authentication.getPrincipal())
                        ? authentication.getName()
                        : null;
                auditoriaEventoService.registrar(
                        ator,
                        request.getMethod(),
                        request.getRequestURI(),
                        response.getStatus());
            }
        }
    }

    private boolean isOperacaoDeEscrita(String metodo) {
        return "POST".equalsIgnoreCase(metodo)
                || "PUT".equalsIgnoreCase(metodo)
                || "PATCH".equalsIgnoreCase(metodo)
                || "DELETE".equalsIgnoreCase(metodo);
    }
}
