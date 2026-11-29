package web.gestaoeventos.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import web.gestaoeventos.entity.HistoricoAlteracao;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.repository.HistoricoAlteracaoRepository;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class HistoricoAlteracaoServiceTest {

    @Test
    void persisteJsonComEstadoAnteriorENovo() {
        HistoricoAlteracaoRepository repository = mock(HistoricoAlteracaoRepository.class);
        HistoricoAlteracaoService service = new HistoricoAlteracaoService(repository);

        service.registrar(
                "Atividade",
                5L,
                AcaoAuditoria.ATUALIZAR,
                "maria@example.com",
                Map.of("status", "RASCUNHO"),
                Map.of("status", "PUBLICADA"));

        ArgumentCaptor<HistoricoAlteracao> captor = ArgumentCaptor.forClass(HistoricoAlteracao.class);
        verify(repository).save(captor.capture());

        HistoricoAlteracao salvo = captor.getValue();
        assertEquals("Atividade", salvo.getEntidade());
        assertEquals(5L, salvo.getEntidadeId());
        assertEquals(AcaoAuditoria.ATUALIZAR, salvo.getAcao());
        assertEquals("maria@example.com", salvo.getAtorEmail());
        assertEquals("{\"status\":\"RASCUNHO\"}", salvo.getDadosAnteriores());
        assertEquals("{\"status\":\"PUBLICADA\"}", salvo.getDadosNovos());
    }

    @Test
    void snapshotDeUsuarioNaoIncluiDadosSensiveis() {
        HistoricoAlteracaoService service = new HistoricoAlteracaoService(
                mock(HistoricoAlteracaoRepository.class));
        Usuario usuario = new Usuario();
        usuario.setNome("Maria Silva");
        usuario.setCpf("12345678901");
        usuario.setEmail("maria@example.com");
        usuario.setCarteirinhaHash("hash-secreto");
        usuario.setCarteirinhaCodigoCriptografado("cifra-secreta");

        Map<String, Object> snapshot = service.snapshotUsuarioPerfil(usuario);
        String json = HistoricoAlteracaoService.toJson(snapshot);

        assertEquals("Maria Silva", snapshot.get("nome"));
        assertFalse(snapshot.containsKey("cpf"));
        assertFalse(snapshot.containsKey("email"));
        assertFalse(snapshot.containsKey("carteirinhaHash"));
        assertFalse(snapshot.containsKey("carteirinhaCodigoCriptografado"));
        assertFalse(json.contains("12345678901"));
        assertFalse(json.contains("hash-secreto"));
        assertTrue(json.contains("\"nome\":\"Maria Silva\""));
    }

    @Test
    void aceitaDadosAnterioresNulosEmInsercao() {
        HistoricoAlteracaoRepository repository = mock(HistoricoAlteracaoRepository.class);
        HistoricoAlteracaoService service = new HistoricoAlteracaoService(repository);

        service.registrar(
                "Instituicao",
                1L,
                AcaoAuditoria.INSERIR,
                "maria@example.com",
                null,
                Map.of("nome", "Instituto \"A\""));

        ArgumentCaptor<HistoricoAlteracao> captor = ArgumentCaptor.forClass(HistoricoAlteracao.class);
        verify(repository).save(captor.capture());
        assertNull(captor.getValue().getDadosAnteriores());
        assertEquals("{\"nome\":\"Instituto \\\"A\\\"\"}", captor.getValue().getDadosNovos());
    }
}
