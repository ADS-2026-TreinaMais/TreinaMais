package com.pucgo.edu.treinamais.view;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.Gson;
import com.pucgo.edu.treinamais.databinding.ActivityHistoricoProgressoBinding;
import com.pucgo.edu.treinamais.network.ApiClient;
import com.pucgo.edu.treinamais.network.dto.RegistroProgressoResponseDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Histórico de progresso do aluno (GET /api/progresso/me), do mais recente ao mais antigo.
 * As fotos não são baixadas aqui: só no detalhe, ao tocar em um registro.
 */
public class HistoricoProgressoActivity extends AppCompatActivity {

    private static final String TAG = "HistoricoProgresso";

    private ActivityHistoricoProgressoBinding B;
    private RegistrosProgressoAdapter adapter;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityHistoricoProgressoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        adapter = new RegistrosProgressoAdapter(this::abrirDetalhe);
        B.recyclerRegistros.setLayoutManager(new LinearLayoutManager(this));
        B.recyclerRegistros.setAdapter(adapter);

        B.btnVoltarHistorico.setOnClickListener(v -> finish());
        B.btnTentarNovamenteHistorico.setOnClickListener(v -> carregarRegistros());

        carregarRegistros();
    }

    private void carregarRegistros() {
        mostrarCarregando();
        ApiClient.getInstance(this).getAuthApiService().listarMeusRegistrosProgresso()
                .enqueue(new Callback<List<RegistroProgressoResponseDto>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<RegistroProgressoResponseDto>> call,
                                           @NonNull Response<List<RegistroProgressoResponseDto>> response) {
                        if (isDestroyed()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            List<RegistroProgressoResponseDto> registros = response.body();
                            if (registros.isEmpty()) {
                                mostrarMensagem("Nenhum registro de progresso ainda.\n"
                                        + "Use o botão de progresso no painel para criar o primeiro.", false);
                            } else {
                                adapter.setRegistros(registros);
                                B.progressHistorico.setVisibility(View.GONE);
                                B.painelMensagemHistorico.setVisibility(View.GONE);
                                B.recyclerRegistros.setVisibility(View.VISIBLE);
                            }
                        } else {
                            Log.e(TAG, "Falha ao consultar /api/progresso/me: HTTP " + response.code());
                            mostrarMensagem("Não foi possível carregar o histórico (código "
                                    + response.code() + ").", true);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<RegistroProgressoResponseDto>> call, @NonNull Throwable t) {
                        if (isDestroyed()) return;
                        Log.e(TAG, "Erro de rede ao consultar /api/progresso/me: " + t.getMessage(), t);
                        mostrarMensagem("Erro de rede ao carregar o histórico.", true);
                    }
                });
    }

    private void abrirDetalhe(@NonNull RegistroProgressoResponseDto registro) {
        Intent intent = new Intent(this, DetalheProgressoActivity.class);
        intent.putExtra(DetalheProgressoActivity.EXTRA_REGISTRO_JSON, gson.toJson(registro));
        startActivity(intent);
    }

    private void mostrarCarregando() {
        B.progressHistorico.setVisibility(View.VISIBLE);
        B.painelMensagemHistorico.setVisibility(View.GONE);
        B.recyclerRegistros.setVisibility(View.GONE);
    }

    private void mostrarMensagem(String mensagem, boolean podeTentarNovamente) {
        B.progressHistorico.setVisibility(View.GONE);
        B.recyclerRegistros.setVisibility(View.GONE);
        B.tvMensagemHistorico.setText(mensagem);
        B.btnTentarNovamenteHistorico.setVisibility(podeTentarNovamente ? View.VISIBLE : View.GONE);
        B.painelMensagemHistorico.setVisibility(View.VISIBLE);
    }
}
