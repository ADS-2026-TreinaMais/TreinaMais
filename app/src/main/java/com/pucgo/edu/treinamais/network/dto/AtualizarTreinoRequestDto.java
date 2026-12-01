package com.pucgo.edu.treinamais.network.dto;

import java.util.ArrayList;
import java.util.List;

public class AtualizarTreinoRequestDto {

    private String nome;
    private String descricao;
    private String objetivo;
    private String status;
    private List<ExercicioRequestDto> exercicios = new ArrayList<>();

    public AtualizarTreinoRequestDto() {
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getObjetivo() {
        return objetivo;
    }

    public void setObjetivo(String objetivo) {
        this.objetivo = objetivo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<ExercicioRequestDto> getExercicios() {
        return exercicios;
    }

    public void setExercicios(List<ExercicioRequestDto> exercicios) {
        this.exercicios = exercicios;
    }
}
