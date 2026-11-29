package web.gestaoeventos.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.UsuarioDtos.AtualizarUsuarioRequest;
import web.gestaoeventos.dto.UsuarioDtos.UsuarioMeResponse;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.mapper.UsuarioMapper;
import web.gestaoeventos.repository.UsuarioRepository;

@Slf4j
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final HistoricoAlteracaoService historicoAlteracaoService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            UsuarioMapper usuarioMapper,
            HistoricoAlteracaoService historicoAlteracaoService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioMapper = usuarioMapper;
        this.historicoAlteracaoService = historicoAlteracaoService;
    }

    @Transactional(readOnly = true)
    public UsuarioMeResponse buscarUsuarioAutenticado(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .map(usuarioMapper::toMeResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário autenticado não encontrado"));
    }

    @Transactional
    public UsuarioMeResponse atualizarUsuarioAutenticado(
            String email,
            AtualizarUsuarioRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário autenticado não encontrado"));

        var antes = historicoAlteracaoService.snapshotUsuarioPerfil(usuario);
        usuario.setNome(request.nome().trim());
        usuario.setSexo(request.sexo());
        usuario.setTelefone(normalizarOpcional(request.telefone()));
        usuario.setLogradouro(normalizarOpcional(request.logradouro()));
        usuario.setNumero(normalizarOpcional(request.numero()));
        usuario.setComplemento(normalizarOpcional(request.complemento()));
        usuario.setBairro(normalizarOpcional(request.bairro()));
        usuario.setCidade(normalizarOpcional(request.cidade()));
        usuario.setEstado(normalizarOpcional(request.estado()) == null
                ? null : request.estado().trim().toUpperCase());
        usuario.setCep(normalizarOpcional(request.cep()));

        Usuario salvo = usuarioRepository.save(usuario);
        historicoAlteracaoService.registrar(
                "Usuario",
                salvo.getId(),
                AcaoAuditoria.ATUALIZAR,
                salvo.getEmail(),
                antes,
                historicoAlteracaoService.snapshotUsuarioPerfil(salvo));

        log.info("Perfil do usuário atualizado: usuarioId={}", salvo.getId());
        return usuarioMapper.toMeResponse(salvo);
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
