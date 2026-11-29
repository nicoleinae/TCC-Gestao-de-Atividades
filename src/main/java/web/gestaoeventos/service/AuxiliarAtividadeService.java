package web.gestaoeventos.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.gestaoeventos.dto.AuxiliarAtividadeDtos.AuxiliarResponse;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.AuxiliarAtividade;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.mapper.AuxiliarAtividadeMapper;
import web.gestaoeventos.repository.AtividadeRepository;
import web.gestaoeventos.repository.AuxiliarAtividadeRepository;
import web.gestaoeventos.repository.UsuarioRepository;

import java.util.List;

@Slf4j
@Service
public class AuxiliarAtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final AuxiliarAtividadeRepository auxiliarRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuxiliarAtividadeMapper auxiliarMapper;
    private final HistoricoAlteracaoService historicoAlteracaoService;

    public AuxiliarAtividadeService(
            AtividadeRepository atividadeRepository,
            AuxiliarAtividadeRepository auxiliarRepository,
            UsuarioRepository usuarioRepository,
            AuxiliarAtividadeMapper auxiliarMapper,
            HistoricoAlteracaoService historicoAlteracaoService) {
        this.atividadeRepository = atividadeRepository;
        this.auxiliarRepository = auxiliarRepository;
        this.usuarioRepository = usuarioRepository;
        this.auxiliarMapper = auxiliarMapper;
        this.historicoAlteracaoService = historicoAlteracaoService;
    }

    @Transactional
    public AuxiliarResponse vincular(
            Long atividadeId,
            String emailAuxiliar,
            String emailResponsavel) {
        Atividade atividade = buscarAtividade(atividadeId);
        Usuario responsavel = buscarUsuario(emailResponsavel);
        validarAcessoAInstituicao(responsavel, atividade);

        Usuario auxiliar = usuarioRepository.findByEmailIgnoreCase(emailAuxiliar)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuário auxiliar não encontrado"));

        AuxiliarAtividade existente = auxiliarRepository
                .findByAtividadeIdAndAuxiliarId(atividadeId, auxiliar.getId())
                .orElse(null);
        var antes = existente == null ? null : historicoAlteracaoService.snapshotAuxiliar(existente);
        AcaoAuditoria acao = existente == null ? AcaoAuditoria.INSERIR : AcaoAuditoria.ATUALIZAR;

        AuxiliarAtividade vinculo = existente != null ? existente : new AuxiliarAtividade();
        vinculo.setAtividade(atividade);
        vinculo.setAuxiliar(auxiliar);
        vinculo.setAtivo(true);

        AuxiliarAtividade salvo = auxiliarRepository.save(vinculo);
        historicoAlteracaoService.registrar(
                "AuxiliarAtividade",
                salvo.getId(),
                acao,
                responsavel.getEmail(),
                antes,
                historicoAlteracaoService.snapshotAuxiliar(salvo));

        log.info(
                "Auxiliar vinculado à atividade: atividadeId={}, auxiliarId={}, acao={}, operadorId={}",
                atividadeId,
                auxiliar.getId(),
                acao,
                responsavel.getId());
        return auxiliarMapper.toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<AuxiliarResponse> listar(
            Long atividadeId,
            String emailUsuario) {
        Atividade atividade = buscarAtividade(atividadeId);

        if (emailUsuario != null) {
            Usuario usuario = buscarUsuario(emailUsuario);
            boolean colaboradorVinculado = usuario.getInstituicoes().stream()
                    .anyMatch(instituicao -> instituicao.getId().equals(
                            atividade.getInstituicao().getId()));
            boolean auxiliarVinculado = auxiliarRepository
                    .findByAtividadeIdAndAuxiliarId(atividadeId, usuario.getId())
                    .filter(AuxiliarAtividade::isAtivo)
                    .isPresent();

            if (!colaboradorVinculado && !auxiliarVinculado) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Usuário não está vinculado à atividade");
            }
        }

        return auxiliarRepository.findAllByAtividadeIdAndAtivoTrue(atividadeId)
                .stream()
        .map(auxiliarMapper::toResponse)
                .toList();
    }

    @Transactional
    public void desvincular(Long atividadeId, Long usuarioId, String emailResponsavel) {
        Atividade atividade = buscarAtividade(atividadeId);
        Usuario responsavel = buscarUsuario(emailResponsavel);
        validarAcessoAInstituicao(responsavel, atividade);

        AuxiliarAtividade vinculo = auxiliarRepository
                .findByAtividadeIdAndAuxiliarId(atividadeId, usuarioId)
                .filter(AuxiliarAtividade::isAtivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vínculo de auxiliar não encontrado"));
        var antes = historicoAlteracaoService.snapshotAuxiliar(vinculo);
        vinculo.setAtivo(false);
        auxiliarRepository.save(vinculo);
        historicoAlteracaoService.registrar(
                "AuxiliarAtividade",
                vinculo.getId(),
                AcaoAuditoria.REMOVER,
                responsavel.getEmail(),
                antes,
                historicoAlteracaoService.snapshotAuxiliar(vinculo));
        log.info(
                "Auxiliar desvinculado da atividade: atividadeId={}, auxiliarId={}, operadorId={}",
                atividadeId,
                usuarioId,
                responsavel.getId());
    }

    private Atividade buscarAtividade(Long id) {
        return atividadeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Atividade não encontrada"));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não encontrado"));
    }

    private void validarAcessoAInstituicao(Usuario usuario, Atividade atividade) {
        boolean colaboradorVinculado = usuario.getInstituicoes()
                .stream()
                .anyMatch(instituicao -> instituicao.getId().equals(
                        atividade.getInstituicao().getId()));
        if (!colaboradorVinculado) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Usuário não está vinculado à instituição da atividade");
        }
    }

}
