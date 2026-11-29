package web.gestaoeventos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.AuxiliarAtividadeDtos.AuxiliarResponse;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.AuxiliarAtividade;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.mapper.AuxiliarAtividadeMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.AuxiliarAtividadeRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuxiliarAtividadeServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private AuxiliarAtividadeRepository auxiliarRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private AuxiliarAtividadeMapper auxiliarMapper;
    @Mock
    private HistoricoAlteracaoService historicoAlteracaoService;

    private AuxiliarAtividadeService service;

    @BeforeEach
    void setUp() {
        service = new AuxiliarAtividadeService(
                atividadeRepository,
                auxiliarRepository,
                usuarioRepository,
                auxiliarMapper,
                historicoAlteracaoService);
    }

    @Test
    void colaboradorPodeAdicionarUsuarioComoAuxiliarSemPapelGlobal() {
        Atividade atividade = atividade(30L, 1L);
        Usuario colaborador = usuario(10L, "colaborador@example.com");
        colaborador.getInstituicoes().add(atividade.getInstituicao());
        Usuario auxiliar = usuario(20L, "auxiliar@example.com");
        AuxiliarAtividade vinculo = new AuxiliarAtividade();
        AuxiliarResponse resposta = new AuxiliarResponse(
                20L, "Auxiliar", "auxiliar@example.com", 30L, true, null);

        when(atividadeRepository.findById(30L)).thenReturn(Optional.of(atividade));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(colaborador));
        when(usuarioRepository.findByEmailIgnoreCase("auxiliar@example.com"))
                .thenReturn(Optional.of(auxiliar));
        when(auxiliarRepository.findByAtividadeIdAndAuxiliarId(30L, 20L))
                .thenReturn(Optional.empty());
        when(auxiliarRepository.save(any(AuxiliarAtividade.class)))
                .thenReturn(vinculo);
        when(auxiliarMapper.toResponse(vinculo)).thenReturn(resposta);

        assertEquals(
                resposta,
                service.vincular(30L, "auxiliar@example.com", "colaborador@example.com"));
        verify(auxiliarRepository).save(any(AuxiliarAtividade.class));
    }

    @Test
    void usuarioSemVinculoInstitucionalNaoPodeAdicionarAuxiliar() {
        Atividade atividade = atividade(30L, 1L);
        Usuario usuario = usuario(10L, "usuario@example.com");

        when(atividadeRepository.findById(30L)).thenReturn(Optional.of(atividade));
        when(usuarioRepository.findByEmailIgnoreCase("usuario@example.com"))
                .thenReturn(Optional.of(usuario));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.vincular(30L, "auxiliar@example.com", "usuario@example.com"));

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void reativaVinculoDeAuxiliarPreviamenteDesativado() {
        Atividade atividade = atividade(30L, 1L);
        Usuario colaborador = usuario(10L, "colaborador@example.com");
        colaborador.getInstituicoes().add(atividade.getInstituicao());
        Usuario auxiliar = usuario(20L, "auxiliar@example.com");
        AuxiliarAtividade existente = new AuxiliarAtividade();
        existente.setId(99L);
        existente.setAtividade(atividade);
        existente.setAuxiliar(auxiliar);
        existente.setAtivo(false);
        AuxiliarResponse resposta = new AuxiliarResponse(
                20L, "Auxiliar", "auxiliar@example.com", 30L, true, null);

        when(atividadeRepository.findById(30L)).thenReturn(Optional.of(atividade));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(colaborador));
        when(usuarioRepository.findByEmailIgnoreCase("auxiliar@example.com"))
                .thenReturn(Optional.of(auxiliar));
        when(auxiliarRepository.findByAtividadeIdAndAuxiliarId(30L, 20L))
                .thenReturn(Optional.of(existente));
        when(auxiliarRepository.save(existente)).thenReturn(existente);
        when(auxiliarMapper.toResponse(existente)).thenReturn(resposta);

        assertEquals(resposta, service.vincular(30L, "auxiliar@example.com", "colaborador@example.com"));
        assertTrue(existente.isAtivo());
    }

    @Test
    void auxiliarAtivoPodeListarAuxiliaresDaAtividade() {
        Atividade atividade = atividade(30L, 1L);
        Usuario auxiliar = usuario(20L, "auxiliar@example.com");
        AuxiliarAtividade vinculo = new AuxiliarAtividade();
        vinculo.setAtivo(true);
        AuxiliarResponse resposta = new AuxiliarResponse(
                20L, "Auxiliar", "auxiliar@example.com", 30L, true, null);

        when(atividadeRepository.findById(30L)).thenReturn(Optional.of(atividade));
        when(usuarioRepository.findByEmailIgnoreCase("auxiliar@example.com"))
                .thenReturn(Optional.of(auxiliar));
        when(auxiliarRepository.findByAtividadeIdAndAuxiliarId(30L, 20L))
                .thenReturn(Optional.of(vinculo));
        when(auxiliarRepository.findAllByAtividadeIdAndAtivoTrue(30L))
                .thenReturn(List.of(vinculo));
        when(auxiliarMapper.toResponse(vinculo)).thenReturn(resposta);

        assertEquals(List.of(resposta), service.listar(30L, "auxiliar@example.com"));
    }

    @Test
    void colaboradorDesvinculaAuxiliarLogicamente() {
        Atividade atividade = atividade(30L, 1L);
        Usuario colaborador = usuario(10L, "colaborador@example.com");
        colaborador.getInstituicoes().add(atividade.getInstituicao());
        AuxiliarAtividade vinculo = new AuxiliarAtividade();
        vinculo.setId(99L);
        vinculo.setAtividade(atividade);
        vinculo.setAuxiliar(usuario(20L, "auxiliar@example.com"));
        vinculo.setAtivo(true);

        when(atividadeRepository.findById(30L)).thenReturn(Optional.of(atividade));
        when(usuarioRepository.findByEmailIgnoreCase("colaborador@example.com"))
                .thenReturn(Optional.of(colaborador));
        when(auxiliarRepository.findByAtividadeIdAndAuxiliarId(30L, 20L))
                .thenReturn(Optional.of(vinculo));

        service.desvincular(30L, 20L, "colaborador@example.com");

        assertFalse(vinculo.isAtivo());
        verify(auxiliarRepository).save(vinculo);
    }

    private Atividade atividade(Long atividadeId, Long instituicaoId) {
        Instituicao instituicao = new Instituicao();
        instituicao.setId(instituicaoId);
        Atividade atividade = new Atividade();
        atividade.setId(atividadeId);
        atividade.setInstituicao(instituicao);
        return atividade;
    }

    private Usuario usuario(Long id, String email) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail(email);
        return usuario;
    }
}
