package pucgoedu.treinamais.view.professor;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import pucgoedu.treinamais.databinding.ActivityAtribuicaoBinding;
import pucgoedu.treinamais.network.dto.AlunoResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;
import pucgoedu.treinamais.security.SessionManager;
import pucgoedu.treinamais.view.common.EstadoCarga;

import java.util.Collections;
import java.util.List;

/**
 * Atribui um treino a vários alunos: escolhe o treino e liga/desliga cada aluno.
 * O estado fica no {@link AtribuicaoViewModel}; esta tela só exibe.
 */
public class AtribuicaoActivity extends AppCompatActivity {

    private ActivityAtribuicaoBinding B;
    private AtribuicaoViewModel vm;
    private AtribuicaoAdapter atribuicaoAdapter;
    private SeletorTreinos seletor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!SessionManager.getInstance(this).isLoggedIn()) {
            finish();
            return;
        }

        B = ActivityAtribuicaoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        vm = new ViewModelProvider(this).get(AtribuicaoViewModel.class);

        B.recyclerAlunosAtribuicao.setLayoutManager(new LinearLayoutManager(this));
        atribuicaoAdapter = new AtribuicaoAdapter((aluno, atribuido) -> vm.alternarAtribuicao(aluno.getId()));
        B.recyclerAlunosAtribuicao.setAdapter(atribuicaoAdapter);

        B.btnVoltarAtribuicao.setOnClickListener(v -> finish());
        seletor = new SeletorTreinos(B.spTreinosAtribuicao, TreinoResponseDto::getNome, vm::selecionarTreino);

        vm.getTreinos().observe(this, treinos -> {
            seletor.exibir(treinos, vm.getTreinoSelecionadoId().getValue());
            atualizarTela();
        });
        vm.getTreinoSelecionadoId().observe(this, id -> atualizarTela());
        vm.getEstadoTreinos().observe(this, estado -> atualizarTela());
        vm.getAlunos().observe(this, alunos -> atualizarTela());
        vm.getEstadoAlunos().observe(this, estado -> atualizarTela());
        vm.getOperacaoEmAndamento().observe(this, emAndamento -> atualizarTela());
        vm.getMensagem().observe(this, evento -> {
            String texto = evento.consumir();
            if (texto != null) {
                Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
            }
        });

        vm.iniciar();
    }

    private void atualizarTela() {
        EstadoCarga estadoTreinos = vm.getEstadoTreinos().getValue();
        EstadoCarga estadoAlunos = vm.getEstadoAlunos().getValue();
        TreinoResponseDto treino = vm.getTreinoSelecionado();
        boolean emAndamento = Boolean.TRUE.equals(vm.getOperacaoEmAndamento().getValue());

        boolean temTreinos = estadoTreinos != null && estadoTreinos.status == EstadoCarga.Status.SUCESSO;
        B.spTreinosAtribuicao.setEnabled(temTreinos && !emAndamento);

        // Treinos ainda não disponíveis: a mensagem deles vale para a tela toda.
        if (!temTreinos || treino == null) {
            String mensagem = estadoTreinos != null && estadoTreinos.mensagem != null
                    ? estadoTreinos.mensagem
                    : "Selecione um treino acima.";
            B.tvInfoTreinoAtribuicao.setText(estadoTreinos != null && estadoTreinos.status == EstadoCarga.Status.ERRO
                    ? "Erro ao consultar os treinos."
                    : "Selecione um treino para continuar.");
            mostrarMensagem(mensagem);
            return;
        }

        B.tvInfoTreinoAtribuicao.setText("Treino selecionado: " + treino.getNome());

        if (estadoAlunos == null || estadoAlunos.status != EstadoCarga.Status.SUCESSO) {
            mostrarMensagem(estadoAlunos != null && estadoAlunos.mensagem != null
                    ? estadoAlunos.mensagem
                    : "Carregando alunos...");
            return;
        }

        List<AlunoResponseDto> alunos = vm.getAlunos().getValue();
        List<Long> atribuidos = treino.getAlunosIds() != null ? treino.getAlunosIds() : Collections.emptyList();
        atribuicaoAdapter.setAlunos(alunos != null ? alunos : Collections.emptyList(), atribuidos);
        B.tvEstadoAtribuicoes.setVisibility(View.GONE);
        B.recyclerAlunosAtribuicao.setVisibility(View.VISIBLE);
    }

    private void mostrarMensagem(String mensagem) {
        B.tvEstadoAtribuicoes.setText(mensagem);
        B.tvEstadoAtribuicoes.setVisibility(View.VISIBLE);
        B.recyclerAlunosAtribuicao.setVisibility(View.GONE);
    }
}
