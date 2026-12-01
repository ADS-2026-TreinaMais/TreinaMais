package pucgoedu.treinamais.view;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import pucgoedu.treinamais.databinding.ActivityCatalogoExerciciosBinding;
import pucgoedu.treinamais.databinding.DialogDetalheExercicioBinding;
import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.CatalogoExercicioPageResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoExercicioResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoFiltrosResponseDto;
import pucgoedu.treinamais.security.SessionManager;
import pucgoedu.treinamais.util.GifLoader;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CatalogoExerciciosActivity extends AppCompatActivity {

    public static final String EXTRA_MODO_SELECAO = "modo_selecao";
    public static final String RESULT_EXTERNAL_ID = "external_id";
    public static final String RESULT_NOME = "nome";
    public static final String RESULT_GIF_URL = "gif_url";
    public static final String RESULT_INSTRUCOES = "instrucoes";

    private static final int LIMITE_PAGINA = 20;
    private static final String OPCAO_TODOS = "Todos";

    private ActivityCatalogoExerciciosBinding B;
    private CatalogoExercicioAdapter adapter;
    private SessionManager sessionManager;

    private final List<String> opcoesBodyPart = new ArrayList<>();
    private String proximoCursor;
    private boolean carregando;
    private boolean modoSelecao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityCatalogoExerciciosBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        sessionManager = SessionManager.getInstance(this);
        if (!sessionManager.isLoggedIn()) {
            redirecionarParaLogin();
            return;
        }

        modoSelecao = getIntent().getBooleanExtra(EXTRA_MODO_SELECAO, false);

        configurarViews();
        configurarListeners();
        carregarFiltros();
        buscarExercicios(false);
    }

    private void configurarViews() {
        B.recyclerCatalogo.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CatalogoExercicioAdapter(this::exibirDetalhesExercicio);
        B.recyclerCatalogo.setAdapter(adapter);

        opcoesBodyPart.add(OPCAO_TODOS);
        atualizarSpinnerBodyPart();
    }

    private void configurarListeners() {
        B.btnVoltarCatalogo.setOnClickListener(v -> finish());
        B.btnBuscarCatalogo.setOnClickListener(v -> buscarExercicios(false));
        B.btnCarregarMaisCatalogo.setOnClickListener(v -> buscarExercicios(true));

        B.etBuscaNomeCatalogo.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                buscarExercicios(false);
                return true;
            }
            return false;
        });
    }

    private void carregarFiltros() {
        ApiClient.getInstance(this)
                .getAuthApiService()
                .obterFiltrosCatalogo()
                .enqueue(new Callback<CatalogoFiltrosResponseDto>() {
                    @Override
                    public void onResponse(
                            Call<CatalogoFiltrosResponseDto> call,
                            Response<CatalogoFiltrosResponseDto> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (response.isSuccessful() && response.body() != null) {
                            opcoesBodyPart.clear();
                            opcoesBodyPart.add(OPCAO_TODOS);
                            opcoesBodyPart.addAll(response.body().getBodyParts());
                            atualizarSpinnerBodyPart();
                        } else if (response.code() != 401) {
                            avisarFiltrosIndisponiveis();
                        }
                    }

                    @Override
                    public void onFailure(Call<CatalogoFiltrosResponseDto> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        avisarFiltrosIndisponiveis();
                    }
                });
    }

    // Mantém apenas "Todos" no spinner, mas deixa claro por que não há outras opções.
    private void avisarFiltrosIndisponiveis() {
        Toast.makeText(
                this,
                "Filtros por parte do corpo indisponíveis no momento. A busca por nome continua funcionando.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void atualizarSpinnerBodyPart() {
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                opcoesBodyPart
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        B.spBodyPartCatalogo.setAdapter(spinnerAdapter);
    }

    // Usa cursor (after) para paginação incremental; nova busca reinicia o cursor.
    private void buscarExercicios(boolean carregarProximaPagina) {
        if (carregando) {
            return;
        }
        if (carregarProximaPagina && (proximoCursor == null || proximoCursor.trim().isEmpty())) {
            return;
        }

        carregando = true;
        String nome = obterTextoBusca();
        String bodyPart = obterBodyPartSelecionado();
        String cursor = carregarProximaPagina ? proximoCursor : null;

        if (!carregarProximaPagina) {
            proximoCursor = null;
            B.tvResumoCatalogo.setVisibility(View.GONE);
            B.recyclerCatalogo.setVisibility(View.GONE);
            B.btnCarregarMaisCatalogo.setVisibility(View.GONE);
            B.tvEstadoCatalogo.setVisibility(View.VISIBLE);
            B.tvEstadoCatalogo.setText("Buscando exercícios...");
        } else {
            B.btnCarregarMaisCatalogo.setEnabled(false);
        }

        ApiClient.getInstance(this)
                .getAuthApiService()
                .buscarCatalogoExercicios(nome, bodyPart, null, null, LIMITE_PAGINA, cursor, false)
                .enqueue(new Callback<CatalogoExercicioPageResponseDto>() {
                    @Override
                    public void onResponse(
                            Call<CatalogoExercicioPageResponseDto> call,
                            Response<CatalogoExercicioPageResponseDto> response
                    ) {
                        carregando = false;
                        B.btnCarregarMaisCatalogo.setEnabled(true);

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (!response.isSuccessful() || response.body() == null) {
                            if (response.code() == 401) {
                                sessionManager.clearSession();
                                redirecionarParaLogin();
                                return;
                            }
                            exibirErroBusca("Não foi possível carregar o catálogo (HTTP " + response.code() + ").", carregarProximaPagina);
                            return;
                        }

                        CatalogoExercicioPageResponseDto pagina = response.body();
                        List<CatalogoExercicioResponseDto> itens = pagina.getItens();

                        // A API caiu no meio da paginação: o backend devolve página vazia com o mesmo cursor
                        // para permitir tentar de novo, sem misturar itens do cache na lista atual.
                        if (carregarProximaPagina && (itens == null || itens.isEmpty())) {
                            proximoCursor = pagina.isHasNextPage() ? pagina.getNextCursor() : null;
                            boolean podeTentarDeNovo = proximoCursor != null && !proximoCursor.trim().isEmpty();
                            B.btnCarregarMaisCatalogo.setVisibility(podeTentarDeNovo ? View.VISIBLE : View.GONE);
                            Toast.makeText(
                                    CatalogoExerciciosActivity.this,
                                    "Catálogo externo indisponível no momento. Tente novamente em instantes.",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        if (carregarProximaPagina) {
                            adapter.adicionarItens(itens);
                        } else {
                            adapter.setItens(itens);
                        }

                        proximoCursor = pagina.isHasNextPage() ? pagina.getNextCursor() : null;
                        boolean temMais = pagina.isHasNextPage() && proximoCursor != null && !proximoCursor.trim().isEmpty();
                        B.btnCarregarMaisCatalogo.setVisibility(temMais ? View.VISIBLE : View.GONE);

                        if (adapter.getItemCount() == 0) {
                            B.recyclerCatalogo.setVisibility(View.GONE);
                            B.tvResumoCatalogo.setVisibility(View.GONE);
                            B.tvEstadoCatalogo.setVisibility(View.VISIBLE);
                            B.tvEstadoCatalogo.setText("Nenhum exercício encontrado para o filtro informado.");
                        } else {
                            B.tvEstadoCatalogo.setVisibility(View.GONE);
                            B.recyclerCatalogo.setVisibility(View.VISIBLE);
                            String origem = pagina.getOrigem() != null ? pagina.getOrigem() : "API";
                            B.tvResumoCatalogo.setText(
                                    "Exibindo " + adapter.getItemCount() + " de " + pagina.getTotal() + " (" + origem + ")"
                            );
                            B.tvResumoCatalogo.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onFailure(Call<CatalogoExercicioPageResponseDto> call, Throwable t) {
                        carregando = false;
                        B.btnCarregarMaisCatalogo.setEnabled(true);

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        exibirErroBusca("Erro de conexão ao consultar o catálogo.", carregarProximaPagina);
                    }
                });
    }

    private void exibirErroBusca(String mensagem, boolean paginaSeguinte) {
        if (paginaSeguinte) {
            Toast.makeText(this, mensagem, Toast.LENGTH_SHORT).show();
        } else {
            B.recyclerCatalogo.setVisibility(View.GONE);
            B.btnCarregarMaisCatalogo.setVisibility(View.GONE);
            B.tvEstadoCatalogo.setVisibility(View.VISIBLE);
            B.tvEstadoCatalogo.setText(mensagem);
        }
    }

    private void exibirDetalhesExercicio(CatalogoExercicioResponseDto exercicio) {
        StringBuilder detalhes = new StringBuilder();

        adicionarSecao(detalhes, "Parte do corpo", exercicio.getBodyParts());
        adicionarSecao(detalhes, "Músculo alvo", exercicio.getTargetMuscles());
        adicionarSecao(detalhes, "Músculos secundários", exercicio.getSecondaryMuscles());
        adicionarSecao(detalhes, "Equipamentos", exercicio.getEquipments());

        List<String> instrucoes = exercicio.getInstrucoes();
        if (!instrucoes.isEmpty()) {
            if (detalhes.length() > 0) {
                detalhes.append("\n");
            }
            detalhes.append("Instruções:\n");
            for (String passo : instrucoes) {
                detalhes.append("• ").append(passo).append("\n");
            }
        }

        if (detalhes.length() == 0) {
            detalhes.append("Sem detalhes adicionais disponíveis.");
        }

        DialogDetalheExercicioBinding dialogBinding = DialogDetalheExercicioBinding.inflate(getLayoutInflater());
        dialogBinding.tvDetalhesExercicioDialog.setText(detalhes.toString().trim());

        String gifUrl = exercicio.getGifUrl();
        if (gifUrl != null && !gifUrl.trim().isEmpty()) {
            dialogBinding.containerGifExercicio.setVisibility(View.VISIBLE);
            GifLoader.carregar(
                    gifUrl,
                    dialogBinding.ivGifExercicio,
                    dialogBinding.pbGifExercicio,
                    dialogBinding.tvErroGifExercicio
            );
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(exercicio.getNome() != null ? exercicio.getNome() : "Exercício")
                .setView(dialogBinding.getRoot());

        if (modoSelecao) {
            builder.setPositiveButton("Importar", (d, w) -> retornarExercicioSelecionado(exercicio))
                    .setNegativeButton("Cancelar", null);
        } else {
            builder.setPositiveButton("Fechar", null);
        }

        builder.show();
    }

    private void retornarExercicioSelecionado(CatalogoExercicioResponseDto exercicio) {
        Intent data = new Intent();
        data.putExtra(RESULT_EXTERNAL_ID, exercicio.getExternalId());
        data.putExtra(RESULT_NOME, exercicio.getNome());
        data.putExtra(RESULT_GIF_URL, exercicio.getGifUrl());
        data.putExtra(RESULT_INSTRUCOES, TextUtils.join("\n", exercicio.getInstrucoes()));
        setResult(RESULT_OK, data);
        finish();
    }

    private void adicionarSecao(StringBuilder sb, String titulo, List<String> valores) {
        if (valores != null && !valores.isEmpty()) {
            sb.append(titulo).append(": ").append(TextUtils.join(", ", valores)).append("\n");
        }
    }

    private String obterTextoBusca() {
        CharSequence texto = B.etBuscaNomeCatalogo.getText();
        if (texto == null) {
            return null;
        }
        String limpo = texto.toString().trim();
        return limpo.isEmpty() ? null : limpo;
    }

    private String obterBodyPartSelecionado() {
        Object selecionado = B.spBodyPartCatalogo.getSelectedItem();
        if (selecionado == null) {
            return null;
        }
        String valor = selecionado.toString();
        return OPCAO_TODOS.equals(valor) ? null : valor;
    }

    private void redirecionarParaLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
