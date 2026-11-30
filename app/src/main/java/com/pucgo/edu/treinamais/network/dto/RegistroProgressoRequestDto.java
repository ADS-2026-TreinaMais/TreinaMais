package com.pucgo.edu.treinamais.network.dto;

import java.util.List;

/**
 * Parte JSON "dados" do POST /api/progresso/me.
 * Campos null não são serializados pelo Gson, e o backend os grava como NULL.
 * dataRegistro omitido = data de hoje (definida pelo backend).
 */
public class RegistroProgressoRequestDto {

    private Double pesoKg;
    private Double percentualGordura;
    private Double cinturaCm;
    private Double bracoCm;
    private String observacao;
    private List<FotoMetadados> fotos;

    public RegistroProgressoRequestDto(Double pesoKg, Double percentualGordura, Double cinturaCm,
                                       Double bracoCm, String observacao, List<FotoMetadados> fotos) {
        this.pesoKg = pesoKg;
        this.percentualGordura = percentualGordura;
        this.cinturaCm = cinturaCm;
        this.bracoCm = bracoCm;
        this.observacao = observacao;
        this.fotos = fotos;
    }

    /** Dimensões de cada foto enviada na parte "fotos", na mesma ordem. */
    public static class FotoMetadados {
        private final Integer width;
        private final Integer height;

        public FotoMetadados(Integer width, Integer height) {
            this.width = width;
            this.height = height;
        }
    }
}
