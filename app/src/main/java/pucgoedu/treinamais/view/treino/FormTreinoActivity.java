package pucgoedu.treinamais.view.treino;

import pucgoedu.treinamais.view.catalogo.CatalogoExerciciosActivity;
import pucgoedu.treinamais.view.common.MainActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import pucgoedu.treinamais.databinding.ActivityFormTreinoBinding;
import pucgoedu.treinamais.databinding.DialogExercicioFormBinding;
import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.AtualizarTreinoRequestDto;
import pucgoedu.treinamais.network.dto.CriarTreinoRequestDto;
import pucgoedu.treinamais.network.dto.ExercicioRequestDto;
import pucgoedu.treinamais.network.dto.ExercicioResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;
import pucgoedu.treinamais.security.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FormTreinoActivity extends AppCompatActivity {

    private static final String OPCAO_NOVO_TREINO = "+ Novo treino";

    private ActivityFormTreinoBinding B;
    private SessionManager sessionManager;
    private ExercicioFormAdapter exercicioAdapter;

    private final List<TreinoResponseDto> treinosExistentes = new ArrayList<>();
    private final List<ExercicioRequestDto> exercicios = new ArrayList<>();
    private TreinoResponseDto treinoEmEdicao;

    // Recebe o exercício escolhido no catálogo e abre o diálogo para definir séries/carga.
    private final ActivityResultLauncher<Intent> catalogoLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }
                Intent data = result.getData();
                ExercicioRequestDto importado = new ExercicioRequestDto();
                importado.setExercicioExternoId(data.getStringExtra(CatalogoExerciciosActivity.RESULT_EXTERNAL_ID));
                importado.setNomeExercicio(data.getStringExtra(CatalogoExerciciosActivity.RESULT_NOME));
                importado.setGifUrl(data.getStringExtra(CatalogoExerciciosActivity.RESULT_GIF_URL));
                importado.setInstrucoes(data.getStringExtra(CatalogoExerciciosActivity.RESULT_INSTRUCOES));
                importado.setSeries(3);
                importado.setRepeticoes("10-12");
                importado.setDescansoSegundos(60);

                abrirDialogoExercicio(importado, -1);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityFormTreinoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        sessionManager = SessionManager.getInstance(this);
        if (!sessionManager.isLoggedIn()) {
            redirecionarParaLogin();
            return;
        }

        configurarViews();
        configurarListeners();
        carregarTreinosExistentes();
    }

    private void configurarViews() {
        B.recyclerExerciciosForm.setLayoutManager(new LinearLayoutManager(this));
        exercicioAdapter = new ExercicioFormAdapter(exercicios, new ExercicioFormAdapter.Listener() {
            @Override
            public void onEditar(int position) {
                abrirDialogoExercicio(exercicios.get(position), position);
            }

            @Override
            public void onRemover(int position) {
                exercicios.remove(position);
                atualizarListaExercicios();
            }
        });
        B.recyclerExerciciosForm.setAdapter(exercicioAdapter);
        atualizarSpinnerTreinos();
        atualizarListaExercicios();
    }

    private void configurarListeners() {
        B.btnVoltarFormTreino.setOnClickListener(v -> finish());

        B.btnImportarCatalogoForm.setOnClickListener(v -> {
            Intent intent = new Intent(this, CatalogoExerciciosActivity.class);
            intent.putExtra(CatalogoExerciciosActivity.EXTRA_MODO_SELECAO, true);
            catalogoLauncher.launch(intent);
        });

        B.btnAdicionarManualForm.setOnClickListener(v -> {
            ExercicioRequestDto novo = new ExercicioRequestDto();
            novo.setSeries(3);
            novo.setRepeticoes("10-12");
            novo.setDescansoSegundos(60);
            abrirDialogoExercicio(novo, -1);
        });

        B.btnSalvarTreinoForm.setOnClickListener(v -> salvarTreino());

        B.spTreinoEdicao.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    limparFormulario();
                } else if (position - 1 < treinosExistentes.size()) {
                    preencherFormulario(treinosExistentes.get(position - 1));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                limparFormulario();
            }
        });
    }

    private void carregarTreinosExistentes() {
        ApiClient.getInstance(this)
                .getAuthApiService()
                .getTreinos()
                .enqueue(new Callback<List<TreinoResponseDto>>() {
                    @Override
                    public void onResponse(
                            Call<List<TreinoResponseDto>> call,
                            Response<List<TreinoResponseDto>> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (response.isSuccessful() && response.body() != null) {
                            treinosExistentes.clear();
                            treinosExistentes.addAll(response.body());
                            atualizarSpinnerTreinos();
                        } else if (response.code() == 401) {
                            sessionManager.clearSession();
                            redirecionarParaLogin();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<TreinoResponseDto>> call, Throwable t) {
                        // Permite seguir criando um novo treino mesmo se a listagem falhar.
                    }
                });
    }

    private void atualizarSpinnerTreinos() {
        List<String> opcoes = new ArrayList<>();
        opcoes.add(OPCAO_NOVO_TREINO);
        for (TreinoResponseDto t : treinosExistentes) {
            opcoes.add(t.getNome() != null ? t.getNome() : "Treino #" + t.getId());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                opcoes
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        B.spTreinoEdicao.setAdapter(adapter);
    }

    private void limparFormulario() {
        treinoEmEdicao = null;
        B.etNomeTreinoForm.setText("");
        B.etObjetivoTreinoForm.setText("");
        B.etDescricaoTreinoForm.setText("");
        exercicios.clear();
        atualizarListaExercicios();
        B.btnSalvarTreinoForm.setText("SALVAR TREINO");
    }

    private void preencherFormulario(TreinoResponseDto treino) {
        treinoEmEdicao = treino;
        B.etNomeTreinoForm.setText(treino.getNome() != null ? treino.getNome() : "");
        B.etObjetivoTreinoForm.setText(treino.getObjetivo() != null ? treino.getObjetivo() : "");
        B.etDescricaoTreinoForm.setText(treino.getDescricao() != null ? treino.getDescricao() : "");

        exercicios.clear();
        if (treino.getExercicios() != null) {
            for (ExercicioResponseDto ex : treino.getExercicios()) {
                ExercicioRequestDto req = new ExercicioRequestDto();
                req.setNomeExercicio(ex.getNomeExercicio());
                req.setSeries(ex.getSeries());
                req.setRepeticoes(ex.getRepeticoes());
                req.setCarga(ex.getCarga());
                req.setDescansoSegundos(ex.getDescansoSegundos());
                req.setOrdem(ex.getOrdem());
                req.setObservacoes(ex.getObservacoes());
                req.setExercicioExternoId(ex.getExercicioExternoId());
                req.setGifUrl(ex.getGifUrl());
                req.setInstrucoes(ex.getInstrucoes());
                exercicios.add(req);
            }
        }
        atualizarListaExercicios();
        B.btnSalvarTreinoForm.setText("ATUALIZAR TREINO");
    }

    private void abrirDialogoExercicio(ExercicioRequestDto base, int indiceEdicao) {
        DialogExercicioFormBinding d = DialogExercicioFormBinding.inflate(getLayoutInflater());
        d.etNomeExercicioDialog.setText(base.getNomeExercicio() != null ? base.getNomeExercicio() : "");
        d.etSeriesDialog.setText(base.getSeries() != null ? String.valueOf(base.getSeries()) : "3");
        d.etRepeticoesDialog.setText(base.getRepeticoes() != null ? base.getRepeticoes() : "10-12");
        d.etCargaDialog.setText(base.getCarga() != null ? base.getCarga() : "");
        d.etDescansoDialog.setText(base.getDescansoSegundos() != null ? String.valueOf(base.getDescansoSegundos()) : "60");
        d.etObservacoesDialog.setText(base.getObservacoes() != null ? base.getObservacoes() : "");

        new MaterialAlertDialogBuilder(this)
                .setTitle(indiceEdicao >= 0 ? "Editar exercício" : "Configurar exercício")
                .setView(d.getRoot())
                .setPositiveButton("Confirmar", (dialog, which) -> {
                    String nome = texto(d.etNomeExercicioDialog.getText());
                    String repeticoes = texto(d.etRepeticoesDialog.getText());
                    Integer series = parseInteiroPositivo(texto(d.etSeriesDialog.getText()));
                    Integer descanso = parseInteiroPositivo(texto(d.etDescansoDialog.getText()));

                    if (nome.isEmpty() || series == null || repeticoes.isEmpty()) {
                        Toast.makeText(this, "Informe nome, séries (> 0) e repetições.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    base.setNomeExercicio(nome);
                    base.setSeries(series);
                    base.setRepeticoes(repeticoes);
                    String carga = texto(d.etCargaDialog.getText());
                    base.setCarga(carga.isEmpty() ? null : carga);
                    base.setDescansoSegundos(descanso != null ? descanso : 60);
                    String obs = texto(d.etObservacoesDialog.getText());
                    base.setObservacoes(obs.isEmpty() ? null : obs);

                    if (indiceEdicao < 0) {
                        exercicios.add(base);
                    }
                    atualizarListaExercicios();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void atualizarListaExercicios() {
        exercicioAdapter.notifyDataSetChanged();
        boolean vazio = exercicios.isEmpty();
        B.tvSemExerciciosForm.setVisibility(vazio ? View.VISIBLE : View.GONE);
        B.recyclerExerciciosForm.setVisibility(vazio ? View.GONE : View.VISIBLE);
    }

    private void salvarTreino() {
        String nome = texto(B.etNomeTreinoForm.getText());
        if (nome.isEmpty()) {
            Toast.makeText(this, "Informe o nome do treino.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (exercicios.isEmpty()) {
            Toast.makeText(this, "Adicione ao menos 1 exercício.", Toast.LENGTH_SHORT).show();
            return;
        }

        for (int i = 0; i < exercicios.size(); i++) {
            exercicios.get(i).setOrdem(i + 1);
        }

        String objetivo = texto(B.etObjetivoTreinoForm.getText());
        String descricao = texto(B.etDescricaoTreinoForm.getText());
        B.btnSalvarTreinoForm.setEnabled(false);

        if (treinoEmEdicao == null) {
            CriarTreinoRequestDto req = new CriarTreinoRequestDto();
            req.setNome(nome);
            req.setObjetivo(objetivo.isEmpty() ? null : objetivo);
            req.setDescricao(descricao.isEmpty() ? null : descricao);
            req.setExercicios(new ArrayList<>(exercicios));

            ApiClient.getInstance(this)
                    .getAuthApiService()
                    .criarTreino(req)
                    .enqueue(criarCallbackSalvar("Treino criado com sucesso!"));
        } else {
            AtualizarTreinoRequestDto req = new AtualizarTreinoRequestDto();
            req.setNome(nome);
            req.setObjetivo(objetivo.isEmpty() ? null : objetivo);
            req.setDescricao(descricao.isEmpty() ? null : descricao);
            req.setStatus(treinoEmEdicao.getStatus());
            req.setExercicios(new ArrayList<>(exercicios));

            ApiClient.getInstance(this)
                    .getAuthApiService()
                    .atualizarTreino(treinoEmEdicao.getId(), req)
                    .enqueue(criarCallbackSalvar("Treino atualizado com sucesso!"));
        }
    }

    private Callback<TreinoResponseDto> criarCallbackSalvar(String mensagemSucesso) {
        return new Callback<TreinoResponseDto>() {
            @Override
            public void onResponse(Call<TreinoResponseDto> call, Response<TreinoResponseDto> response) {
                B.btnSalvarTreinoForm.setEnabled(true);
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (response.isSuccessful()) {
                    Toast.makeText(FormTreinoActivity.this, mensagemSucesso, Toast.LENGTH_SHORT).show();
                    carregarTreinosExistentes();
                    limparFormulario();
                } else if (response.code() == 401) {
                    sessionManager.clearSession();
                    redirecionarParaLogin();
                } else {
                    Toast.makeText(FormTreinoActivity.this,
                            "Erro ao salvar treino (HTTP " + response.code() + ").",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<TreinoResponseDto> call, Throwable t) {
                B.btnSalvarTreinoForm.setEnabled(true);
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(FormTreinoActivity.this, "Erro de conexão ao salvar treino.", Toast.LENGTH_SHORT).show();
            }
        };
    }

    private String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    private Integer parseInteiroPositivo(String valor) {
        if (valor.isEmpty()) {
            return null;
        }
        try {
            int n = Integer.parseInt(valor);
            return n > 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void redirecionarParaLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
