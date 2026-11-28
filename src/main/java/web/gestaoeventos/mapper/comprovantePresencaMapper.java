package web.gestaoeventos.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import web.gestaoeventos.dto.ComprovantePresencaDtos;
import web.gestaoeventos.entity.ComprovantePresenca;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface comprovantePresencaMapper {

    @Mapping(target = "inscricaoId", source = "inscricao.id")
    ComprovantePresencaDtos.ComprovantePresencaResponse toResponse(
            ComprovantePresenca comprovante);

    @Mapping(target = "valido", constant = "true")
    ComprovantePresencaDtos.ValidacaoComprovantePresencaResponse toValidationResponse(ComprovantePresenca comprovante);
}
