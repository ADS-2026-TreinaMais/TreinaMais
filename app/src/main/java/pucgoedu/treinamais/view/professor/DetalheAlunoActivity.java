package pucgoedu.treinamais.view.professor;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.Gson;

import pucgoedu.treinamais.R;
import pucgoedu.treinamais.databinding.ActivityDetalheAlunoBinding;
import pucgoedu.treinamais.network.dto.AlunoResponseDto;
import pucgoedu.treinamais.network.dto.RegistroProgressoResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;
import pucgoedu.treinamais.view.common.EstadoCarga;
import pucgoedu.treinamais.view.progresso.DetalheProgressoActivity;
import pucgoedu.treinamais.view.progresso.HistoricoProgressoViewModel;
import pucgoedu.treinamais.view.progresso.RegistrosProgressoAdapter;

/**
 * Tela do professor para um aluno vinculado, com duas abas:
 * - TREINOS: escolhe um dos seus treinos e atribui/remove deste aluno
 *   (o inverso de {@link AtribuicaoActivity}); estado no {@link TreinosViewModel};
 * - PROGRESSO: o histórico do aluno, somente leitura; estado no {@link HistoricoProgressoViewModel}.
 *   Tocar em um registro abre o mesmo detalhe que o aluno vê, com fotos e medidas.
 */
public class DetalheAlunoActivity extends AppCompatActivity {

    private static final String EXTRA_ALUNO_ID = "aluno_id";
    private static final String EXTRA_ALUNO_NOME = "aluno_nome";
    private static final String EXTRA_ALUNO_EMAIL = "aluno_email";
    private static final String ESTADO_ABA_PROGRESSO = "aba_progresso";

    private ActivityDetalheAlunoBinding B;
    private final Gson gson = new Gson();

    private long alunoId;
    private String alunoNome;

    private TreinosViewModel treinosVm;
    private HistoricoProgressoViewModel progressoVm;
    private SeletorTreinos seletor;
    private boolean abaProgresso;

