package pucgoedu.treinamais.view.professor;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.MessageResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;
import pucgoedu.treinamais.view.common.Evento;
import pucgoedu.treinamais.view.common.EstadoCarga;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Treinos do professor logado + atribuição/remoção de um treino a um aluno.
 * Usado pela tela de atribuições (um treino → vários alunos, via {@link AtribuicaoViewModel})
 * e pela aba TREINOS do detalhe do aluno (vários treinos → um aluno).
 * O treino selecionado sobrevive à rotação.
 */
public class TreinosViewModel extends AndroidViewModel {

    private static final String TAG = "TreinosVM";

    private final MutableLiveData<List<TreinoResponseDto>> treinos = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Long> treinoSelecionadoId = new MutableLiveData<>(null);
    private final MutableLiveData<EstadoCarga> estadoTreinos =
            new MutableLiveData<>(EstadoCarga.carregando("Carregando treinos..."));
    private final MutableLiveData<Boolean> operacaoEmAndamento = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensagem = new MutableLiveData<>();

    private final Set<Call<?>> chamadas = new HashSet<>();
    private boolean treinosIniciados;

    public TreinosViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<List<TreinoResponseDto>> getTreinos() {
        return treinos;
    }

    public LiveData<Long> getTreinoSelecionadoId() {
        return treinoSelecionadoId;
    }

    public LiveData<EstadoCarga> getEstadoTreinos() {
        return estadoTreinos;
    }

    public LiveData<Boolean> getOperacaoEmAndamento() {
        return operacaoEmAndamento;
    }

    /** Mensagens de uso único (toasts). */
    public LiveData<Evento<String>> getMensagem() {
        return mensagem;
    }

    /** O treino selecionado, já com os alunosIds da última carga. */
    @Nullable
    public TreinoResponseDto getTreinoSelecionado() {
        Long id = treinoSelecionadoId.getValue();
        List<TreinoResponseDto> lista = treinos.getValue();
        if (id == null || lista == null) {
            return null;
        }
        for (TreinoResponseDto treino : lista) {
            if (id.equals(treino.getId())) {
                return treino;
            }
        }
        return null;
    }

    public static boolean isAtribuido(@NonNull TreinoResponseDto treino, long alunoId) {
        List<Long> ids = treino.getAlunosIds();
        return ids != null && ids.contains(alunoId);
    }

    /** Primeira carga dos treinos; chamadas seguintes (ex.: após rotação) não fazem nada. */
    public void iniciarTreinos() {
        if (treinosIniciados) {
            return;
        }
        treinosIniciados = true;
        carregarTreinos();
    }

    public void selecionarTreino(@Nullable Long treinoId) {
        if (!Objects.equals(treinoSelecionadoId.getValue(), treinoId)) {
            treinoSelecionadoId.setValue(treinoId);
        }
    }

    /** Recarrega os treinos mantendo o selecionado (ou o primeiro, se ele não existir mais). */
    protected void carregarTreinos() {
        List<TreinoResponseDto> atuais = treinos.getValue();
        if (atuais == null || atuais.isEmpty()) {
            estadoTreinos.setValue(EstadoCarga.carregando("Carregando treinos..."));
        }

        Call<List<TreinoResponseDto>> chamada = ApiClient.getInstance(getApplication())
                .getAuthApiService().getTreinos();
        chamadas.add(chamada);
        chamada.enqueue(new Callback<List<TreinoResponseDto>>() {
            @Override
            public void onResponse(@NonNull Call<List<TreinoResponseDto>> call,
                                   @NonNull Response<List<TreinoResponseDto>> response) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "Falha ao carregar treinos: HTTP " + response.code());
                    estadoTreinos.setValue(EstadoCarga.erro(
                            "Não foi possível carregar seus treinos. Código: " + response.code()));
                    return;
                }

                List<TreinoResponseDto> lista = new ArrayList<>(response.body());
                treinos.setValue(lista);
                if (lista.isEmpty()) {
                    selecionarTreino(null);
                    estadoTreinos.setValue(EstadoCarga.vazio(
                            "Você ainda não possui treinos cadastrados. Cadastre um treino para começar a atribuir alunos."));
                    return;
                }

                Long manter = treinoSelecionadoId.getValue();
                Long escolhido = lista.get(0).getId();
                for (TreinoResponseDto treino : lista) {
                    if (manter != null && manter.equals(treino.getId())) {
                        escolhido = manter;
                        break;
                    }
                }
                // Republica mesmo se o id não mudou: os alunosIds do treino podem ter mudado.
                treinoSelecionadoId.setValue(escolhido);
                estadoTreinos.setValue(EstadoCarga.sucesso());
            }

            @Override
            public void onFailure(@NonNull Call<List<TreinoResponseDto>> call, @NonNull Throwable t) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                Log.e(TAG, "Erro de rede ao carregar treinos", t);
                estadoTreinos.setValue(EstadoCarga.erro("Erro de conexão ao carregar treinos."));
            }
        });
    }

    /**
     * Atribui o treino selecionado ao aluno, ou o remove se já estiver atribuído;
     * depois recarrega os treinos para refletir a mudança.
     */
    public void alternarAtribuicao(long alunoId) {
        TreinoResponseDto treino = getTreinoSelecionado();
        if (treino == null || Boolean.TRUE.equals(operacaoEmAndamento.getValue())) {
            return;
        }
        boolean atribuido = isAtribuido(treino, alunoId);
        operacaoEmAndamento.setValue(true);

        ApiClient api = ApiClient.getInstance(getApplication());
        Call<MessageResponseDto> chamada = atribuido
                ? api.getAuthApiService().desassociarAlunoDoTreino(treino.getId(), alunoId)
                : api.getAuthApiService().associarAlunoAoTreino(treino.getId(), alunoId);
        chamadas.add(chamada);
        chamada.enqueue(new Callback<MessageResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<MessageResponseDto> call,
                                   @NonNull Response<MessageResponseDto> response) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                operacaoEmAndamento.setValue(false);
                if (response.isSuccessful()) {
                    mensagem.setValue(new Evento<>(atribuido
                            ? "Treino removido do aluno."
                            : "Treino atribuído ao aluno."));
                    carregarTreinos();
                } else {
                    mensagem.setValue(new Evento<>(
                            "Não foi possível realizar a operação. Código: " + response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<MessageResponseDto> call, @NonNull Throwable t) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                operacaoEmAndamento.setValue(false);
                mensagem.setValue(new Evento<>("Erro de conexão ao realizar a operação."));
            }
        });
    }

    /** Para subclasses registrarem suas chamadas e terem o cancelamento em onCleared(). */
    protected void registrar(@NonNull Call<?> chamada) {
        chamadas.add(chamada);
    }

    protected void concluir(@NonNull Call<?> chamada) {
        chamadas.remove(chamada);
    }

    @Override
    protected void onCleared() {
        for (Call<?> chamada : chamadas) {
            chamada.cancel();
        }
        chamadas.clear();
    }
}
