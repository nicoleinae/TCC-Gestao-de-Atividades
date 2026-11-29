package web.gestaoeventos.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ComprovantePresencaService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ComprovantePresencaRepository comprovantesPresencaRepository;
    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final PresencaRepository presencaRepository;
    private final UsuarioRepository usuarioRepository;
    private final comprovantePresencaMapper comprovantePresencaMapper;
    private final String validationBaseUrl;

    public ComprovantePresencaService(
            ComprovantePresencaRepository comprovantesPresencaRepository,
            AtividadeRepository atividadeRepository,
            InscricaoRepository inscricaoRepository,
            PresencaRepository presencaRepository,
            UsuarioRepository usuarioRepository,
            comprovantePresencaMapper comprovantePresencaMapper,
            @Value("${app.comprovantes-presenca.url-base}") String validationBaseUrl) {
        this.comprovantesPresencaRepository = comprovantesPresencaRepository;
        this.atividadeRepository = atividadeRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.presencaRepository = presencaRepository;
        this.usuarioRepository = usuarioRepository;
        this.comprovantePresencaMapper = comprovantePresencaMapper;
        this.validationBaseUrl = removerBarraFinal(validationBaseUrl);
    }

    @Transactional
    public List<ComprovantePresencaDtos.ComprovantePresencaResponse> emitirParaAtividade(
            String email,
            Long atividadeId) {
        Usuario operador = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário autenticado não encontrado"));
        Atividade atividade = atividadeRepository.findByIdAndAtivoTrue(atividadeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Atividade não encontrada"));
        validarColaborador(operador, atividade.getInstituicao());
        if (atividade.getStatus() != StatusAtividade.FINALIZADA) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O comprovante de presença só pode ser emitido após a finalização da atividade");
        }

        List<Presenca> presencas = presencaRepository.findAllByInscricaoAtividadeId(atividadeId);
        if (presencas.isEmpty()) {
            return List.of();
        }
        validarDadosComprovante(atividade);

        List<ComprovantePresenca> comprovantesPresencaEmitidos = new ArrayList<>();
        for (Presenca presenca : presencas) {
            Inscricao inscricao = inscricaoRepository.findByIdForUpdate(
                            presenca.getInscricao().getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Inscrição associada à presença não foi encontrada"));
            ComprovantePresenca comprovante = comprovantesPresencaRepository
                    .findByInscricaoIdForUpdate(inscricao.getId())
                    .orElse(null);
            if (comprovante == null) {
                comprovante = comprovantesPresencaRepository.saveAndFlush(
                        criarComprovante(inscricao, atividade));
            }
            comprovantesPresencaEmitidos.add(comprovante);
        }
        log.info(
                "Emissão de comprovantes processada: atividadeId={}, totalProcessados={}, operadorId={}",
                atividadeId,
                comprovantesPresencaEmitidos.size(),
                operador.getId());
        return comprovantesPresencaEmitidos.stream()
                .map(comprovantePresencaMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ComprovantePresencaDtos.ComprovantePresencaResponse buscarPorInscricao(String email, Long inscricaoId) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inscrição não encontrada"));
        validarProprietario(email, inscricao);
        return comprovantePresencaMapper.toResponse(comprovantesPresencaRepository.findByInscricaoId(inscricaoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Comprovante de presença não encontrado")));
    }

    @Transactional(readOnly = true)
    public List<ComprovantePresencaDtos.ComprovantePresencaResponse> listarDoParticipante(String email) {
        return comprovantesPresencaRepository.findAllByParticipanteEmail(email)
                .stream()
                .map(comprovantePresencaMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] baixarArquivo(String email, Long comprovantesPresencaId) {
        ComprovantePresenca comprovante = comprovantesPresencaRepository
                .findByIdAndInscricaoUsuarioEmailIgnoreCase(comprovantesPresencaId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Comprovante de presença não encontrado"));
        try {
            byte[] pdf = gerarPdf(comprovante);
            log.info("PDF de comprovante gerado sob demanda: comprovanteId={}", comprovantesPresencaId);
            return pdf;
        } catch (DocumentException | WriterException | IOException exception) {
            log.error("Erro ao gerar PDF do comprovante: comprovanteId={}", comprovantesPresencaId, exception);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível gerar o PDF do comprovante de presença",
                    exception);
        }
    }

    @Transactional(readOnly = true)
    public ComprovantePresencaDtos.ValidacaoComprovantePresencaResponse validar(String codigoValidacao) {
        ComprovantePresenca comprovantesPresenca = comprovantesPresencaRepository.findByCodigoValidacao(codigoValidacao)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Comprovante de presença não encontrado"));
        return comprovantePresencaMapper.toValidationResponse(comprovantesPresenca);
    }

    private ComprovantePresenca criarComprovante(Inscricao inscricao, Atividade atividade) {
        Instituicao instituicao = atividade.getInstituicao();
        Usuario responsavel = instituicao.getResponsavel();
        ComprovantePresenca comprovante = new ComprovantePresenca();
        comprovante.setInscricao(inscricao);
        comprovante.setNomeParticipante(inscricao.getUsuario().getNome());
        comprovante.setNomeAtividade(atividade.getNome());
        comprovante.setNomeInstituicao(instituicao.getNome());
        comprovante.setDataInicio(atividade.getDataInicio());
        comprovante.setDataFim(
                atividade.getDataFim() == null ? atividade.getDataInicio() : atividade.getDataFim());
        comprovante.setLocalRealizacao(
                atividade.isOnline() ? "Online" : atividade.getLocalRealizacao().trim());
        comprovante.setCargaHoraria(atividade.getCargaHoraria());
        comprovante.setNomeResponsavel(responsavel.getNome());
        comprovante.setCargoResponsavel(instituicao.getCargoResponsavel().trim());
        comprovante.setCodigoValidacao(gerarCodigoValidacao());
        return comprovante;
    }

    private void validarDadosComprovante(Atividade atividade) {
        if (atividade.getDataInicio() == null
                || atividade.getCargaHoraria() == null
                || atividade.getCargaHoraria() < 1
                || atividade.getNome() == null
                || atividade.getNome().isBlank()
                || atividade.getInstituicao().getNome() == null
                || atividade.getInstituicao().getNome().isBlank()
                || atividade.getInstituicao().getResponsavel() == null
                || atividade.getInstituicao().getResponsavel().getNome() == null
                || atividade.getInstituicao().getResponsavel().getNome().isBlank()
                || atividade.getInstituicao().getCargoResponsavel() == null
                || atividade.getInstituicao().getCargoResponsavel().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Dados obrigatórios para emissão do comprovante de presença estão incompletos");
        }
        if (atividade.getDataFim() != null
                && atividade.getDataFim().isBefore(atividade.getDataInicio())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A data final da atividade não pode ser anterior à data inicial");
        }
        if (!atividade.isOnline()
                && (atividade.getLocalRealizacao() == null
                || atividade.getLocalRealizacao().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Informe o local de realização antes de emitir o comprovante de presença");
        }
    }

    private void validarColaborador(Usuario usuario, Instituicao instituicao) {
        boolean colaborador = usuario.getInstituicoes().stream()
                .anyMatch(vinculo -> vinculo.getId().equals(instituicao.getId()));
        if (!colaborador) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente um colaborador da instituição pode emitir comprovantes de presença");
        }
    }

    private void validarProprietario(String email, Inscricao inscricao) {
        if (!inscricao.getUsuario().getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente o participante inscrito pode acessar este comprovante de presença");
        }
    }

    private String gerarCodigoValidacao() {
        byte[] codigo = new byte[32];
        SECURE_RANDOM.nextBytes(codigo);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(codigo);
    }

    private String urlValidacao(String codigo) {
        return validationBaseUrl + "/comprovantes-presenca/validar/" + codigo;
    }

    private byte[] gerarPdf(ComprovantePresenca comprovantesPresenca)
            throws DocumentException, WriterException, IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 48, 48, 36, 36);
        try (document) {
            PdfWriter.getInstance(document, output);
            document.open();
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA, 24, Font.BOLD);
            Font corpo = FontFactory.getFont(FontFactory.HELVETICA, 13);
            Paragraph cabecalho = new Paragraph("COMPROVANTE DE PRESENÇA", titulo);
            cabecalho.setAlignment(Element.ALIGN_CENTER);
            document.add(cabecalho);
            document.add(new Paragraph(" "));
            adicionarParagrafo(document, corpo, "Comprovamos que "
                    + comprovantesPresenca.getNomeParticipante()
                    + " esteve presente na atividade \"" + comprovantesPresenca.getNomeAtividade() + "\".");
            adicionarParagrafo(document, corpo, "Instituição responsável: "
                    + comprovantesPresenca.getNomeInstituicao() + ".");
            adicionarParagrafo(document, corpo, "Realização: "
                    + comprovantesPresenca.getDataInicio().format(DATE_FORMAT)
                    + (comprovantesPresenca.getDataInicio().equals(comprovantesPresenca.getDataFim())
                    ? "" : " a " + comprovantesPresenca.getDataFim().format(DATE_FORMAT))
                    + " - " + comprovantesPresenca.getLocalRealizacao() + ".");
            adicionarParagrafo(document, corpo, "Carga horária total: "
                    + comprovantesPresenca.getCargaHoraria() + " horas.");
            adicionarParagrafo(document, corpo, "Emitido em "
                    + comprovantesPresenca.getDataEmissao().toLocalDate().format(DATE_FORMAT) + ".");
            document.add(new Paragraph(" "));
            Paragraph assinatura = new Paragraph(
                    comprovantesPresenca.getNomeResponsavel() + "\n"
                            + comprovantesPresenca.getCargoResponsavel() + "\n"
                            + comprovantesPresenca.getNomeInstituicao(),
                    corpo);
            assinatura.setAlignment(Element.ALIGN_CENTER);
            document.add(assinatura);
            document.add(new Paragraph(" "));
            Paragraph codigo = new Paragraph(
                    "Código de validação: " + comprovantesPresenca.getCodigoValidacao(), corpo);
            codigo.setAlignment(Element.ALIGN_CENTER);
            document.add(codigo);

            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(
                    urlValidacao(comprovantesPresenca.getCodigoValidacao()),
                    BarcodeFormat.QR_CODE,
                    220,
                    220,
                    hints);
            BufferedImage qrCode = MatrixToImageWriter.toBufferedImage(matrix);
            ByteArrayOutputStream qrOutput = new ByteArrayOutputStream();
            if (!ImageIO.write(qrCode, "PNG", qrOutput)) {
                throw new IOException("Não foi possível codificar o QR Code");
            }
            Image qrImage = Image.getInstance(qrOutput.toByteArray());
            qrImage.scaleAbsolute(125, 125);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            document.add(qrImage);
        }
        return output.toByteArray();
    }

    private void adicionarParagrafo(Document document, Font font, String texto)
            throws DocumentException {
        Paragraph paragraph = new Paragraph(texto, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        document.add(paragraph);
        document.add(new Paragraph(" "));
    }

    private static String removerBarraFinal(String url) {
        String result = url.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
