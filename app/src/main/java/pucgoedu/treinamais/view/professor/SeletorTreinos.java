package pucgoedu.treinamais.view.professor;

import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import pucgoedu.treinamais.network.dto.TreinoResponseDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Liga um Spinner à lista de treinos de um {@link TreinosViewModel}: exibe os treinos,
 * marca o selecionado e repassa a escolha do usuário. Usado pela tela de atribuições e
 * pela aba TREINOS do detalhe do aluno.
 */
final class SeletorTreinos {

    interface Rotulo {
        String de(@NonNull TreinoResponseDto treino);
    }

    interface AoSelecionar {
        void treino(@NonNull Long treinoId);
    }

    private final Spinner spinner;
    private final Rotulo rotulo;
    private final List<TreinoResponseDto> exibidos = new ArrayList<>();

    SeletorTreinos(@NonNull Spinner spinner, @NonNull Rotulo rotulo, @NonNull AoSelecionar aoSelecionar) {
        this.spinner = spinner;
        this.rotulo = rotulo;
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < exibidos.size()) {
                    aoSelecionar.treino(exibidos.get(position).getId());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /** Recria as opções (os rótulos podem depender dos alunos atribuídos) e marca o selecionado. */
    void exibir(@Nullable List<TreinoResponseDto> treinos, @Nullable Long selecionadoId) {
        exibidos.clear();
        if (treinos != null) {
            exibidos.addAll(treinos);
        }

        int indice = 0;
        List<String> rotulos = new ArrayList<>();
        for (int i = 0; i < exibidos.size(); i++) {
            TreinoResponseDto treino = exibidos.get(i);
            rotulos.add(rotulo.de(treino));
            if (selecionadoId != null && selecionadoId.equals(treino.getId())) {
                indice = i;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                spinner.getContext(), android.R.layout.simple_spinner_item, rotulos);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        if (!exibidos.isEmpty()) {
            spinner.setSelection(indice, false);
        }
    }
}
