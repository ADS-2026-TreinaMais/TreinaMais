package com.pucgo.edu.treinamais.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Formatação dos registros de progresso (datas, tempo decorrido e medidas) em pt-BR. */
public final class FormatoProgresso {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);

    private FormatoProgresso() {
    }

    /** Converte "yyyy-MM-dd" (LocalDate do backend); null se ausente ou inválida. */
    @Nullable
    public static LocalDate lerData(@Nullable String iso) {
        if (iso == null || iso.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(iso.length() > 10 ? iso.substring(0, 10) : iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** "28/11/2026"; "—" se a data for null. */
    @NonNull
    public static String data(@Nullable LocalDate data) {
        return data == null ? "—" : DATA.format(data);
    }

    /** "hoje", "ontem", "há 3 dias", "há 2 semanas", "há 1 mês", "há 2 anos"; "" se null. */
    @NonNull
    public static String tempoDecorrido(@Nullable LocalDate data) {
        return tempoDecorrido(data, LocalDate.now());
    }

    @NonNull
    static String tempoDecorrido(@Nullable LocalDate data, @NonNull LocalDate hoje) {
        if (data == null) {
            return "";
        }
        long dias = ChronoUnit.DAYS.between(data, hoje);
        if (dias <= 0) {
            return "hoje";
        }
        if (dias == 1) {
            return "ontem";
        }
        if (dias < 7) {
            return "há " + dias + " dias";
        }
        if (dias < 30) {
            long semanas = dias / 7;
            return semanas == 1 ? "há 1 semana" : "há " + semanas + " semanas";
        }
        Period periodo = Period.between(data, hoje);
        if (periodo.getYears() < 1) {
            int meses = Math.max(1, periodo.getMonths());
            return meses == 1 ? "há 1 mês" : "há " + meses + " meses";
        }
        int anos = periodo.getYears();
        return anos == 1 ? "há 1 ano" : "há " + anos + " anos";
    }

    /** "72,5" (até 2 casas, vírgula decimal); null se o valor for null. */
    @Nullable
    public static String numero(@Nullable Double valor) {
        if (valor == null) {
            return null;
        }
        DecimalFormat formato = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(PT_BR));
        return formato.format(valor);
    }

    /** "72,5 kg"; null se o valor for null. */
    @Nullable
    public static String medida(@Nullable Double valor, @NonNull String unidade) {
        String n = numero(valor);
        return n == null ? null : n + " " + unidade;
    }
}
