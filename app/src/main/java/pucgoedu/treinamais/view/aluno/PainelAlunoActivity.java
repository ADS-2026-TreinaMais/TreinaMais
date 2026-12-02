package pucgoedu.treinamais.view.aluno;

import pucgoedu.treinamais.view.common.MainActivity;
import pucgoedu.treinamais.view.common.PerfilActivity;
import pucgoedu.treinamais.view.progresso.HistoricoProgressoActivity;
import pucgoedu.treinamais.view.progresso.ProgressoActivity;
import pucgoedu.treinamais.view.treino.DetalheTreinoActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.MenuCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import pucgoedu.treinamais.R;
import pucgoedu.treinamais.databinding.PainelAlunoBinding;
import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.AlunoResponseDto;
import pucgoedu.treinamais.network.dto.AuthResponseDto;
import pucgoedu.treinamais.network.dto.MessageResponseDto;
import pucgoedu.treinamais.network.dto.ProfessorResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;
import pucgoedu.treinamais.security.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PainelAlunoActivity extends AppCompatActivity {

    private static final String TAG = "PainelAluno";

    private PainelAlunoBinding B;
    private TreinoAdapter treinoAdapter;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = PainelAlunoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());
        minimizarAoVoltar();

        sessionManager = SessionManager.getInstance(this);

        if (!sessionManager.isLoggedIn()) {
            redirecionarParaLogin();
            return;
        }

        inicializarViews();
        configurarDadosUsuario();
        configurarListeners();
        configurarMonitoramentoSessao();
        carregarTreinos();
    }

    /**
     * O painel é a primeira tela da pilha após o login (MainActivity é finalizada).
     * Voltar aqui minimiza o app em vez de destruir o painel; assim as telas abertas
     * a partir dele (progresso, histórico, perfil...) sempre têm para onde voltar.
     */
    private void minimizarAoVoltar() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager.isLoggedIn()) {
            carregarTreinos();
        }
    }

    private void inicializarViews() {
        B.recyclerTreinosAluno.setLayoutManager(new LinearLayoutManager(this));
        treinoAdapter = new TreinoAdapter();
        treinoAdapter.setOnTreinoClickListener(treino -> {
            if (treino.getId() != null) {
                Intent intent = new Intent(PainelAlunoActivity.this, DetalheTreinoActivity.class);
                intent.putExtra(DetalheTreinoActivity.EXTRA_TREINO_ID, treino.getId());
                startActivity(intent);
            }
        });
        B.recyclerTreinosAluno.setAdapter(treinoAdapter);
    }

    private void configurarDadosUsuario() {
        B.tvAlunoNome.setText(sessionManager.getUserNome());
        B.tvAlunoEmail.setText(sessionManager.getUserEmail() + " (" + sessionManager.getUserTipo() + ")");
        atualizarTextoStatusSessao();
    }

    private void atualizarTextoStatusSessao() {
        Long expiraEm = sessionManager.getExpiraEm();

        if (expiraEm != null) {
            SimpleDateFormat sdf = new SimpleDateFormat(
                    "dd/MM/yyyy HH:mm:ss",
                    Locale.getDefault()
            );

            String dataStr = sdf.format(new Date(expiraEm));
            B.tvStatusSessaoAluno.setText("Sessão ativa até: " + dataStr);
        } else {
            B.tvStatusSessaoAluno.setText("Sessão ativa.");
        }
    }

    private void carregarTreinos() {
        ApiClient.getInstance(this).getAuthApiService().getTreinos().enqueue(new Callback<List<TreinoResponseDto>>() {
            @Override
            public void onResponse(Call<List<TreinoResponseDto>> call, Response<List<TreinoResponseDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<TreinoResponseDto> treinos = response.body();
                    Log.d(TAG, "Treinos recebidos da API: " + treinos.size());
                    if (!treinos.isEmpty()) {
                        treinoAdapter.setTreinos(treinos);
                        B.tvSemTreinos.setVisibility(View.GONE);
                        B.recyclerTreinosAluno.setVisibility(View.VISIBLE);
                        if (B.tvQtdTreinos != null) {
                            B.tvQtdTreinos.setText(String.valueOf(treinos.size()));
                        }
                    } else {
                        treinoAdapter.setTreinos(Collections.emptyList());
                        B.tvSemTreinos.setVisibility(View.VISIBLE);
                        B.recyclerTreinosAluno.setVisibility(View.GONE);
                        if (B.tvQtdTreinos != null) {
                            B.tvQtdTreinos.setText("0");
                        }
                    }
                } else {
                    Log.e(TAG, "Falha ao consultar /api/treinos: HTTP " + response.code());
                    B.tvSemTreinos.setVisibility(View.VISIBLE);
                    B.recyclerTreinosAluno.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<List<TreinoResponseDto>> call, Throwable t) {
                Log.e(TAG, "Erro de rede ao consultar /api/treinos: " + t.getMessage(), t);
                B.tvSemTreinos.setVisibility(View.VISIBLE);
                B.recyclerTreinosAluno.setVisibility(View.GONE);
            }
        });
    }

    private void configurarListeners() {
        B.btnAlunoPerfil.setOnClickListener(v ->
                startActivity(new Intent(PainelAlunoActivity.this, PerfilActivity.class)));
        B.btnAlunoProgresso.setOnClickListener(v ->
                startActivity(new Intent(PainelAlunoActivity.this, ProgressoActivity.class)));
        B.btnMenuAluno.setOnClickListener(this::abrirMenuOpcoes);

        B.btnAddProf.setOnClickListener(v ->
                startActivity(new Intent(PainelAlunoActivity.this, ProfLista.class)));

        B.btnMeuProf.setOnClickListener(v -> {
            Intent intent = new Intent(PainelAlunoActivity.this, ProfLista.class);
            intent.putExtra(ProfLista.EXTRA_SOMENTE_MEU_PROF, true);
            startActivity(intent);
        });

        B.btnExcluirProf.setOnClickListener(v -> confirmarRemocaoProfessor());
    }

    /** Menu ⋮ do cabeçalho (res/menu/menu_painel.xml). */
    private void abrirMenuOpcoes(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenuInflater().inflate(R.menu.menu_painel, menu.getMenu());
        menu.getMenu().setGroupVisible(R.id.grupo_professor, false); // opções só do professor
        MenuCompat.setGroupDividerEnabled(menu.getMenu(), true);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.acao_historico_progresso) {
                startActivity(new Intent(PainelAlunoActivity.this, HistoricoProgressoActivity.class));
                return true;
            } else if (id == R.id.acao_renovar_sessao) {
                realizarRenovacao();
                return true;
            } else if (id == R.id.acao_testar_me) {
                testarEndpointMe();
                return true;
            } else if (id == R.id.acao_sair) {
                realizarLogout();
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void confirmarRemocaoProfessor() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remover professor")
                .setMessage("Deseja desvincular seu professor atual?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Remover", (dialog, which) -> removerProfessor())
                .show();
    }

    private void removerProfessor() {
        B.btnExcluirProf.setEnabled(false);
        ApiClient.getInstance(this).getAuthApiService().removerMeuProfessor().enqueue(new Callback<AlunoResponseDto>() {
            @Override
            public void onResponse(Call<AlunoResponseDto> call, Response<AlunoResponseDto> response) {
                B.btnExcluirProf.setEnabled(true);
                if (response.isSuccessful()) {
                    Toast.makeText(PainelAlunoActivity.this, "Professor removido.", Toast.LENGTH_SHORT).show();
                    carregarTreinos();
                } else {
                    Log.e(TAG, "Falha ao remover professor: HTTP " + response.code());
                    Toast.makeText(PainelAlunoActivity.this, "Não foi possível remover o professor. Código: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<AlunoResponseDto> call, Throwable t) {
                B.btnExcluirProf.setEnabled(true);
                Log.e(TAG, "Erro ao remover professor: " + t.getMessage(), t);
                Toast.makeText(PainelAlunoActivity.this, "Erro de rede ao remover professor.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Registrado em onCreate e removido em onDestroy (o SessionManager é singleton). */
    private final SessionManager.SessionListener sessionListener = new SessionManager.SessionListener() {
        @Override
        public void onSessionExpired() {
            if (isFinishing()) return;
            Toast.makeText(PainelAlunoActivity.this, "Sua sessão expirou. Faça login novamente.", Toast.LENGTH_LONG).show();
            redirecionarParaLogin();
        }

        @Override
        public void onLoggedOut() {
            redirecionarParaLogin();
        }
    };

    private void configurarMonitoramentoSessao() {
        sessionManager.adicionarListener(sessionListener);
    }

    @Override
    protected void onDestroy() {
        if (sessionManager != null) {
            sessionManager.removerListener(sessionListener);
        }
        super.onDestroy();
    }

    private void realizarLogout() {
        String token = sessionManager.getToken();
        if (token != null) {
            String bearerToken = "Bearer " + token;
            ApiClient.getInstance(this).getAuthApiService().logout(bearerToken).enqueue(new Callback<MessageResponseDto>() {
                @Override
                public void onResponse(Call<MessageResponseDto> call, Response<MessageResponseDto> response) {
                    sessionManager.clearSession();
                    Toast.makeText(PainelAlunoActivity.this, "Sessão encerrada com sucesso.", Toast.LENGTH_SHORT).show();
                    redirecionarParaLogin();
                }

                @Override
                public void onFailure(Call<MessageResponseDto> call, Throwable t) {
                    sessionManager.clearSession();
                    redirecionarParaLogin();
                }
            });
        } else {
            sessionManager.clearSession();
            redirecionarParaLogin();
        }
    }

    private void realizarRenovacao() {
        String token = sessionManager.getToken();
        if (token == null) {
            redirecionarParaLogin();
            return;
        }

        String bearerToken = "Bearer " + token;
        ApiClient.getInstance(this).getAuthApiService().refreshToken(bearerToken).enqueue(new Callback<AuthResponseDto>() {
            @Override
            public void onResponse(Call<AuthResponseDto> call, Response<AuthResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponseDto novoAuth = response.body();
                    sessionManager.saveSession(novoAuth);
                    atualizarTextoStatusSessao();
                    Toast.makeText(PainelAlunoActivity.this, "Sessão renovada com sucesso!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(PainelAlunoActivity.this, "Não foi possível renovar a sessão. Código: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<AuthResponseDto> call, Throwable t) {
                Toast.makeText(PainelAlunoActivity.this, "Erro de rede ao renovar: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void testarEndpointMe() {
        ApiClient.getInstance(this).getAuthApiService().getCurrentUser().enqueue(new Callback<Map<String, String>>() {
            @Override
            public void onResponse(Call<Map<String, String>> call, Response<Map<String, String>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Map<String, String> data = response.body();
                    B.tvStatusSessaoAluno.setText("Autenticado como: " + data.get("email") + "\nPermissões: " + data.get("authorities"));
                } else if (response.code() == 401) {
                    Toast.makeText(PainelAlunoActivity.this, "Acesso negado: Token revogado ou expirado.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, String>> call, Throwable t) {
                Toast.makeText(PainelAlunoActivity.this, "Erro ao consultar /me: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void redirecionarParaLogin() {
        if (isFinishing()) {
            return; // logout já redirecionou; o aviso do SessionManager chega depois
        }
        Intent intent = new Intent(PainelAlunoActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
