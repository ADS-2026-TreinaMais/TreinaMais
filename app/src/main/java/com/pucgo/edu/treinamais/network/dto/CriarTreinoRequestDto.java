package com.pucgo.edu.treinamais.network.dto;

import java.util.ArrayList;
import java.util.List;

public class CriarTreinoRequestDto {

    private String nome;
    private String descricao;
    private String objetivo;
    private List<ExercicioRequestDto> exercicios = new ArrayList<>();
    private List<Long> alunoIds = new ArrayList<>();

    public CriarTreinoRequestDto() {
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

    public List<ExercicioRequestDto> getExercicios() {
        return exercicios;
    }

    public void setExercicios(List<ExercicioRequestDto> exercicios) {
        this.exercicios = exercicios;
    }

    public List<Long> getAlunoIds() {
        return alunoIds;
    }

    public void setAlunoIds(List<Long> alunoIds) {
        this.alunoIds = alunoIds;
    }
}
