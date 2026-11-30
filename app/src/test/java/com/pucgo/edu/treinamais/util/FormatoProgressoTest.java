package com.pucgo.edu.treinamais.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDate;

public class FormatoProgressoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 30);

    private static String decorrido(LocalDate data) {
        return FormatoProgresso.tempoDecorrido(data, HOJE);
    }

    @Test
    public void tempoDecorrido_diasESemanas() {
        assertEquals("hoje", decorrido(HOJE));
        assertEquals("ontem", decorrido(HOJE.minusDays(1)));
        assertEquals("há 6 dias", decorrido(HOJE.minusDays(6)));
        assertEquals("há 1 semana", decorrido(HOJE.minusDays(7)));
        assertEquals("há 4 semanas", decorrido(HOJE.minusDays(29)));
    }

    @Test
    public void tempoDecorrido_mesesEAnos() {
        assertEquals("há 1 mês", decorrido(HOJE.minusDays(30)));
        assertEquals("há 11 meses", decorrido(HOJE.minusMonths(11)));
        assertEquals("há 1 ano", decorrido(HOJE.minusYears(1)));
        assertEquals("há 3 anos", decorrido(HOJE.minusYears(3).minusMonths(2)));
    }

    @Test
    public void tempoDecorrido_nullOuFuturo() {
        assertEquals("", decorrido(null));
        assertEquals("hoje", decorrido(HOJE.plusDays(2)));
    }

    @Test
    public void lerDataEFormatar() {
        assertEquals("28/11/2026", FormatoProgresso.data(FormatoProgresso.lerData("2026-11-28")));
        assertEquals("—", FormatoProgresso.data(FormatoProgresso.lerData("invalida")));
        assertNull(FormatoProgresso.lerData(null));
    }

    @Test
    public void medidaEmPtBr() {
        assertEquals("72,5 kg", FormatoProgresso.medida(72.5, "kg"));
        assertEquals("80 kg", FormatoProgresso.medida(80.0, "kg"));
        assertNull(FormatoProgresso.medida(null, "kg"));
    }
}