    public static Intent criarIntent(@NonNull Context context, @NonNull AlunoResponseDto aluno) {
        return new Intent(context, DetalheAlunoActivity.class)
                .putExtra(EXTRA_ALUNO_ID, aluno.getId())
                .putExtra(EXTRA_ALUNO_NOME, aluno.getNome())
                .putExtra(EXTRA_ALUNO_EMAIL, aluno.getEmail());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityDetalheAlunoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        alunoId = getIntent().getLongExtra(EXTRA_ALUNO_ID, -1L);
        if (alunoId <= 0) {
            Toast.makeText(this, "Aluno não encontrado.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        alunoNome = getIntent().getStringExtra(EXTRA_ALUNO_NOME);
        if (alunoNome == null || alunoNome.trim().isEmpty()) {
            alunoNome = "o aluno";
        }
        String email = getIntent().getStringExtra(EXTRA_ALUNO_EMAIL);

        B.tvNomeDetalheAluno.setText(alunoNome);
        B.tvEmailDetalheAluno.setText(email != null ? email : "");
        B.tvEmailDetalheAluno.setVisibility(email != null && !email.isEmpty() ? View.VISIBLE : View.GONE);
        B.btnVoltarDetalheAluno.setOnClickListener(v -> finish());

        ViewModelProvider provider = new ViewModelProvider(this);
        treinosVm = provider.get(TreinosViewModel.class);
        progressoVm = provider.get(HistoricoProgressoViewModel.class);

        configurarAbaTreinos();
        configurarAbaProgresso();

        // Aba selecionada sobrevive à rotação.
        abaProgresso = savedInstanceState != null && savedInstanceState.getBoolean(ESTADO_ABA_PROGRESSO);
        B.grupoAbasDetalheAluno.check(abaProgresso ? R.id.btnAbaProgresso : R.id.btnAbaTreinos);
        mostrarAba(abaProgresso);
        B.grupoAbasDetalheAluno.addOnButtonCheckedListener((grupo, idBotao, marcado) -> {
            if (marcado) {
                mostrarAba(idBotao == R.id.btnAbaProgresso);
            }
        });

        treinosVm.iniciarTreinos();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(ESTADO_ABA_PROGRESSO, abaProgresso);
    }

    private void mostrarAba(boolean progresso) {
        abaProgresso = progresso;
        B.painelTreinosAluno.setVisibility(progresso ? View.GONE : View.VISIBLE);
        B.painelProgressoAluno.setVisibility(progresso ? View.VISIBLE : View.GONE);
        if (progresso) {
            // Só busca na primeira vez que a aba é aberta (o ViewModel ignora as seguintes).
            progressoVm.carregar(alunoId, alunoNome + " ainda não registrou progresso.");
        }
    }

    // ------------------------------------------------------------------ treinos

    private void configurarAbaTreinos() {
        seletor = new SeletorTreinos(
                B.spTreinosAluno,
                treino -> TreinosViewModel.isAtribuido(treino, alunoId) ? "✓ " + treino.getNome() : treino.getNome(),
                treinosVm::selecionarTreino);
        B.btnAlternarTreinoAluno.setOnClickListener(v -> treinosVm.alternarAtribuicao(alunoId));

        treinosVm.getTreinos().observe(this, treinos -> {
            seletor.exibir(treinos, treinosVm.getTreinoSelecionadoId().getValue());
            atualizarAbaTreinos();
        });
        treinosVm.getTreinoSelecionadoId().observe(this, id -> atualizarAbaTreinos());
        treinosVm.getEstadoTreinos().observe(this, estado -> atualizarAbaTreinos());
        treinosVm.getOperacaoEmAndamento().observe(this, emAndamento -> atualizarAbaTreinos());
        treinosVm.getMensagem().observe(this, evento -> {
            String texto = evento.consumir();
            if (texto != null) {
                Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** O botão inverte conforme o treino selecionado já esteja ou não atribuído a este aluno. */
    private void atualizarAbaTreinos() {
        EstadoCarga estado = treinosVm.getEstadoTreinos().getValue();
        TreinoResponseDto treino = treinosVm.getTreinoSelecionado();
        boolean emAndamento = Boolean.TRUE.equals(treinosVm.getOperacaoEmAndamento().getValue());
        boolean temTreinos = estado != null && estado.status == EstadoCarga.Status.SUCESSO;

        B.spTreinosAluno.setEnabled(temTreinos && !emAndamento);

        if (!temTreinos || treino == null) {
            B.tvInfoTreinoAluno.setText("");
            B.btnAlternarTreinoAluno.setVisibility(View.GONE);
            B.tvEstadoTreinosAluno.setText(estado != null && estado.mensagem != null
                    ? estado.mensagem
                    : "Carregando treinos...");
            B.tvEstadoTreinosAluno.setVisibility(View.VISIBLE);
            return;
        }

        boolean atribuido = TreinosViewModel.isAtribuido(treino, alunoId);
        B.tvEstadoTreinosAluno.setVisibility(View.GONE);
        B.tvInfoTreinoAluno.setText(atribuido
                ? "Este treino já está atribuído a " + alunoNome + "."
                : "Este treino ainda não está atribuído a " + alunoNome + ".");
        B.btnAlternarTreinoAluno.setText(atribuido ? "REMOVER TREINO DO ALUNO" : "ATRIBUIR TREINO AO ALUNO");
        B.btnAlternarTreinoAluno.setIconResource(atribuido
                ? android.R.drawable.ic_menu_delete
                : android.R.drawable.ic_input_add);
        B.btnAlternarTreinoAluno.setEnabled(!emAndamento);
        B.btnAlternarTreinoAluno.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ progresso

    private void configurarAbaProgresso() {
        RegistrosProgressoAdapter adapter = new RegistrosProgressoAdapter(this::abrirRegistro);
        B.recyclerRegistrosAluno.setLayoutManager(new LinearLayoutManager(this));
        B.recyclerRegistrosAluno.setAdapter(adapter);
        B.btnTentarNovamenteProgressoAluno.setOnClickListener(v -> progressoVm.recarregar());

        progressoVm.getRegistros().observe(this, adapter::setRegistros);
        progressoVm.getEstado().observe(this, estado -> {
            boolean carregando = estado.status == EstadoCarga.Status.CARREGANDO;
            boolean sucesso = estado.status == EstadoCarga.Status.SUCESSO;
            B.progressRegistrosAluno.setVisibility(carregando ? View.VISIBLE : View.GONE);
            B.recyclerRegistrosAluno.setVisibility(sucesso ? View.VISIBLE : View.GONE);
            B.painelMensagemProgressoAluno.setVisibility(carregando || sucesso ? View.GONE : View.VISIBLE);
            B.tvMensagemProgressoAluno.setText(estado.mensagem);
            B.btnTentarNovamenteProgressoAluno.setVisibility(
                    estado.status == EstadoCarga.Status.ERRO ? View.VISIBLE : View.GONE);
        });
    }

    /** Mesmo detalhe que o aluno vê (fotos + medidas); não tem ações de edição. */
    private void abrirRegistro(@NonNull RegistroProgressoResponseDto registro) {
        Intent intent = new Intent(this, DetalheProgressoActivity.class);
        intent.putExtra(DetalheProgressoActivity.EXTRA_REGISTRO_JSON, gson.toJson(registro));
        startActivity(intent);
    }
}
