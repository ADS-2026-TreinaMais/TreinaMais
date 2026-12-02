package pucgoedu.treinamais.view.catalogo;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.CatalogoExercicioPageResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoExercicioResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoFiltrosResponseDto;
import pucgoedu.treinamais.view.common.Evento;
import pucgoedu.treinamais.view.common.EstadoCarga;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Catálogo de exercícios: filtros, busca e paginação por cursor ("after").
 * Guarda todas as páginas já carregadas, então a lista sobrevive à rotação sem nova busca.
 */
public class CatalogoViewModel extends AndroidViewModel {

    public static final String OPCAO_TODOS = "Todos";
    private static final int LIMITE_PAGINA = 20;

    private final MutableLiveData<List<String>> opcoesBodyPart =
            new MutableLiveData<>(Collections.singletonList(OPCAO_TODOS));
    private final MutableLiveData<List<CatalogoExercicioResponseDto>> itens =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<EstadoCarga> estado =
            new MutableLiveData<>(EstadoCarga.carregando("Carregando exercícios..."));
    private final MutableLiveData<String> resumo = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> temMais = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> carregandoMais = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensagem = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> rolarParaTopo = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> sessaoExpirada = new MutableLiveData<>();

    private final Set<Call<?>> chamadas = new HashSet<>();
    private boolean iniciado;
    private boolean carregando;
    @Nullable
    private String proximoCursor;
    @Nullable
    private String ultimoNome;
    @Nullable
    private String ultimoBodyPart;
    @Nullable
    private String bodyPartSelecionado;

    public CatalogoViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<List<String>> getOpcoesBodyPart() { return opcoesBodyPart; }
    public LiveData<List<CatalogoExercicioResponseDto>> getItens() { return itens; }
    public LiveData<EstadoCarga> getEstado() { return estado; }
    /** "Exibindo N de M (origem)", ou null quando não há resultados. */
    public LiveData<String> getResumo() { return resumo; }
    public LiveData<Boolean> getTemMais() { return temMais; }
    public LiveData<Boolean> getCarregandoMais() { return carregandoMais; }
    public LiveData<Evento<String>> getMensagem() { return mensagem; }
    public LiveData<Evento<Boolean>> getRolarParaTopo() { return rolarParaTopo; }
    public LiveData<Evento<Boolean>> getSessaoExpirada() { return sessaoExpirada; }

    /** Parte do corpo escolhida no spinner (null = "Todos"); restaurada após a rotação. */
    @Nullable
    public String getBodyPartSelecionado() { return bodyPartSelecionado; }

    public void setBodyPartSelecionado(@Nullable String bodyPart) {
        bodyPartSelecionado = OPCAO_TODOS.equals(bodyPart) ? null : bodyPart;
    }

    /** Filtros + primeira página; chamadas seguintes (ex.: após rotação) não fazem nada. */
    public void iniciar() {
        if (iniciado) {
            return;
        }
        iniciado = true;
        carregarFiltros();
        buscar(null);
    }

