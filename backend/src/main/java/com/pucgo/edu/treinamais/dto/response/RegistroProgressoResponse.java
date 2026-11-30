package com.pucgo.edu.treinamais.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Registro de progresso sem os bytes das imagens: cada foto é baixada por
 * GET /api/progresso/fotos/{idFoto} (ou /thumb).
 */
public record RegistroProgressoResponse(
        Long id,
        Long alunoId,
        LocalDate dataRegistro,
        BigDecimal pesoKg,
        BigDecimal percentualGordura,
        BigDecimal cinturaCm,
        BigDecimal bracoCm,
        String observacao,
        LocalDateTime criadoEm,
        List<Foto> fotos
) {

    public record Foto(
            Long idFoto,
            Integer width,
            Integer height,
            Integer sizeBytes,
            boolean possuiThumb,
            OffsetDateTime createdAt
    ) {
    }
}
