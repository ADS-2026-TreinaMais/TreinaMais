package com.pucgo.edu.treinamais.network.dto;

import java.util.List;

/** Resposta de /api/progresso. As datas chegam como texto ISO-8601. */
public class RegistroProgressoResponseDto {

    private Long id;
    private Long alunoId;
    private String dataRegistro;
    private Double pesoKg;
    private Double percentualGordura;
    private Double cinturaCm;
    private Double bracoCm;
    private String observacao;
    private String criadoEm;
    private List<Foto> fotos;

    public Long getId() { return id; }
    public Long getAlunoId() { return alunoId; }
    public String getDataRegistro() { return dataRegistro; }
    public Double getPesoKg() { return pesoKg; }
    public Double getPercentualGordura() { return percentualGordura; }
    public Double getCinturaCm() { return cinturaCm; }
    public Double getBracoCm() { return bracoCm; }
    public String getObservacao() { return observacao; }
    public String getCriadoEm() { return criadoEm; }
    public List<Foto> getFotos() { return fotos; }

    public static class Foto {
        private Long idFoto;
        private Integer width;
        private Integer height;
        private Integer sizeBytes;
        private boolean possuiThumb;
        private String createdAt;

        public Long getIdFoto() { return idFoto; }
        public Integer getWidth() { return width; }
        public Integer getHeight() { return height; }
        public Integer getSizeBytes() { return sizeBytes; }
        public boolean isPossuiThumb() { return possuiThumb; }
        public String getCreatedAt() { return createdAt; }
    }
}
