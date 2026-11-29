package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.InscricaoDtos.InscricaoResponse;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.Inscricao;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.StatusAtividade;
import web.gestaoeventos.mapper.InscricaoMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.InscricaoRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscricaoServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private InscricaoRepository inscricaoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private InscricaoMapper inscricaoMapper;

    private InscricaoService service;

    @BeforeEach
    void setUp() {
        service = new InscricaoService(
                atividadeRepository,
                inscricaoRepository,
                usuarioRepository,
                inscricaoMapper);
    }

    @Test
    void inscreveUsuarioEmAtividadePublicada() {
        Usuario usuario = usuario(10L, "maria@example.com");
        Atividade atividade = atividade(5L, 1L, StatusAtividade.PUBLICADA);
        Inscricao inscricao = new Inscricao();
        inscricao.setId(8L);
        InscricaoResponse response = new InscricaoResponse(8L, 10L, "Maria", 5L, "Oficina", null);

        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(10L, 5L))
                .thenReturn(Optional.empty());
        when(inscricaoMapper.toEntity(usuario, atividade)).thenReturn(inscricao);
        when(inscricaoRepository.saveAndFlush(inscricao)).thenReturn(inscricao);
        when(inscricaoMapper.toResponse(inscricao)).thenReturn(response);

        assertEquals(response, service.inscrever("maria@example.com", 5L));
        verify(inscricaoRepository).saveAndFlush(inscricao);
    }

    @Test
    void rejeitaInscricaoQuandoAtividadeNaoEstaPublicada() {
        Usuario usuario = usuario(10L, "maria@example.com");
        Atividade atividade = atividade(5L, 1L, StatusAtividade.RASCUNHO);

        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.inscrever("maria@example.com", 5L));

        assertEquals(409, exception.getStatusCode().value());
        verify(inscricaoRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejeitaInscricaoDuplicada() {
        Usuario usuario = usuario(10L, "maria@example.com");
        Atividade atividade = atividade(5L, 1L, StatusAtividade.PUBLICADA);

        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(10L, 5L))
                .thenReturn(Optional.of(new Inscricao()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.inscrever("maria@example.com", 5L));

        assertEquals(409, exception.getStatusCode().value());
        verify(inscricaoRepository, never()).saveAndFlush(any());
    }

    @Test
    void desinscreveProprioUsuario() {
        Usuario usuario = usuario(10L, "maria@example.com");
        Atividade atividade = atividade(5L, 1L, StatusAtividade.PUBLICADA);
        Inscricao inscricao = new Inscricao();

        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(10L, 5L))
                .thenReturn(Optional.of(inscricao));

        service.desinscrever("maria@example.com", 5L);

        verify(inscricaoRepository).delete(inscricao);
    }

    @Test
    void bloqueiaListagemDeInscritosParaUsuarioSemVinculoInstitucional() {
        Usuario usuario = usuario(10L, "maria@example.com");
        Atividade atividade = atividade(5L, 1L, StatusAtividade.PUBLICADA);

        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.listarInscritos("maria@example.com", 5L));

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void listaIdsDasAtividadesEmQueOUsuarioEstaInscrito() {
        Usuario usuario = usuario(10L, "maria@example.com");
        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(inscricaoRepository.findAtividadeIdsByUsuarioId(10L)).thenReturn(List.of(5L, 12L));

        assertEquals(List.of(5L, 12L), service.listarAtividadesInscritas("maria@example.com"));
    }

    @Test
    void colaboradorVinculadoListaInscritosDaAtividade() {
        Atividade atividade = atividade(5L, 1L, StatusAtividade.PUBLICADA);
        Usuario colaborador = usuario(10L, "colab@example.com");
        colaborador.getInstituicoes().add(atividade.getInstituicao());
        Inscricao inscricao = new Inscricao();
        InscricaoResponse response = new InscricaoResponse(8L, 20L, "Joao", 5L, "Oficina", null);

        when(usuarioRepository.findByEmailIgnoreCase("colab@example.com"))
                .thenReturn(Optional.of(colaborador));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findAllByAtividadeIdOrderByDataInscricaoAsc(5L))
                .thenReturn(List.of(inscricao));
        when(inscricaoMapper.toResponse(inscricao)).thenReturn(response);

        assertEquals(List.of(response), service.listarInscritos("colab@example.com", 5L));
    }

    @Test
    void retorna404AoDesinscreverQuandoInscricaoNaoExiste() {
        Usuario usuario = usuario(10L, "maria@example.com");
        Atividade atividade = atividade(5L, 1L, StatusAtividade.PUBLICADA);

        when(usuarioRepository.findByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(10L, 5L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.desinscrever("maria@example.com", 5L));

        assertEquals(404, exception.getStatusCode().value());
    }

    private Usuario usuario(Long id, String email) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail(email);
        return usuario;
    }

    private Atividade atividade(Long id, Long instituicaoId, StatusAtividade status) {
        Instituicao instituicao = new Instituicao();
        instituicao.setId(instituicaoId);
        Atividade atividade = new Atividade();
        atividade.setId(id);
        atividade.setInstituicao(instituicao);
        atividade.setStatus(status);
        return atividade;
    }
}
