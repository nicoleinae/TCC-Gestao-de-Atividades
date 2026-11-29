package web.gestaoeventos.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import java.util.List;

@Slf4j
@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final AuxiliarAtividadeRepository auxiliarAtividadeRepository;
    private final InstituicaoRepository instituicaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AtividadeMapper atividadeMapper;
    private final HistoricoAlteracaoService historicoAlteracaoService;

    public AtividadeService(
            AtividadeRepository atividadeRepository,
            AuxiliarAtividadeRepository auxiliarAtividadeRepository,
            InstituicaoRepository instituicaoRepository,
            UsuarioRepository usuarioRepository,
            AtividadeMapper atividadeMapper,
            HistoricoAlteracaoService historicoAlteracaoService) {
        this.atividadeRepository = atividadeRepository;
        this.auxiliarAtividadeRepository = auxiliarAtividadeRepository;
        this.instituicaoRepository = instituicaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.atividadeMapper = atividadeMapper;
        this.historicoAlteracaoService = historicoAlteracaoService;
    }

    @Transactional
    public AtividadeResponse criar(
            Authentication authentication,
            CriarAtividadeRequest request) {
        Usuario usuario = buscarUsuario(authentication.getName());
        Instituicao instituicao = buscarInstituicao(request.instituicaoId());
        validarVinculo(usuario, instituicao);
        validarPeriodo(request.dataInicio(), request.dataFim());

        Atividade atividade = atividadeMapper.toEntity(request);
        atividade.setInstituicao(instituicao);

        Atividade salva = atividadeRepository.save(atividade);
        historicoAlteracaoService.registrar(
                "Atividade",
                salva.getId(),
                AcaoAuditoria.INSERIR,
                usuario.getEmail(),
                null,
                historicoAlteracaoService.snapshotAtividade(salva));

        log.info(
                "Atividade criada: atividadeId={}, instituicaoId={}, operadorId={}",
                salva.getId(),
                instituicao.getId(),
                usuario.getId());
        return atividadeMapper.toResponse(salva);
    }

    @Transactional(readOnly = true)
    public List<AtividadeResponse> listar(String email) {
        Usuario usuario = buscarUsuario(email);
        return atividadeRepository
                .findVisiveisParaUsuario(usuario.getId(), StatusAtividade.PUBLICADA)
                .stream()
                .map(atividadeMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> listarIdsAuxiliar(String email) {
        Usuario usuario = buscarUsuario(email);
        return auxiliarAtividadeRepository.findAtividadeIdsAtivasByUsuarioId(usuario.getId());
    }

    @Transactional(readOnly = true)
    public AtividadeResponse buscarPorId(String email, Long id) {
        Usuario usuario = buscarUsuario(email);
        Atividade atividade = atividadeRepository
                .findVisivelPorIdParaUsuario(id, usuario.getId(), StatusAtividade.PUBLICADA)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Atividade não encontrada"));
        return atividadeMapper.toResponse(atividade);
    }

    @Transactional
    public AtividadeResponse atualizar(
            String email,
            Long id,
            AtualizarAtividadeRequest request) {
        Usuario usuario = buscarUsuario(email);
        Atividade atividade = buscarAtiva(id);
        validarVinculo(usuario, atividade.getInstituicao());
        validarPeriodo(request.dataInicio(), request.dataFim());

        var antes = historicoAlteracaoService.snapshotAtividade(atividade);
        atividadeMapper.update(request, atividade);
        Atividade salva = atividadeRepository.save(atividade);
        historicoAlteracaoService.registrar(
                "Atividade",
                salva.getId(),
                AcaoAuditoria.ATUALIZAR,
                usuario.getEmail(),
                antes,
                historicoAlteracaoService.snapshotAtividade(salva));

        log.info("Atividade atualizada: atividadeId={}, operadorId={}", salva.getId(), usuario.getId());
        return atividadeMapper.toResponse(salva);
    }

    @Transactional
    public AtividadeResponse alterarStatus(
            String email,
            Long id,
            AlterarStatusRequest request) {
        Usuario usuario = buscarUsuario(email);
        Atividade atividade = buscarAtiva(id);
        validarVinculo(usuario, atividade.getInstituicao());

        StatusAtividade statusAnterior = atividade.getStatus();
        var antes = historicoAlteracaoService.snapshotAtividade(atividade);
        atividade.setStatus(request.status());
        Atividade salva = atividadeRepository.save(atividade);
        historicoAlteracaoService.registrar(
                "Atividade",
                salva.getId(),
                AcaoAuditoria.ATUALIZAR,
                usuario.getEmail(),
                antes,
                historicoAlteracaoService.snapshotAtividade(salva));
        log.info(
                "Status da atividade alterado: atividadeId={}, de={}, para={}, operadorId={}",
                salva.getId(),
                statusAnterior,
                salva.getStatus(),
                usuario.getId());
        return atividadeMapper.toResponse(salva);
    }

    @Transactional
    public void desativar(String email, Long id) {
        Usuario usuario = buscarUsuario(email);
        Atividade atividade = buscarAtiva(id);
        validarVinculo(usuario, atividade.getInstituicao());

        var antes = historicoAlteracaoService.snapshotAtividade(atividade);
        atividade.setAtivo(false);
        atividadeRepository.save(atividade);
        historicoAlteracaoService.registrar(
                "Atividade",
                atividade.getId(),
                AcaoAuditoria.REMOVER,
                usuario.getEmail(),
                antes,
                historicoAlteracaoService.snapshotAtividade(atividade));
        log.info("Atividade desativada logicamente: atividadeId={}, operadorId={}", atividade.getId(), usuario.getId());
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não encontrado"));
    }

    private Instituicao buscarInstituicao(Long id) {
        return instituicaoRepository.findById(id)
                .filter(Instituicao::isAtivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Instituição não encontrada"));
    }

    private Atividade buscarAtiva(Long id) {
        return atividadeRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Atividade não encontrada"));
    }

    private void validarVinculo(Usuario usuario, Instituicao instituicao) {
        boolean vinculado = usuario.getInstituicoes().stream()
                .anyMatch(instituicaoAtual -> instituicaoAtual.getId().equals(instituicao.getId()));
        if (!vinculado) {
            log.warn(
                    "Acesso negado à atividade por falta de vínculo institucional: usuarioId={}, instituicaoId={}",
                    usuario.getId(),
                    instituicao.getId());
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Usuário não está vinculado à instituição");
        }
    }

    private void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data final não pode ser anterior à data inicial");
        }
    }

}
