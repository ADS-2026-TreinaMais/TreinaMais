package com.pucgo.edu.treinamais.network.dto;

import java.util.Collections;
import java.util.List;

public class CatalogoExercicioPageResponseDto {

    private List<CatalogoExercicioResponseDto> itens;
    private long total;
    private boolean hasNextPage;
    private String nextCursor;
    private String origem;

    public CatalogoExercicioPageResponseDto() {
    }

    public List<CatalogoExercicioResponseDto> getItens() {
        return itens != null ? itens : Collections.emptyList();
    }

    public void setItens(List<CatalogoExercicioResponseDto> itens) {
        this.itens = itens;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public boolean isHasNextPage() {
        return hasNextPage;
    }

    public void setHasNextPage(boolean hasNextPage) {
        this.hasNextPage = hasNextPage;
    }

    public String getNextCursor() {
        return nextCursor;
    }

    public void setNextCursor(String nextCursor) {
        this.nextCursor = nextCursor;
    }

    public String getOrigem() {
        return origem;
    }

    public void setOrigem(String origem) {
        this.origem = origem;
    }
}
