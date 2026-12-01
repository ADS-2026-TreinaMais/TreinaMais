package com.pucgo.edu.treinamais.network.dto;

import java.util.Collections;
import java.util.List;

public class CatalogoFiltrosResponseDto {

    private List<String> bodyParts;
    private List<String> muscles;
    private List<String> equipments;

    public CatalogoFiltrosResponseDto() {
    }

    public List<String> getBodyParts() {
        return bodyParts != null ? bodyParts : Collections.emptyList();
    }

    public void setBodyParts(List<String> bodyParts) {
        this.bodyParts = bodyParts;
    }

    public List<String> getMuscles() {
        return muscles != null ? muscles : Collections.emptyList();
    }

    public void setMuscles(List<String> muscles) {
        this.muscles = muscles;
    }

    public List<String> getEquipments() {
        return equipments != null ? equipments : Collections.emptyList();
    }

    public void setEquipments(List<String> equipments) {
        this.equipments = equipments;
    }
}
