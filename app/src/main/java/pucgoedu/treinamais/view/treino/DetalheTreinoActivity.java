package pucgoedu.treinamais.view.treino;

import pucgoedu.treinamais.view.common.MainActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import pucgoedu.treinamais.databinding.ActivityDetalheTreinoBinding;
import pucgoedu.treinamais.databinding.DialogDetalheExercicioBinding;
import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.ExercicioResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;
import pucgoedu.treinamais.security.SessionManager;
import pucgoedu.treinamais.util.GifLoader;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetalheTreinoActivity extends AppCompatActivity {

    public static final String EXTRA_TREINO_ID = "treino_id";

    private ActivityDetalheTreinoBinding B;
    private ExercicioDetalheAdapter adapter;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityDetalheTreinoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        sessionManager = SessionManager.getInstance(this);
        if (!sessionManager.isLoggedIn()) {
            redirecionarParaLogin();
            return;
        }

        B.btnVoltarDetalheTreino.setOnClickListener(v -> finish());

        B.recyclerExerciciosDetalhe.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ExercicioDetalheAdapter(this::exibirDetalhesExercicio);
        B.recyclerExerciciosDetalhe.setAdapter(adapter);

        long treinoId = getIntent().getLongExtra(EXTRA_TREINO_ID, -1L);
        if (treinoId <= 0) {
            B.tvEstadoDetalheTreino.setText("Treino inválido.");
            return;
        }

        carregarTreino(treinoId);
    }

    private void carregarTreino(long treinoId) {
        B.tvEstadoDetalheTreino.setVisibility(View.VISIBLE);
        B.tvEstadoDetalheTreino.setText("Carregando treino...");
        B.recyclerExerciciosDetalhe.setVisibility(View.GONE);

        ApiClient.getInstance(this)
                .getAuthApiService()
                .getTreinoPorId(treinoId)
                .enqueue(new Callback<TreinoResponseDto>() {
                    @Override
                    public void onResponse(
                            Call<TreinoResponseDto> call,
                            Response<TreinoResponseDto> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (!response.isSuccessful() || response.body() == null) {
                            if (response.code() == 401) {
                                sessionManager.clearSession();
                                redirecionarParaLogin();
                                return;
                            }
                            B.tvEstadoDetalheTreino.setText("Não foi possível carregar o treino (HTTP " + response.code() + ").");
                            return;
                        }

                        exibirTreino(response.body());
                    }

                    @Override
                    public void onFailure(Call<TreinoResponseDto> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        B.tvEstadoDetalheTreino.setText("Erro de conexão ao carregar o treino.");
                    }
                });
    }

    private void exibirTreino(TreinoResponseDto treino) {
        B.tvNomeDetalheTreino.setText(treino.getNome() != null ? treino.getNome() : "Treino");

        StringBuilder info = new StringBuilder();
        if (temTexto(treino.getObjetivo())) {
            info.append("Objetivo: ").append(treino.getObjetivo().trim());
        }
        if (temTexto(treino.getProfessorNome())) {
            if (info.length() > 0) info.append(" • ");
            info.append("Prof: ").append(treino.getProfessorNome().trim());
        }
        B.tvInfoDetalheTreino.setText(info.toString());

        if (temTexto(treino.getDescricao())) {
            B.tvDescricaoDetalheTreino.setText(treino.getDescricao().trim());
            B.tvDescricaoDetalheTreino.setVisibility(View.VISIBLE);
        } else {
            B.tvDescricaoDetalheTreino.setVisibility(View.GONE);
        }

        List<ExercicioResponseDto> exercicios = treino.getExercicios();
        if (exercicios == null || exercicios.isEmpty()) {
            B.tvEstadoDetalheTreino.setText("Este treino não possui exercícios cadastrados.");
            B.tvEstadoDetalheTreino.setVisibility(View.VISIBLE);
            B.recyclerExerciciosDetalhe.setVisibility(View.GONE);
        } else {
            adapter.setExercicios(exercicios);
            B.tvEstadoDetalheTreino.setVisibility(View.GONE);
            B.recyclerExerciciosDetalhe.setVisibility(View.VISIBLE);
        }
    }

    private void exibirDetalhesExercicio(ExercicioResponseDto ex) {
        StringBuilder texto = new StringBuilder();

        if (ex.getSeries() != null && temTexto(ex.getRepeticoes())) {
            texto.append("Execução: ").append(ex.getSeries()).append("x ").append(ex.getRepeticoes().trim()).append("\n");
        }
        if (temTexto(ex.getCarga())) {
            texto.append("Carga: ").append(ex.getCarga().trim()).append("\n");
        }
        if (ex.getDescansoSegundos() != null) {
            texto.append("Descanso: ").append(ex.getDescansoSegundos()).append("s\n");
        }
        if (temTexto(ex.getObservacoes())) {
            texto.append("Observações: ").append(ex.getObservacoes().trim()).append("\n");
        }

        if (temTexto(ex.getInstrucoes())) {
            if (texto.length() > 0) {
                texto.append("\n");
            }
            texto.append("Instruções:\n");
            String[] linhas = ex.getInstrucoes().split("\n");
            for (String linha : linhas) {
                String limpa = linha.trim();
                if (!limpa.isEmpty()) {
                    texto.append("• ").append(limpa).append("\n");
                }
            }
        }

        if (texto.length() == 0) {
            texto.append("Sem instruções cadastradas para este exercício.");
        }

        DialogDetalheExercicioBinding dialogBinding = DialogDetalheExercicioBinding.inflate(getLayoutInflater());
        dialogBinding.tvDetalhesExercicioDialog.setText(texto.toString().trim());

        if (temTexto(ex.getGifUrl())) {
            dialogBinding.containerGifExercicio.setVisibility(View.VISIBLE);
            GifLoader.carregar(
                    ex.getGifUrl(),
                    dialogBinding.ivGifExercicio,
                    dialogBinding.pbGifExercicio,
                    dialogBinding.tvErroGifExercicio
            );
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(ex.getNomeExercicio() != null ? ex.getNomeExercicio() : "Exercício")
                .setView(dialogBinding.getRoot())
                .setPositiveButton("Fechar", null)
                .show();
    }

    private boolean temTexto(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }

    private void redirecionarParaLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
