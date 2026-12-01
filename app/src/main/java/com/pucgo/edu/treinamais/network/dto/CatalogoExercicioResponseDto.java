package com.pucgo.edu.treinamais.network.dto;

import java.util.Collections;
import java.util.List;

public class CatalogoExercicioResponseDto {

    private String externalId;
    private String nome;
    private String gifUrl;
    private List<String> bodyParts;
    private List<String> equipments;
    private List<String> targetMuscles;
    private List<String> secondaryMuscles;
    private List<String> instrucoes;

    public CatalogoExercicioResponseDto() {
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getGifUrl() {
        return gifUrl;
    }

    public void setGifUrl(String gifUrl) {
        this.gifUrl = gifUrl;
    }

    public List<String> getBodyParts() {
        return bodyParts != null ? bodyParts : Collections.emptyList();
    }

    public void setBodyParts(List<String> bodyParts) {
        this.bodyParts = bodyParts;
    }

    public List<String> getEquipments() {
        return equipments != null ? equipments : Collections.emptyList();
    }

    public void setEquipments(List<String> equipments) {
        this.equipments = equipments;
    }

    public List<String> getTargetMuscles() {
        return targetMuscles != null ? targetMuscles : Collections.emptyList();
    }

    public void setTargetMuscles(List<String> targetMuscles) {
        this.targetMuscles = targetMuscles;
    }

    public List<String> getSecondaryMuscles() {
        return secondaryMuscles != null ? secondaryMuscles : Collections.emptyList();
    }

    public void setSecondaryMuscles(List<String> secondaryMuscles) {
        this.secondaryMuscles = secondaryMuscles;
    }

    public List<String> getInstrucoes() {
        return instrucoes != null ? instrucoes : Collections.emptyList();
    }

    public void setInstrucoes(List<String> instrucoes) {
        this.instrucoes = instrucoes;
    }
}
