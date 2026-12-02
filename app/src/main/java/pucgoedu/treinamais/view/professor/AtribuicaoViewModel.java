package pucgoedu.treinamais.view.professor;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.AlunoResponseDto;
import pucgoedu.treinamais.view.common.EstadoCarga;

import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Tela de atribuições: os treinos do professor (herdados) + a lista dos seus alunos. */
public class AtribuicaoViewModel extends TreinosViewModel {

    private static final String TAG = "AtribuicaoVM";

    private final MutableLiveData<List<AlunoResponseDto>> alunos = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<EstadoCarga> estadoAlunos =
            new MutableLiveData<>(EstadoCarga.carregando("Carregando alunos..."));
    private boolean alunosIniciados;

    public AtribuicaoViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<List<AlunoResponseDto>> getAlunos() {
        return alunos;
    }

    public LiveData<EstadoCarga> getEstadoAlunos() {
        return estadoAlunos;
    }

    /** Carrega treinos e alunos uma única vez (a lista de alunos não muda ao atribuir). */
    public void iniciar() {
        iniciarTreinos();
        if (alunosIniciados) {
            return;
        }
        alunosIniciados = true;

        Call<List<AlunoResponseDto>> chamada = ApiClient.getInstance(getApplication())
                .getAuthApiService().getAlunos();
        registrar(chamada);
        chamada.enqueue(new Callback<List<AlunoResponseDto>>() {
            @Override
            public void onResponse(@NonNull Call<List<AlunoResponseDto>> call,
                                   @NonNull Response<List<AlunoResponseDto>> response) {
                concluir(call);
                if (call.isCanceled()) return;
                if (response.isSuccessful() && response.body() != null) {
                    alunos.setValue(response.body());
                    estadoAlunos.setValue(response.body().isEmpty()
                            ? EstadoCarga.vazio("Nenhum aluno foi encontrado.")
                            : EstadoCarga.sucesso());
                } else {
                    Log.e(TAG, "Falha ao carregar alunos: HTTP " + response.code());
                    estadoAlunos.setValue(EstadoCarga.erro(
                            "Não foi possível carregar os alunos. Código: " + response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<AlunoResponseDto>> call, @NonNull Throwable t) {
                concluir(call);
                if (call.isCanceled()) return;
                Log.e(TAG, "Erro de rede ao carregar alunos", t);
                estadoAlunos.setValue(EstadoCarga.erro("Erro de conexão ao carregar alunos."));
            }
        });
    }
}
