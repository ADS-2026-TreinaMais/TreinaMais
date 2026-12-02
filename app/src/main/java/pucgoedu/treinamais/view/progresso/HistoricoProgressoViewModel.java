package pucgoedu.treinamais.view.progresso;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.RegistroProgressoResponseDto;
import pucgoedu.treinamais.view.common.EstadoCarga;

import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Histórico de progresso, do mais recente ao mais antigo (sem os bytes das fotos).
 * - alunoId null: registros do próprio aluno logado (GET /api/progresso/me);
 * - alunoId informado: registros de um aluno do professor logado, somente leitura
 *   (GET /api/progresso/alunos/{id}).
 * Sobrevive à rotação: os dados só são buscados de novo em {@link #recarregar()}.
 */
public class HistoricoProgressoViewModel extends AndroidViewModel {

    private static final String TAG = "HistoricoProgressoVM";

    private final MutableLiveData<List<RegistroProgressoResponseDto>> registros =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<EstadoCarga> estado = new MutableLiveData<>(EstadoCarga.carregando(null));

    private boolean iniciado;
    @Nullable
    private Long alunoId;
    private String mensagemVazio = "Nenhum registro de progresso ainda.";
    @Nullable
    private Call<List<RegistroProgressoResponseDto>> chamada;

    public HistoricoProgressoViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<List<RegistroProgressoResponseDto>> getRegistros() {
        return registros;
    }

    public LiveData<EstadoCarga> getEstado() {
        return estado;
    }

    /** Primeira carga; chamadas seguintes (ex.: após rotação) não fazem nada. */
    public void carregar(@Nullable Long alunoId, @NonNull String mensagemVazio) {
        if (iniciado) {
            return;
        }
        iniciado = true;
        this.alunoId = alunoId;
        this.mensagemVazio = mensagemVazio;
        buscar();
    }

    public void recarregar() {
        buscar();
    }

    private void buscar() {
        if (chamada != null) {
            chamada.cancel();
        }
        estado.setValue(EstadoCarga.carregando(null));

        ApiClient api = ApiClient.getInstance(getApplication());
        chamada = alunoId == null
                ? api.getAuthApiService().listarMeusRegistrosProgresso()
                : api.getAuthApiService().listarRegistrosProgressoDoAluno(alunoId);

        chamada.enqueue(new Callback<List<RegistroProgressoResponseDto>>() {
            @Override
            public void onResponse(@NonNull Call<List<RegistroProgressoResponseDto>> call,
                                   @NonNull Response<List<RegistroProgressoResponseDto>> response) {
                if (call.isCanceled()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<RegistroProgressoResponseDto> lista = response.body();
                    registros.setValue(lista);
                    estado.setValue(lista.isEmpty() ? EstadoCarga.vazio(mensagemVazio) : EstadoCarga.sucesso());
                } else {
                    Log.e(TAG, "Falha ao carregar o histórico (aluno " + alunoId + "): HTTP " + response.code());
                    estado.setValue(EstadoCarga.erro(
                            "Não foi possível carregar o histórico (código " + response.code() + ")."));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<RegistroProgressoResponseDto>> call, @NonNull Throwable t) {
                if (call.isCanceled()) return;
                Log.e(TAG, "Erro de rede ao carregar o histórico (aluno " + alunoId + ")", t);
                estado.setValue(EstadoCarga.erro("Erro de rede ao carregar o histórico."));
            }
        });
    }

    @Override
    protected void onCleared() {
        if (chamada != null) {
            chamada.cancel();
        }
    }
}
