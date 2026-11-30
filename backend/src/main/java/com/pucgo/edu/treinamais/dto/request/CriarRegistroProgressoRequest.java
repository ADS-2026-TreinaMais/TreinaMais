package com.pucgo.edu.treinamais.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Parte JSON "dados" do upload multipart de um registro de progresso.
 * {@code fotos} traz os metadados de cada imagem enviada na parte "fotos", na mesma ordem.
 */
public record CriarRegistroProgressoRequest(

        @PastOrPresent(message = "A data do registro não pode estar no futuro")
        LocalDate dataRegistro,

        @DecimalMin(value = "20.0", message = "Peso deve ser no mínimo 20 kg")
        @DecimalMax(value = "400.0", message = "Peso deve ser no máximo 400 kg")
        BigDecimal pesoKg,

        @DecimalMin(value = "2.0", message = "Percentual de gordura deve ser no mínimo 2%")
        @DecimalMax(value = "70.0", message = "Percentual de gordura deve ser no máximo 70%")
        BigDecimal percentualGordura,

        @DecimalMin(value = "30.0", message = "Cintura deve ser no mínimo 30 cm")
        @DecimalMax(value = "250.0", message = "Cintura deve ser no máximo 250 cm")
        BigDecimal cinturaCm,

        @DecimalMin(value = "10.0", message = "Braço deve ser no mínimo 10 cm")
        @DecimalMax(value = "100.0", message = "Braço deve ser no máximo 100 cm")
        BigDecimal bracoCm,

        @Size(max = 500, message = "Observação deve ter no máximo 500 caracteres")
        String observacao,

        @Valid
        List<FotoMetadados> fotos
) {

    public record FotoMetadados(
            @Min(value = 1, message = "Largura inválida") @Max(value = 10000, message = "Largura inválida")
            Integer width,
            @Min(value = 1, message = "Altura inválida") @Max(value = 10000, message = "Altura inválida")
            Integer height
    ) {
    }
}
