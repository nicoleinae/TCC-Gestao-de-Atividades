package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.InstituicaoDtos.ColaboradorResponse;
import web.gestaoeventos.dto.InstituicaoDtos.InstituicaoRequest;
import web.gestaoeventos.dto.InstituicaoDtos.InstituicaoResponse;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.StatusAtividade;
import web.gestaoeventos.mapper.InstituicaoMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.InstituicaoRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstituicaoServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private InstituicaoMapper instituicaoMapper;
    @Mock
    private HistoricoAlteracaoService historicoAlteracaoService;

    private InstituicaoService service;

    @BeforeEach
    void setUp() {
        service = new InstituicaoService(
                atividadeRepository,
                instituicaoRepository,
                usuarioRepository,
                instituicaoMapper,
                historicoAlteracaoService);
    }

    @Test
    void adicionaUsuarioCadastradoQuandoOperadorEhColaboradorDaInstituicao() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "colaborador@example.com");
        operador.getInstituicoes().add(instituicao);
        Usuario novoColaborador = usuario(20L, "novo@example.com");
        novoColaborador.setNome("Novo Colaborador");

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(usuarioRepository.findByEmailIgnoreCase("novo@example.com"))
                .thenReturn(Optional.of(novoColaborador));

        var response = service.adicionarColaborador(
                "colaborador@example.com",
                1L,
                "novo@example.com");

        assertEquals(20L, response.usuarioId());
        assertEquals(1L, response.instituicaoId());
        assertTrue(novoColaborador.getInstituicoes().contains(instituicao));
        verify(usuarioRepository).save(novoColaborador);
    }

    @Test
    void impedeAdicionarColaboradorQuandoOperadorNaoEstaVinculado() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "usuario@example.com");

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(operador));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.adicionarColaborador(
                        "usuario@example.com",
                        1L,
                        "novo@example.com"));

        assertEquals(403, exception.getStatusCode().value());
        verify(usuarioRepository, never()).findByEmailIgnoreCase("novo@example.com");
    }

    @Test
    void listaSomenteInstituicoesAtivasVinculadasAoUsuario() {
        Usuario usuario = usuario(10L, "colaborador@example.com");
        Instituicao ativa = instituicaoAtiva(1L);
        ativa.setNome("Instituicao ativa");
        Instituicao inativa = instituicaoAtiva(2L);
        inativa.setNome("Instituicao inativa");
        inativa.setAtivo(false);
        usuario.getInstituicoes().addAll(List.of(ativa, inativa));
        InstituicaoResponse resposta = new InstituicaoResponse(
                1L,
                "Instituicao ativa",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                10L,
                true);

        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(usuario));
        when(instituicaoMapper.toResponse(ativa)).thenReturn(resposta);

        assertEquals(List.of(resposta), service.listarVinculadas("colaborador@example.com"));
    }

    @Test
    void listaColaboradoresDaInstituicaoQuandoOperadorEstaVinculado() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "colaborador@example.com");
        operador.getInstituicoes().add(instituicao);
        Usuario colaborador = usuario(20L, "outro@example.com");
        colaborador.setNome("Outro Colaborador");

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(usuarioRepository.findAllByInstituicoes_IdAndAtivoTrueOrderByNomeAsc(1L))
                .thenReturn(List.of(operador, colaborador));

        assertEquals(
                List.of(
                        new ColaboradorResponse(10L, null, "colaborador@example.com", 1L),
                        new ColaboradorResponse(20L, "Outro Colaborador", "outro@example.com", 1L)),
                service.listarColaboradores("colaborador@example.com", 1L));
    }

    @Test
    void removeVinculoDeColaboradorSemRemoverResponsavel() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "colaborador@example.com");
        operador.getInstituicoes().add(instituicao);
        Usuario colaborador = usuario(20L, "outro@example.com");
        colaborador.getInstituicoes().add(instituicao);

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(usuarioRepository.findByIdAndAtivoTrue(20L)).thenReturn(Optional.of(colaborador));

        service.removerColaborador("colaborador@example.com", 1L, 20L);

        assertTrue(colaborador.getInstituicoes().isEmpty());
        verify(usuarioRepository).save(colaborador);
    }

    @Test
    void impedeAtualizacaoQuandoUsuarioNaoEstaVinculado() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "usuario@example.com");

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(operador));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.atualizar(
                        "usuario@example.com",
                        1L,
                        new InstituicaoRequest(
                                "Instituicao", null, null, null, null, null, null, null,
                                null, null, null, null)));

        assertEquals(403, exception.getStatusCode().value());
        verify(instituicaoRepository, never()).save(instituicao);
    }

    @Test
    void impedeDesativacaoQuandoUsuarioNaoEstaVinculado() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "usuario@example.com");

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(operador));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.desativar("usuario@example.com", 1L));

        assertEquals(403, exception.getStatusCode().value());
        assertTrue(instituicao.isAtivo());
        verify(instituicaoRepository, never()).save(instituicao);
    }

    @Test
    void cancelaRascunhosEPublicadasAoDesativarInstituicao() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario operador = usuario(10L, "colaborador@example.com");
        operador.getInstituicoes().add(instituicao);
        Atividade rascunho = atividade(instituicao, StatusAtividade.RASCUNHO);
        Atividade publicada = atividade(instituicao, StatusAtividade.PUBLICADA);
        List<Atividade> atividades = List.of(rascunho, publicada);

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findAllByInstituicao_IdAndStatusIn(
                1L,
                List.of(StatusAtividade.RASCUNHO, StatusAtividade.PUBLICADA)))
                .thenReturn(atividades);

        service.desativar("colaborador@example.com", 1L);

        assertEquals(StatusAtividade.CANCELADA, rascunho.getStatus());
        assertEquals(StatusAtividade.CANCELADA, publicada.getStatus());
        verify(atividadeRepository).saveAll(atividades);
        verify(instituicaoRepository).save(instituicao);
    }

    @Test
    void criarDefineCriadorComoResponsavelEVinculaComoColaborador() {
        Usuario criador = usuario(10L, "criador@example.com");
        InstituicaoRequest request = new InstituicaoRequest(
                "Instituto Novo", "Diretora", null, null, null,
                null, null, null, null, null, null, null);
        Instituicao instituicao = instituicaoAtiva(5L);
        instituicao.setNome("Instituto Novo");
        InstituicaoResponse response = new InstituicaoResponse(
                5L, "Instituto Novo", "Diretora", null, null, null,
                null, null, null, null, null, null, null, 10L, true);

        when(usuarioRepository.findByEmailIgnoreCase("criador@example.com"))
                .thenReturn(Optional.of(criador));
        when(instituicaoMapper.toEntity(request)).thenReturn(instituicao);
        when(instituicaoRepository.save(instituicao)).thenReturn(instituicao);
        when(instituicaoMapper.toResponse(instituicao)).thenReturn(response);

        var result = service.criar("criador@example.com", request);

        assertEquals(response, result);
        assertEquals(criador, instituicao.getResponsavel());
        assertTrue(criador.getInstituicoes().contains(instituicao));
        verify(usuarioRepository).save(criador);
    }

    @Test
    void impedeRemocaoDoResponsavelDaInstituicao() {
        Instituicao instituicao = instituicaoAtiva(1L);
        Usuario responsavel = usuario(10L, "responsavel@example.com");
        instituicao.setResponsavel(responsavel);
        responsavel.getInstituicoes().add(instituicao);

        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(instituicao));
        when(usuarioRepository.findByEmailIgnoreCase("responsavel@example.com"))
                .thenReturn(Optional.of(responsavel));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.removerColaborador("responsavel@example.com", 1L, 10L));

        assertEquals(409, exception.getStatusCode().value());
        verify(usuarioRepository, never()).save(responsavel);
    }

    private Atividade atividade(Instituicao instituicao, StatusAtividade status) {
        Atividade atividade = new Atividade();
        atividade.setInstituicao(instituicao);
        atividade.setStatus(status);
        return atividade;
    }

    private Instituicao instituicaoAtiva(Long id) {
        Instituicao instituicao = new Instituicao();
        instituicao.setId(id);
        instituicao.setAtivo(true);
        return instituicao;
    }

    private Usuario usuario(Long id, String email) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail(email);
        return usuario;
    }
}
