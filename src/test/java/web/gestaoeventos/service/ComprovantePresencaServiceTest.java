package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.ComprovantePresencaDtos;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.ComprovantePresenca;
import web.gestaoeventos.entity.Inscricao;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Presenca;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.StatusAtividade;
import web.gestaoeventos.mapper.comprovantePresencaMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.ComprovantePresencaRepository;
import web.gestaoeventos.repository.InscricaoRepository;
import web.gestaoeventos.repository.PresencaRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.time.LocalDate;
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
class ComprovantePresencaServiceTest {

    @Mock
    private ComprovantePresencaRepository comprovantePresencaRepository;
    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private InscricaoRepository inscricaoRepository;
    @Mock
    private PresencaRepository presencaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private comprovantePresencaMapper comprovantePresencaMapper;

    private ComprovantePresencaService service;

    @BeforeEach
    void setUp() {
        service = new ComprovantePresencaService(
                comprovantePresencaRepository,
                atividadeRepository,
                inscricaoRepository,
                presencaRepository,
                usuarioRepository,
                comprovantePresencaMapper,
                "https://api.example.com/");
    }

    @Test
    void emissaoPersisteOsDadosSemCriarArquivoPdf() {
        Inscricao inscricao = criarInscricao("participante@example.com");
        Usuario operador = colaboradorDa(inscricao.getAtividade().getInstituicao());
        Presenca presenca = new Presenca();
        presenca.setInscricao(inscricao);
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L))
                .thenReturn(Optional.of(inscricao.getAtividade()));
        when(presencaRepository.findAllByInscricaoAtividadeId(30L))
                .thenReturn(List.of(presenca));
        when(inscricaoRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(inscricao));
        when(comprovantePresencaRepository.findByInscricaoIdForUpdate(40L)).thenReturn(Optional.empty());
        when(comprovantePresencaRepository.saveAndFlush(any(ComprovantePresenca.class))).thenAnswer(invocation -> {
            ComprovantePresenca comprovantePresenca = invocation.getArgument(0);
            comprovantePresenca.setId(50L);
            comprovantePresenca.setDataEmissao(LocalDateTime.now());
            return comprovantePresenca;
        });
        when(comprovantePresencaMapper.toResponse(any(ComprovantePresenca.class))).thenAnswer(invocation -> {
            ComprovantePresenca comprovantePresenca = invocation.getArgument(0);
            return new ComprovantePresencaDtos.ComprovantePresencaResponse(
                    comprovantePresenca.getId(),
                    inscricao.getId(),
                    comprovantePresenca.getCodigoValidacao(),
                    comprovantePresenca.getNomeParticipante(),
                    comprovantePresenca.getNomeAtividade(),
                    comprovantePresenca.getNomeInstituicao(),
                    comprovantePresenca.getDataEmissao());
        });

        List<ComprovantePresencaDtos.ComprovantePresencaResponse> response = service.emitirParaAtividade(
                "colaborador@example.com",
                30L);

        assertEquals(1, response.size());
        assertEquals("Maria Silva", response.getFirst().nomeParticipante());
        assertEquals("Oficina", response.getFirst().nomeAtividade());
        verify(comprovantePresencaRepository).saveAndFlush(any(ComprovantePresenca.class));
    }

    @Test
    void geraPdfNoDownloadUsandoOsDadosPersistidos() {
        Inscricao inscricao = criarInscricao("participante@example.com");
        ComprovantePresenca comprovante = new ComprovantePresenca();
        comprovante.setId(50L);
        comprovante.setInscricao(inscricao);
        comprovante.setCodigoValidacao("codigo-validacao");
        comprovante.setNomeParticipante("Maria Silva");
        comprovante.setNomeAtividade("Oficina");
        comprovante.setNomeInstituicao("Instituição");
        comprovante.setDataInicio(LocalDate.of(2026, 12, 15));
        comprovante.setDataFim(LocalDate.of(2026, 12, 15));
        comprovante.setLocalRealizacao("Auditório");
        comprovante.setCargaHoraria(4);
        comprovante.setNomeResponsavel("Responsável");
        comprovante.setCargoResponsavel("Diretora");
        comprovante.setDataEmissao(LocalDateTime.now());
        when(comprovantePresencaRepository.findByIdAndInscricaoUsuarioEmailIgnoreCase(
                50L, "participante@example.com")).thenReturn(Optional.of(comprovante));

        byte[] pdf = service.baixarArquivo("participante@example.com", 50L);

        assertEquals("%PDF", new String(pdf, 0, 4));
        verify(comprovantePresencaRepository).findByIdAndInscricaoUsuarioEmailIgnoreCase(
                50L, "participante@example.com");
    }

    @Test
    void retornaListaVaziaQuandoAtividadeNaoTemPresencas() {
        Inscricao inscricao = criarInscricao("participante@example.com");
        Usuario operador = colaboradorDa(inscricao.getAtividade().getInstituicao());
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L))
                .thenReturn(Optional.of(inscricao.getAtividade()));
        when(presencaRepository.findAllByInscricaoAtividadeId(30L)).thenReturn(List.of());

        assertEquals(
                List.of(),
                service.emitirParaAtividade("colaborador@example.com", 30L));
        verify(comprovantePresencaRepository, never()).saveAndFlush(any(ComprovantePresenca.class));
    }

    @Test
    void naoDuplicaComprovanteJaEmitido() {
        Inscricao inscricao = criarInscricao("participante@example.com");
        Usuario operador = colaboradorDa(inscricao.getAtividade().getInstituicao());
        Presenca presenca = new Presenca();
        presenca.setInscricao(inscricao);
        ComprovantePresenca existente = new ComprovantePresenca();
        existente.setId(50L);
        existente.setInscricao(inscricao);
        existente.setCodigoValidacao("codigo-existente");
        existente.setNomeParticipante("Maria Silva");
        existente.setNomeAtividade("Oficina");
        existente.setNomeInstituicao("Instituição");
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L))
                .thenReturn(Optional.of(inscricao.getAtividade()));
        when(presencaRepository.findAllByInscricaoAtividadeId(30L))
                .thenReturn(List.of(presenca));
        when(inscricaoRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(inscricao));
        when(comprovantePresencaRepository.findByInscricaoIdForUpdate(40L))
                .thenReturn(Optional.of(existente));
        ComprovantePresencaDtos.ComprovantePresencaResponse response = new ComprovantePresencaDtos.ComprovantePresencaResponse(
                50L,
                40L,
                "codigo-existente",
                "Maria Silva",
                "Oficina",
                "Instituição",
                LocalDateTime.now());
        when(comprovantePresencaMapper.toResponse(existente)).thenReturn(response);

        assertEquals(
                List.of(response),
                service.emitirParaAtividade("colaborador@example.com", 30L));
        verify(comprovantePresencaRepository, never()).saveAndFlush(any(ComprovantePresenca.class));
    }

    @Test
    void rejeitaEmissaoAntesDaFinalizacaoDaAtividade() {
        Inscricao inscricao = criarInscricao("participante@example.com");
        inscricao.getAtividade().setStatus(StatusAtividade.PUBLICADA);
        Usuario operador = colaboradorDa(inscricao.getAtividade().getInstituicao());
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L))
                .thenReturn(Optional.of(inscricao.getAtividade()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.emitirParaAtividade("colaborador@example.com", 30L));

        assertEquals(409, exception.getStatusCode().value());
        verify(presencaRepository, never()).findAllByInscricaoAtividadeId(30L);
        verify(comprovantePresencaRepository, never()).saveAndFlush(any(ComprovantePresenca.class));
    }

    @Test
    void somenteColaboradorDaInstituicaoPodeEmitir() {
        Inscricao inscricao = criarInscricao("participante@example.com");
        Usuario operador = new Usuario();
        operador.setEmail("usuario@example.com");
        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(operador));
        when(atividadeRepository.findByIdAndAtivoTrue(30L))
                .thenReturn(Optional.of(inscricao.getAtividade()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.emitirParaAtividade("usuario@example.com", 30L));

        assertEquals(403, exception.getStatusCode().value());
        verify(presencaRepository, never()).findAllByInscricaoAtividadeId(30L);
    }

    @Test
    void listaComprovantesDoParticipanteOrdenadosPeloRepositorio() {
        ComprovantePresenca comprovantePresenca = new ComprovantePresenca();
        Inscricao inscricao = criarInscricao("participante@example.com");
        comprovantePresenca.setInscricao(inscricao);
        when(comprovantePresencaRepository.findAllByParticipanteEmail("participante@example.com"))
                .thenReturn(List.of(comprovantePresenca));
        ComprovantePresencaDtos.ComprovantePresencaResponse response = new ComprovantePresencaDtos.ComprovantePresencaResponse(
                50L,
                40L,
                "codigo",
                "Maria Silva",
                "Oficina",
                "Instituição",
                LocalDateTime.now());
        when(comprovantePresencaMapper.toResponse(comprovantePresenca)).thenReturn(response);

        List<ComprovantePresencaDtos.ComprovantePresencaResponse> result =
                service.listarDoParticipante("participante@example.com");

        assertEquals(List.of(response), result);
        verify(comprovantePresencaRepository).findAllByParticipanteEmail("participante@example.com");
    }

    private Inscricao criarInscricao(String email) {
        Usuario participante = new Usuario();
        participante.setNome("Maria Silva");
        participante.setEmail(email);

        Usuario responsavel = new Usuario();
        responsavel.setNome("Responsável");
        Instituicao instituicao = new Instituicao();
        instituicao.setNome("Instituição");
        instituicao.setCargoResponsavel("Diretora");
        instituicao.setResponsavel(responsavel);

        Atividade atividade = new Atividade();
        atividade.setId(30L);
        atividade.setNome("Oficina");
        atividade.setStatus(StatusAtividade.FINALIZADA);
        atividade.setDataInicio(LocalDate.of(2026, 12, 15));
        atividade.setCargaHoraria(4);
        atividade.setLocalRealizacao("Auditório");
        atividade.setInstituicao(instituicao);

        Inscricao inscricao = new Inscricao();
        inscricao.setId(40L);
        inscricao.setUsuario(participante);
        inscricao.setAtividade(atividade);
        return inscricao;
    }

    private Usuario colaboradorDa(Instituicao instituicao) {
        instituicao.setId(1L);
        Usuario operador = new Usuario();
        operador.setId(10L);
        operador.setEmail("colaborador@example.com");
        operador.getInstituicoes().add(instituicao);
        return operador;
    }
}
