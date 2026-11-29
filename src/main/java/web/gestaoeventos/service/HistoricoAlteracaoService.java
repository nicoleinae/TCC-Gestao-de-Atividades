package web.gestaoeventos.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoeventos.entity.Atividade;
import web.gestaoeventos.entity.AuxiliarAtividade;
import web.gestaoeventos.entity.HistoricoAlteracao;
import web.gestaoeventos.entity.Instituicao;
import web.gestaoeventos.entity.Usuario;
import web.gestaoeventos.entity.enums.AcaoAuditoria;
import web.gestaoeventos.repository.HistoricoAlteracaoRepository;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class HistoricoAlteracaoService {

    private final HistoricoAlteracaoRepository historicoAlteracaoRepository;

    public HistoricoAlteracaoService(HistoricoAlteracaoRepository historicoAlteracaoRepository) {
        this.historicoAlteracaoRepository = historicoAlteracaoRepository;
    }

    @Transactional
    public void registrar(
            String entidade,
            Long entidadeId,
            AcaoAuditoria acao,
            String atorEmail,
            Map<String, Object> dadosAnteriores,
            Map<String, Object> dadosNovos) {
        if (entidadeId == null) {
            return;
        }
        HistoricoAlteracao registro = new HistoricoAlteracao();
        registro.setEntidade(entidade);
        registro.setEntidadeId(entidadeId);
        registro.setAcao(acao);
        registro.setAtorEmail(atorEmail);
        registro.setDadosAnteriores(dadosAnteriores == null ? null : toJson(dadosAnteriores));
        registro.setDadosNovos(dadosNovos == null ? null : toJson(dadosNovos));
        historicoAlteracaoRepository.save(registro);
    }

    public Map<String, Object> snapshotAtividade(Atividade atividade) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("instituicaoId", atividade.getInstituicao() == null ? null : atividade.getInstituicao().getId());
        dados.put("nome", atividade.getNome());
        dados.put("descricao", atividade.getDescricao());
        dados.put("cargaHoraria", atividade.getCargaHoraria());
        dados.put("dataInicio", atividade.getDataInicio() == null ? null : atividade.getDataInicio().toString());
        dados.put("dataFim", atividade.getDataFim() == null ? null : atividade.getDataFim().toString());
        dados.put("localRealizacao", atividade.getLocalRealizacao());
        dados.put("online", atividade.isOnline());
        dados.put("horarioInicio", atividade.getHorarioInicio());
        dados.put("status", atividade.getStatus() == null ? null : atividade.getStatus().name());
        dados.put("ativo", atividade.isAtivo());
        return dados;
    }

    public Map<String, Object> snapshotInstituicao(Instituicao instituicao) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", instituicao.getNome());
        dados.put("cargoResponsavel", instituicao.getCargoResponsavel());
        dados.put("cnpj", instituicao.getCnpj());
        dados.put("email", instituicao.getEmail());
        dados.put("telefone", instituicao.getTelefone());
        dados.put("logradouro", instituicao.getLogradouro());
        dados.put("numero", instituicao.getNumero());
        dados.put("complemento", instituicao.getComplemento());
        dados.put("bairro", instituicao.getBairro());
        dados.put("cidade", instituicao.getCidade());
        dados.put("estado", instituicao.getEstado());
        dados.put("cep", instituicao.getCep());
        dados.put("responsavelId", instituicao.getResponsavel() == null ? null : instituicao.getResponsavel().getId());
        dados.put("ativo", instituicao.isAtivo());
        return dados;
    }

    public Map<String, Object> snapshotUsuarioPerfil(Usuario usuario) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", usuario.getNome());
        dados.put("sexo", usuario.getSexo() == null ? null : usuario.getSexo().name());
        dados.put("telefone", usuario.getTelefone());
        dados.put("logradouro", usuario.getLogradouro());
        dados.put("numero", usuario.getNumero());
        dados.put("complemento", usuario.getComplemento());
        dados.put("bairro", usuario.getBairro());
        dados.put("cidade", usuario.getCidade());
        dados.put("estado", usuario.getEstado());
        dados.put("cep", usuario.getCep());
        dados.put("ativo", usuario.isAtivo());
        return dados;
    }

    public Map<String, Object> snapshotAuxiliar(AuxiliarAtividade vinculo) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("atividadeId", vinculo.getAtividade() == null ? null : vinculo.getAtividade().getId());
        dados.put("auxiliarId", vinculo.getAuxiliar() == null ? null : vinculo.getAuxiliar().getId());
        dados.put("ativo", vinculo.isAtivo());
        return dados;
    }

    static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        Iterator<Map.Entry<String, Object>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Object> entry = iterator.next();
            appendJsonString(sb, entry.getKey());
            sb.append(':');
            appendJsonValue(sb, entry.getValue());
            if (iterator.hasNext()) {
                sb.append(',');
            }
        }
        sb.append('}');
        return sb.toString();
    }

    private static void appendJsonValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof Boolean || value instanceof Number) {
            sb.append(value);
        } else {
            appendJsonString(sb, value.toString());
        }
    }

    private static void appendJsonString(StringBuilder sb, String value) {
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
