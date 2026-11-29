package web.gestaoeventos.service;

import org.junit.jupiter.api.Test;
import web.gestaoeventos.dto.UsuarioDtos.AtualizarUsuarioRequest;
import web.gestaoeventos.dto.UsuarioDtos.UsuarioMeResponse;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.Sexo;
import web.gestaoeventos.mapper.UsuarioMapper;
import web.gestaoeventos.repository.HistoricoAlteracaoRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsuarioServiceTest {

    @Test
    void atualizaSomenteOsDadosDoPerfilDoUsuarioAutenticado() {
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        UsuarioMapper usuarioMapper = mock(UsuarioMapper.class);
        HistoricoAlteracaoRepository historicoRepository = mock(HistoricoAlteracaoRepository.class);
        HistoricoAlteracaoService historicoService = new HistoricoAlteracaoService(historicoRepository);
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setEmail("pessoa@example.com");
        usuario.setCpf("12345678901");
        usuario.setNome("Nome antigo");

        when(usuarioRepository.findByEmailIgnoreCase("pessoa@example.com"))
                .thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(usuario)).thenReturn(usuario);
        UsuarioMeResponse response = new UsuarioMeResponse(
                10L,
                "Maria Silva",
                Sexo.FEMININO,
                "11999999999",
                "Rua Central",
                "100",
                null,
                "Centro",
                "Sao Paulo",
                "SP",
                "01001000");
        when(usuarioMapper.toMeResponse(usuario)).thenReturn(response);
        UsuarioService service = new UsuarioService(
                usuarioRepository,
                usuarioMapper,
                historicoService);

        UsuarioMeResponse result = service.atualizarUsuarioAutenticado(
                "pessoa@example.com",
                new AtualizarUsuarioRequest(
                        " Maria Silva ",
                        Sexo.FEMININO,
                        " 11999999999 ",
                        " Rua Central ",
                        " 100 ",
                        " ",
                        " Centro ",
                        " Sao Paulo ",
                        " sp ",
                        "01001000"));

        assertEquals(response, result);
        assertEquals("Maria Silva", usuario.getNome());
        assertEquals("11999999999", usuario.getTelefone());
        assertEquals("Rua Central", usuario.getLogradouro());
        assertEquals("SP", usuario.getEstado());
        assertEquals("12345678901", usuario.getCpf());
        assertEquals("pessoa@example.com", usuario.getEmail());
        verify(usuarioRepository).save(usuario);
        verify(historicoRepository).save(any());
    }
}
