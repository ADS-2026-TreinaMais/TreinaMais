package com.pucgo.edu.treinamais.network;

import com.google.gson.Gson;
import com.pucgo.edu.treinamais.network.dto.AtualizarTreinoRequestDto;
import com.pucgo.edu.treinamais.network.dto.CatalogoExercicioPageResponseDto;
import com.pucgo.edu.treinamais.network.dto.CatalogoExercicioResponseDto;
import com.pucgo.edu.treinamais.network.dto.CatalogoFiltrosResponseDto;
import com.pucgo.edu.treinamais.network.dto.CriarTreinoRequestDto;
import com.pucgo.edu.treinamais.network.dto.ExercicioRequestDto;
import com.pucgo.edu.treinamais.network.dto.ExercicioResponseDto;
import com.pucgo.edu.treinamais.network.dto.TreinoResponseDto;

import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CatalogoApiDtoTest {

    private final Gson gson = new Gson();

    @Test
    public void deveDesserializarPaginaDeCatalogoComMetadadosEOrigem() {
        String json = "{"
                + "\"itens\":[{"
                + "\"externalId\":\"EIeI8Vf\","
                + "\"nome\":\"barbell bench press\","
                + "\"gifUrl\":\"https://static.exercisedb.dev/media/EIeI8Vf.gif\","
                + "\"bodyParts\":[\"chest\"],"
                + "\"equipments\":[\"barbell\"],"
                + "\"targetMuscles\":[\"pectorals\"],"
                + "\"secondaryMuscles\":[\"triceps\"],"
                + "\"instrucoes\":[\"Step:1 Deite no banco.\",\"Step:2 Empurre a barra.\"]"
                + "}],"
                + "\"total\":87,"
                + "\"hasNextPage\":true,"
                + "\"nextCursor\":\"3d7wHyd\","
                + "\"origem\":\"API\""
                + "}";

        CatalogoExercicioPageResponseDto page = gson.fromJson(json, CatalogoExercicioPageResponseDto.class);

        assertEquals(87, page.getTotal());
        assertTrue(page.isHasNextPage());
        assertEquals("3d7wHyd", page.getNextCursor());
        assertEquals("API", page.getOrigem());
        assertEquals(1, page.getItens().size());

        CatalogoExercicioResponseDto item = page.getItens().get(0);
        assertEquals("EIeI8Vf", item.getExternalId());
        assertEquals("barbell bench press", item.getNome());
        assertEquals("https://static.exercisedb.dev/media/EIeI8Vf.gif", item.getGifUrl());
        assertEquals(1, item.getBodyParts().size());
        assertEquals("chest", item.getBodyParts().get(0));
        assertEquals(2, item.getInstrucoes().size());
    }

    @Test
    public void deveRetornarListasVaziasQuandoCamposVieremNulos() {
        CatalogoExercicioPageResponseDto page = gson.fromJson("{}", CatalogoExercicioPageResponseDto.class);
        CatalogoExercicioResponseDto item = gson.fromJson("{}", CatalogoExercicioResponseDto.class);
        CatalogoFiltrosResponseDto filtros = gson.fromJson("{}", CatalogoFiltrosResponseDto.class);

        assertNotNull(page.getItens());
        assertTrue(page.getItens().isEmpty());
        assertTrue(item.getBodyParts().isEmpty());
        assertTrue(item.getEquipments().isEmpty());
        assertTrue(item.getTargetMuscles().isEmpty());
        assertTrue(item.getSecondaryMuscles().isEmpty());
        assertTrue(item.getInstrucoes().isEmpty());
        assertTrue(filtros.getBodyParts().isEmpty());
        assertTrue(filtros.getMuscles().isEmpty());
        assertTrue(filtros.getEquipments().isEmpty());
    }

    @Test
    public void deveDesserializarTreinoComExercicioImportadoECargaTextual() {
        String json = "{"
                + "\"id\":10,"
                + "\"nome\":\"Treino A\","
                + "\"objetivo\":\"Hipertrofia\","
                + "\"status\":\"ATIVO\","
                + "\"professorNome\":\"Ze Prof\","
                + "\"exercicios\":[{"
                + "\"id\":100,"
                + "\"nomeExercicio\":\"Cable Crossover\","
                + "\"series\":4,"
                + "\"repeticoes\":\"10-12\","
                + "\"carga\":\"20kg\","
                + "\"descansoSegundos\":75,"
                + "\"ordem\":1,"
                + "\"observacoes\":\"Controlar descida\","
                + "\"exercicioExternoId\":\"0CXGHya\","
                + "\"gifUrl\":\"https://static.exercisedb.dev/media/0CXGHya.gif\","
                + "\"instrucoes\":\"Step:1 Ajuste as polias.\""
                + "}]"
                + "}";

        TreinoResponseDto treino = gson.fromJson(json, TreinoResponseDto.class);
        assertEquals(Long.valueOf(10L), treino.getId());
        assertEquals(1, treino.getExercicios().size());

        ExercicioResponseDto ex = treino.getExercicios().get(0);
        assertEquals("20kg", ex.getCarga());
        assertEquals("0CXGHya", ex.getExercicioExternoId());
        assertEquals("https://static.exercisedb.dev/media/0CXGHya.gif", ex.getGifUrl());
        assertEquals("Step:1 Ajuste as polias.", ex.getInstrucoes());
    }

    @Test
    public void deveSerializarRequestsDeCriacaoEAtualizacaoComCamposExternos() {
        ExercicioRequestDto ex = new ExercicioRequestDto();
        ex.setNomeExercicio("barbell bench press");
        ex.setSeries(4);
        ex.setRepeticoes("8-10");
        ex.setCarga("60kg");
        ex.setDescansoSegundos(90);
        ex.setOrdem(1);
        ex.setExercicioExternoId("EIeI8Vf");
        ex.setGifUrl("https://static.exercisedb.dev/media/EIeI8Vf.gif");
        ex.setInstrucoes("Step:1 Deite no banco.");

        CriarTreinoRequestDto criar = new CriarTreinoRequestDto();
        criar.setNome("Treino Peito");
        criar.setExercicios(Collections.singletonList(ex));

        AtualizarTreinoRequestDto atualizar = new AtualizarTreinoRequestDto();
        atualizar.setNome("Treino Peito v2");
        atualizar.setStatus("ATIVO");
        atualizar.setExercicios(Collections.singletonList(ex));

        String jsonCriar = gson.toJson(criar);
        String jsonAtualizar = gson.toJson(atualizar);

        assertTrue(jsonCriar.contains("\"exercicioExternoId\":\"EIeI8Vf\""));
        assertTrue(jsonCriar.contains("\"gifUrl\":\"https://static.exercisedb.dev/media/EIeI8Vf.gif\""));
        assertTrue(jsonCriar.contains("\"carga\":\"60kg\""));
        assertTrue(jsonAtualizar.contains("\"status\":\"ATIVO\""));
        assertTrue(jsonAtualizar.contains("\"instrucoes\":\"Step:1 Deite no banco.\""));
    }
}
