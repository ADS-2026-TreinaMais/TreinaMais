package pucgoedu.treinamais.view.catalogo;

import pucgoedu.treinamais.view.common.MainActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import pucgoedu.treinamais.databinding.ActivityCatalogoExerciciosBinding;
import pucgoedu.treinamais.databinding.DialogDetalheExercicioBinding;
import pucgoedu.treinamais.network.dto.CatalogoExercicioResponseDto;
import pucgoedu.treinamais.security.SessionManager;
import pucgoedu.treinamais.util.GifLoader;
import pucgoedu.treinamais.view.common.EstadoCarga;

import java.util.List;

/**
 * Catálogo de exercícios. Busca, páginas carregadas e filtros ficam no {@link CatalogoViewModel}
 * (sobrevivem à rotação); esta tela exibe e cuida do diálogo de detalhes / modo seleção.
 */
public class CatalogoExerciciosActivity extends AppCompatActivity {

    public static final String EXTRA_MODO_SELECAO = "modo_selecao";
    public static final String RESULT_EXTERNAL_ID = "external_id";
    public static final String RESULT_NOME = "nome";
    public static final String RESULT_GIF_URL = "gif_url";
    public static final String RESULT_INSTRUCOES = "instrucoes";

    private ActivityCatalogoExerciciosBinding B;
    private CatalogoViewModel vm;
    private CatalogoExercicioAdapter adapter;
    private CarregarMaisAdapter carregarMaisAdapter;

    private List<String> opcoesExibidas;
    private boolean rolarParaTopoPendente;
    private boolean modoSelecao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!SessionManager.getInstance(this).isLoggedIn()) {
            redirecionarParaLogin();
            return;
        }

        B = ActivityCatalogoExerciciosBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        modoSelecao = getIntent().getBooleanExtra(EXTRA_MODO_SELECAO, false);
        vm = new ViewModelProvider(this).get(CatalogoViewModel.class);

        configurarViews();
        configurarListeners();
        observarViewModel();

        vm.iniciar();
    }

    private void configurarViews() {
        B.recyclerCatalogo.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CatalogoExercicioAdapter(this::exibirDetalhesExercicio);
        // A lista rola sozinha; o botão CARREGAR MAIS é a última linha (rodapé).
        carregarMaisAdapter = new CarregarMaisAdapter(() -> vm.carregarMais());
        B.recyclerCatalogo.setAdapter(new ConcatAdapter(adapter, carregarMaisAdapter));
    }

    private void configurarListeners() {
        B.btnVoltarCatalogo.setOnClickListener(v -> finish());
        B.btnBuscarCatalogo.setOnClickListener(v -> vm.buscar(obterTextoBusca()));

        B.etBuscaNomeCatalogo.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                vm.buscar(obterTextoBusca());
                return true;
            }
            return false;
        });

        B.spBodyPartCatalogo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (opcoesExibidas != null && position >= 0 && position < opcoesExibidas.size()) {
                    vm.setBodyPartSelecionado(opcoesExibidas.get(position));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void observarViewModel() {
        vm.getOpcoesBodyPart().observe(this, this::exibirOpcoesBodyPart);

        vm.getRolarParaTopo().observe(this, evento -> {
            if (evento.consumir() != null) {
                rolarParaTopoPendente = true; // aplicado quando a nova lista for exibida
            }
        });
        vm.getItens().observe(this, itens -> adapter.submitList(itens, () -> {
            if (rolarParaTopoPendente) {
                rolarParaTopoPendente = false;
                B.recyclerCatalogo.scrollToPosition(0);
            }
        }));

        vm.getEstado().observe(this, estado -> {
            boolean sucesso = estado.status == EstadoCarga.Status.SUCESSO;
            B.recyclerCatalogo.setVisibility(sucesso ? View.VISIBLE : View.GONE);
            B.tvEstadoCatalogo.setVisibility(sucesso ? View.GONE : View.VISIBLE);
            B.tvEstadoCatalogo.setText(estado.mensagem);
        });
        vm.getResumo().observe(this, resumo -> {
            B.tvResumoCatalogo.setText(resumo);
            B.tvResumoCatalogo.setVisibility(resumo != null ? View.VISIBLE : View.GONE);
        });
        vm.getTemMais().observe(this, temMais -> carregarMaisAdapter.setVisivel(Boolean.TRUE.equals(temMais)));
        vm.getCarregandoMais().observe(this, carregando ->
                carregarMaisAdapter.setCarregando(Boolean.TRUE.equals(carregando)));

        vm.getMensagem().observe(this, evento -> {
            String texto = evento.consumir();
            if (texto != null) {
                Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
            }
        });
        vm.getSessaoExpirada().observe(this, evento -> {
            if (evento.consumir() != null) {
                redirecionarParaLogin();
            }
        });
    }

    /** Recria o spinner e reaplica a parte do corpo escolhida (preservada no ViewModel). */
    private void exibirOpcoesBodyPart(List<String> opcoes) {
        opcoesExibidas = opcoes;
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, opcoes);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        B.spBodyPartCatalogo.setAdapter(spinnerAdapter);

        String selecionado = vm.getBodyPartSelecionado();
        int indice = selecionado != null ? opcoes.indexOf(selecionado) : 0;
        B.spBodyPartCatalogo.setSelection(Math.max(indice, 0), false);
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

    private void redirecionarParaLogin() {
        if (isFinishing()) {
            return;
        }
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