    private void carregarFiltros() {
        Call<CatalogoFiltrosResponseDto> chamada = ApiClient.getInstance(getApplication())
                .getAuthApiService().obterFiltrosCatalogo();
        chamadas.add(chamada);
        chamada.enqueue(new Callback<CatalogoFiltrosResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<CatalogoFiltrosResponseDto> call,
                                   @NonNull Response<CatalogoFiltrosResponseDto> response) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<String> opcoes = new ArrayList<>();
                    opcoes.add(OPCAO_TODOS);
                    opcoes.addAll(response.body().getBodyParts());
                    opcoesBodyPart.setValue(opcoes);
                } else if (response.code() != 401) {
                    avisarFiltrosIndisponiveis();
                }
            }

            @Override
            public void onFailure(@NonNull Call<CatalogoFiltrosResponseDto> call, @NonNull Throwable t) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                avisarFiltrosIndisponiveis();
            }
        });
    }

    // Mantém apenas "Todos" no spinner, mas deixa claro por que não há outras opções.
    private void avisarFiltrosIndisponiveis() {
        mensagem.setValue(new Evento<>(
                "Filtros por parte do corpo indisponíveis no momento. A busca por nome continua funcionando."));
    }

    /** Nova busca: reinicia o cursor e substitui a lista. Usa a parte do corpo selecionada. */
    public void buscar(@Nullable String nome) {
        if (carregando) {
            return;
        }
        ultimoNome = nome;
        ultimoBodyPart = bodyPartSelecionado;
        proximoCursor = null;
        temMais.setValue(false);
        resumo.setValue(null);
        estado.setValue(EstadoCarga.carregando("Buscando exercícios..."));
        buscarPagina(null);
    }

    /** Próxima página da última busca. */
    public void carregarMais() {
        if (carregando || proximoCursor == null || proximoCursor.trim().isEmpty()) {
            return;
        }
        carregandoMais.setValue(true);
        buscarPagina(proximoCursor);
    }

    private void buscarPagina(@Nullable String cursor) {
        boolean paginaSeguinte = cursor != null;
        carregando = true;

        Call<CatalogoExercicioPageResponseDto> chamada = ApiClient.getInstance(getApplication())
                .getAuthApiService()
                .buscarCatalogoExercicios(ultimoNome, ultimoBodyPart, null, null, LIMITE_PAGINA, cursor, false);
        chamadas.add(chamada);
        chamada.enqueue(new Callback<CatalogoExercicioPageResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<CatalogoExercicioPageResponseDto> call,
                                   @NonNull Response<CatalogoExercicioPageResponseDto> response) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                carregando = false;
                carregandoMais.setValue(false);

                if (!response.isSuccessful() || response.body() == null) {
                    if (response.code() == 401) {
                        // O ApiClient já limpou a sessão; a tela só precisa ir para o login.
                        sessaoExpirada.setValue(new Evento<>(true));
                        return;
                    }
                    erro("Não foi possível carregar o catálogo (HTTP " + response.code() + ").", paginaSeguinte);
                    return;
                }
                receberPagina(response.body(), paginaSeguinte);
            }

            @Override
            public void onFailure(@NonNull Call<CatalogoExercicioPageResponseDto> call, @NonNull Throwable t) {
                chamadas.remove(call);
                if (call.isCanceled()) return;
                carregando = false;
                carregandoMais.setValue(false);
                erro("Erro de conexão ao consultar o catálogo.", paginaSeguinte);
            }
        });
    }

    private void receberPagina(@NonNull CatalogoExercicioPageResponseDto pagina, boolean paginaSeguinte) {
        List<CatalogoExercicioResponseDto> novos = pagina.getItens();
        String cursor = pagina.isHasNextPage() ? pagina.getNextCursor() : null;
        boolean haMais = cursor != null && !cursor.trim().isEmpty();

        // A API caiu no meio da paginação: o backend devolve página vazia com o mesmo cursor
        // para permitir tentar de novo, sem misturar itens do cache na lista atual.
        if (paginaSeguinte && (novos == null || novos.isEmpty())) {
            proximoCursor = cursor;
            temMais.setValue(haMais);
            mensagem.setValue(new Evento<>("Catálogo externo indisponível no momento. Tente novamente em instantes."));
            return;
        }

        List<CatalogoExercicioResponseDto> lista = paginaSeguinte
                ? acrescentarSemRepetir(itens.getValue(), novos)
                : (novos != null ? new ArrayList<>(novos) : new ArrayList<>());

        proximoCursor = cursor;
        if (!paginaSeguinte) {
            rolarParaTopo.setValue(new Evento<>(true));
        }
        itens.setValue(lista);
        temMais.setValue(haMais);

        if (lista.isEmpty()) {
            resumo.setValue(null);
            estado.setValue(EstadoCarga.vazio("Nenhum exercício encontrado para o filtro informado."));
        } else {
            String origem = pagina.getOrigem() != null ? pagina.getOrigem() : "API";
            resumo.setValue("Exibindo " + lista.size() + " de " + pagina.getTotal() + " (" + origem + ")");
            estado.setValue(EstadoCarga.sucesso());
        }
    }

    /** Ignora exercícios já exibidos (ex.: troca entre API e cache local no meio da paginação). */
    private static List<CatalogoExercicioResponseDto> acrescentarSemRepetir(
            @Nullable List<CatalogoExercicioResponseDto> atuais,
            @Nullable List<CatalogoExercicioResponseDto> novos) {
        List<CatalogoExercicioResponseDto> lista = atuais != null ? new ArrayList<>(atuais) : new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (CatalogoExercicioResponseDto item : lista) {
            if (item.getExternalId() != null) {
                ids.add(item.getExternalId());
            }
        }
        if (novos != null) {
            for (CatalogoExercicioResponseDto item : novos) {
                String id = item.getExternalId();
                if (id == null || ids.add(id)) {
                    lista.add(item);
                }
            }
        }
        return lista;
    }

    private void erro(@NonNull String texto, boolean paginaSeguinte) {
        if (paginaSeguinte) {
            mensagem.setValue(new Evento<>(texto));
        } else {
            temMais.setValue(false);
            resumo.setValue(null);
            estado.setValue(EstadoCarga.erro(texto));
        }
    }

    @Override
    protected void onCleared() {
        for (Call<?> chamada : chamadas) {
            chamada.cancel();
        }
        chamadas.clear();
    }
}
