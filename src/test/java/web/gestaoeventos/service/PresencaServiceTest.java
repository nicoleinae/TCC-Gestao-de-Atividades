package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.Inscricao;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Presenca;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.StatusAtividade;
import web.gestaoeventos.mapper.PresencaMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.AuxiliarAtividadeRepository;
import web.gestaoeventos.repository.InscricaoRepository;
import web.gestaoeventos.repository.PresencaRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PresencaServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private AuxiliarAtividadeRepository auxiliarRepository;
    @Mock
    private InscricaoRepository inscricaoRepository;
    @Mock
    private PresencaRepository presencaRepository;
    @Mock
    private PresencaMapper presencaMapper;
    @Mock
    private UsuarioRepository usuarioRepository;

    private PresencaService service;

    @BeforeEach
    void setUp() {
        service = new PresencaService(
                atividadeRepository,
                auxiliarRepository,
                inscricaoRepository,
                presencaRepository,
                presencaMapper,
                usuarioRepository);
    }

    @Test
    void registraPresencaQuandoOperadorEhResponsavelEParticipanteEstaInscrito() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        operador.setEmail("responsavel@example.com");
        Usuario participante = new Usuario();
        participante.setId(20L);

        Instituicao instituicao = new Instituicao();
        instituicao.setResponsavel(operador);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);
        Inscricao inscricao = new Inscricao();
        inscricao.setId(40L);
        Presenca presenca = new Presenca();
        presenca.setInscricao(inscricao);

        when(usuarioRepository.findByCpf("12345678901")).thenReturn(Optional.of(participante));
        when(usuarioRepository.findByEmailIgnoreCase("responsavel@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(20L, 30L))
                .thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(inscricao));
        when(presencaRepository.existsByInscricaoId(40L)).thenReturn(false);
        when(presencaMapper.toEntity(inscricao)).thenReturn(presenca);
        when(presencaRepository.saveAndFlush(presenca)).thenReturn(presenca);
        when(presencaMapper.toResponse(presenca)).thenReturn(
                new web.gestaoeventos.dto.PresencaDtos.PresencaResponse(
                        50L, 40L, 20L, 30L, null));

        var response = service.registrarPorCpf("responsavel@example.com", 30L, "12345678901");

        assertEquals(50L, response.id());
        verify(presencaRepository).saveAndFlush(presenca);
    }

    @Test
    void colaboradorDaInstituicaoPodeRegistrarPresenca() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        operador.setEmail("colaborador@example.com");
        Usuario participante = new Usuario();
        participante.setId(20L);

        Instituicao instituicao = new Instituicao();
        Usuario responsavel = new Usuario();
        responsavel.setId(11L);
        instituicao.setId(1L);
        instituicao.setResponsavel(responsavel);
        operador.getInstituicoes().add(instituicao);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);
        Inscricao inscricao = new Inscricao();
        inscricao.setId(40L);
        Presenca presenca = new Presenca();
        presenca.setInscricao(inscricao);

        when(usuarioRepository.findByCpf("12345678901")).thenReturn(Optional.of(participante));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(20L, 30L))
                .thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(inscricao));
        when(presencaRepository.existsByInscricaoId(40L)).thenReturn(false);
        when(presencaMapper.toEntity(inscricao)).thenReturn(presenca);
        when(presencaRepository.saveAndFlush(presenca)).thenReturn(presenca);
        when(presencaMapper.toResponse(presenca)).thenReturn(
                new web.gestaoeventos.dto.PresencaDtos.PresencaResponse(
                        50L, 40L, 20L, 30L, null));

        var response = service.registrarPorCpf(
                "colaborador@example.com",
                30L,
                "12345678901");

        assertEquals(50L, response.id());
        verify(presencaRepository).saveAndFlush(presenca);
    }

    @Test
    void auxiliarVinculadoAAtividadePodeRegistrarPresencaSemVinculoInstitucional() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        operador.setEmail("auxiliar@example.com");
        Usuario participante = new Usuario();
        participante.setId(20L);

        Instituicao instituicao = new Instituicao();
        Usuario responsavel = new Usuario();
        responsavel.setId(11L);
        instituicao.setId(1L);
        instituicao.setResponsavel(responsavel);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);
        Inscricao inscricao = new Inscricao();
        inscricao.setId(40L);
        Presenca presenca = new Presenca();
        presenca.setInscricao(inscricao);

        when(usuarioRepository.findByCpf("12345678901")).thenReturn(Optional.of(participante));
        when(usuarioRepository.findByEmailIgnoreCase("auxiliar@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(auxiliarRepository.existsByAtividadeIdAndAuxiliarIdAndAtivoTrue(30L, 10L))
                .thenReturn(true);
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(20L, 30L))
                .thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(inscricao));
        when(presencaRepository.existsByInscricaoId(40L)).thenReturn(false);
        when(presencaMapper.toEntity(inscricao)).thenReturn(presenca);
        when(presencaRepository.saveAndFlush(presenca)).thenReturn(presenca);
        when(presencaMapper.toResponse(presenca)).thenReturn(
                new web.gestaoeventos.dto.PresencaDtos.PresencaResponse(
                        50L, 40L, 20L, 30L, null));

        var response = service.registrarPorCpf(
                "auxiliar@example.com",
                30L,
                "12345678901");

        assertEquals(50L, response.id());
        verify(presencaRepository).saveAndFlush(presenca);
    }

    @Test
    void naoBuscaParticipanteQuandoOperadorNaoTemPermissao() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        Instituicao instituicao = new Instituicao();
        Usuario responsavel = new Usuario();
        responsavel.setId(11L);
        instituicao.setResponsavel(responsavel);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);

        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(auxiliarRepository.existsByAtividadeIdAndAuxiliarIdAndAtivoTrue(30L, 10L))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPorCpf(
                        "usuario@example.com",
                        30L,
                        "12345678901"));

        assertEquals(403, exception.getStatusCode().value());
        verify(usuarioRepository, never()).findByCpf(any());
    }

    @Test
    void rejeitaPresencaDuplicada() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        Usuario participante = new Usuario();
        participante.setId(20L);
        Instituicao instituicao = new Instituicao();
        instituicao.setResponsavel(operador);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);
        Inscricao inscricao = new Inscricao();
        inscricao.setId(40L);

        when(usuarioRepository.findByCpf("12345678901")).thenReturn(Optional.of(participante));
        when(usuarioRepository.findByEmailIgnoreCase("responsavel@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeId(20L, 30L))
                .thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(inscricao));
        when(presencaRepository.existsByInscricaoId(40L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPorCpf(
                        "responsavel@example.com",
                        30L,
                        "12345678901"));

        assertEquals(409, exception.getStatusCode().value());
        verify(presencaRepository, never()).saveAndFlush(any(Presenca.class));
    }

    @Test
    void rejeitaPresencaPorCpfQuandoAtividadeEstaFinalizada() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        Instituicao instituicao = new Instituicao();
        instituicao.setResponsavel(operador);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);
        atividade.setStatus(StatusAtividade.FINALIZADA);

        when(usuarioRepository.findByEmailIgnoreCase("responsavel@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPorCpf(
                        "responsavel@example.com",
                        30L,
                        "12345678901"));

        assertEquals(409, exception.getStatusCode().value());
        verify(usuarioRepository, never()).findByCpf(any());
        verify(presencaRepository, never()).saveAndFlush(any(Presenca.class));
    }

    @Test
    void rejeitaPresencaPorQrQuandoAtividadeEstaFinalizada() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        Instituicao instituicao = new Instituicao();
        instituicao.setResponsavel(operador);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);
        atividade.setStatus(StatusAtividade.FINALIZADA);

        when(usuarioRepository.findByEmailIgnoreCase("responsavel@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPorQr(
                        "responsavel@example.com",
                        30L,
                        "A".repeat(43)));

        assertEquals(409, exception.getStatusCode().value());
        verify(usuarioRepository, never()).findByCarteirinhaHash(any());
        verify(presencaRepository, never()).saveAndFlush(any(Presenca.class));
    }

    @Test
    void montaRelatorioComTotaisDeInscritosPresentesEAusentes() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        Instituicao instituicao = new Instituicao();
        instituicao.setResponsavel(operador);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setNome("Oficina Java");
        atividade.setInstituicao(instituicao);

        Inscricao inscricao1 = new Inscricao();
        inscricao1.setId(40L);
        Inscricao inscricao2 = new Inscricao();
        inscricao2.setId(41L);

        LocalDateTime horario = LocalDateTime.of(2026, 12, 15, 14, 5);
        Presenca presenca1 = new Presenca();
        presenca1.setInscricao(inscricao1);
        presenca1.setDataPresenca(horario);

        var item1 = new web.gestaoeventos.dto.PresencaDtos.PresencaRelatorioItem(
                40L, 20L, "Maria Silva", true, horario);
        var item2 = new web.gestaoeventos.dto.PresencaDtos.PresencaRelatorioItem(
                41L, 21L, "Joao Silva", false, null);

        when(usuarioRepository.findByEmailIgnoreCase("responsavel@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.findAllByAtividadeIdOrderByDataInscricaoAsc(30L))
                .thenReturn(List.of(inscricao1, inscricao2));
        when(presencaRepository.findAllByInscricaoAtividadeId(30L))
                .thenReturn(List.of(presenca1));
        when(presencaMapper.toRelatorioItem(inscricao1, horario)).thenReturn(item1);
        when(presencaMapper.toRelatorioItem(inscricao2, null)).thenReturn(item2);

        var relatorio = service.relatorio("responsavel@example.com", 30L);

        assertEquals(30L, relatorio.atividadeId());
        assertEquals("Oficina Java", relatorio.atividadeNome());
        assertEquals(2L, relatorio.totalInscritos());
        assertEquals(1L, relatorio.totalPresentes());
        assertEquals(1L, relatorio.totalAusentes());
        assertEquals(List.of(item1, item2), relatorio.inscritos());
    }

    @Test
    void bloqueiaRelatorioQuandoOperadorNaoTemVinculo() {
        Usuario operador = new Usuario();
        operador.setId(10L);
        Usuario responsavel = new Usuario();
        responsavel.setId(11L);
        Instituicao instituicao = new Instituicao();
        instituicao.setId(1L);
        instituicao.setResponsavel(responsavel);
        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setInstituicao(instituicao);

        when(usuarioRepository.findByEmailIgnoreCase("externo@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L)).thenReturn(Optional.of(atividade));
        when(auxiliarRepository.existsByAtividadeIdAndAuxiliarIdAndAtivoTrue(30L, 10L))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.relatorio("externo@example.com", 30L));

        assertEquals(403, exception.getStatusCode().value());
    }
}
