package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.AtividadeDtos.AlterarStatusRequest;
import web.gestaoeventos.dto.AtividadeDtos.AtividadeResponse;
import web.gestaoeventos.dto.AtividadeDtos.CriarAtividadeRequest;
import web.gestaoeventos.dto.AtualizarAtividadeRequest;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.entity.enums.StatusAtividade;
import web.gestaoeventos.mapper.AtividadeMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.AuxiliarAtividadeRepository;
import web.gestaoeventos.repository.InstituicaoRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtividadeServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private AuxiliarAtividadeRepository auxiliarAtividadeRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private AtividadeMapper atividadeMapper;
    @Mock
    private HistoricoAlteracaoService historicoAlteracaoService;

    private AtividadeService service;

    @BeforeEach
    void setUp() {
        service = new AtividadeService(
                atividadeRepository,
                auxiliarAtividadeRepository,
                instituicaoRepository,
                usuarioRepository,
                atividadeMapper,
                historicoAlteracaoService);
    }

    @Test
    void criaAtividadeQuandoUsuarioEstaVinculadoAInstituicaoERegistraHistorico() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario usuario = usuarioVinculado(10L, "colab@example.com", instituicao);
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("colab@example.com");

        CriarAtividadeRequest request = new CriarAtividadeRequest(
                1L, "Oficina Java", "Introducao", 4,
                LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16),
                "Auditorio", false, "14:00");
        Atividade atividade = new Atividade();
        atividade.setId(5L);
        atividade.setNome("Oficina Java");
        AtividadeResponse response = new AtividadeResponse(
                5L, 1L, "Oficina Java", "Introducao", 4,
                LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16),
                "Auditorio", false, "14:00", "RASCUNHO");

        when(usuarioRepository.findByEmailIgnoreCase("colab@example.com"))
                .thenReturn(Optional.of(usuario));
        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(atividadeMapper.toEntity(request)).thenReturn(atividade);
        when(atividadeRepository.save(atividade)).thenReturn(atividade);
        when(atividadeMapper.toResponse(atividade)).thenReturn(response);

        assertEquals(response, service.criar(auth, request));
        verify(historicoAlteracaoService).registrar(
                eq("Atividade"), eq(5L), eq(AcaoAuditoria.INSERIR),
                eq("colab@example.com"), isNull(), any());
    }

    @Test
    void rejeitaCriacaoQuandoDataFinalAnteriorADataInicial() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario usuario = usuarioVinculado(10L, "colab@example.com", instituicao);
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("colab@example.com");

        CriarAtividadeRequest request = new CriarAtividadeRequest(
                1L, "Oficina", null, 2,
                LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 19),
                null, true, "10:00");

        when(usuarioRepository.findByEmailIgnoreCase("colab@example.com"))
                .thenReturn(Optional.of(usuario));
        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.criar(auth, request));

        assertEquals(400, exception.getStatusCode().value());
        verify(atividadeRepository, never()).save(any());
    }

    @Test
    void rejeitaAtualizacaoQuandoUsuarioNaoEstaVinculadoAInstituicao() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setEmail("externo@example.com");
        Atividade atividade = new Atividade();
        atividade.setId(5L);
        atividade.setInstituicao(instituicao);

        when(usuarioRepository.findByEmailIgnoreCase("externo@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.atualizar(
                        "externo@example.com",
                        5L,
                        new AtualizarAtividadeRequest(
                                "Novo nome", null, 2,
                                LocalDate.of(2026, 12, 15), null,
                                null, true, "14:00")));

        assertEquals(403, exception.getStatusCode().value());
        verify(atividadeRepository, never()).save(any());
    }

    @Test
    void alteraStatusEDesativaLogicamenteRegistrandoHistorico() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario usuario = usuarioVinculado(10L, "colab@example.com", instituicao);
        Atividade atividade = new Atividade();
        atividade.setId(5L);
        atividade.setInstituicao(instituicao);
        atividade.setStatus(StatusAtividade.RASCUNHO);
        atividade.setAtivo(true);

        when(usuarioRepository.findByEmailIgnoreCase("colab@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(atividadeRepository.save(atividade)).thenReturn(atividade);

        service.alterarStatus("colab@example.com", 5L, new AlterarStatusRequest(StatusAtividade.PUBLICADA));
        assertEquals(StatusAtividade.PUBLICADA, atividade.getStatus());
        verify(historicoAlteracaoService).registrar(
                eq("Atividade"), eq(5L), eq(AcaoAuditoria.ATUALIZAR),
                eq("colab@example.com"), any(), any());

        service.desativar("colab@example.com", 5L);
        assertFalse(atividade.isAtivo());
        verify(historicoAlteracaoService).registrar(
                eq("Atividade"), eq(5L), eq(AcaoAuditoria.REMOVER),
                eq("colab@example.com"), any(), any());
    }

    @Test
    void retorna404QuandoAtividadeNaoEhVisivelParaUsuario() {
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findVisivelPorIdParaUsuario(5L, 10L, StatusAtividade.PUBLICADA))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.buscarPorId("usuario@example.com", 5L));

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void atualizaAtividadeRegistrandoHistorico() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario usuario = usuarioVinculado(10L, "colab@example.com", instituicao);
        Atividade atividade = new Atividade();
        atividade.setId(5L);
        atividade.setInstituicao(instituicao);
        atividade.setNome("Nome antigo");
        atividade.setStatus(StatusAtividade.PUBLICADA);
        AtualizarAtividadeRequest request = new AtualizarAtividadeRequest(
                "Nome novo", "Descricao", 6,
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 17),
                "Sala 2", false, "15:00");
        AtividadeResponse response = new AtividadeResponse(
                5L, 1L, "Nome novo", "Descricao", 6,
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 17),
                "Sala 2", false, "15:00", "PUBLICADA");

        when(usuarioRepository.findByEmailIgnoreCase("colab@example.com"))
                .thenReturn(Optional.of(usuario));
        when(atividadeRepository.findByIdAndAtivoTrue(5L)).thenReturn(Optional.of(atividade));
        when(atividadeRepository.save(atividade)).thenReturn(atividade);
        when(atividadeMapper.toResponse(atividade)).thenReturn(response);

        assertEquals(response, service.atualizar("colab@example.com", 5L, request));
        verify(atividadeMapper).update(request, atividade);
        verify(historicoAlteracaoService).registrar(
                eq("Atividade"), eq(5L), eq(AcaoAuditoria.ATUALIZAR),
                eq("colab@example.com"), any(), any());
    }

    private Instituicao instituicaoAtiva(Long id) {
        Instituicao instituicao = new Instituicao();
        instituicao.setId(id);
        instituicao.setAtivo(true);
        return instituicao;
    }

    private Usuario usuarioVinculado(Long id, String email, Instituicao instituicao) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail(email);
        usuario.getInstituicoes().add(instituicao);
        return usuario;
    }
}
