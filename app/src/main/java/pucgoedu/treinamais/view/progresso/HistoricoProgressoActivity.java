package pucgoedu.treinamais.view.progresso;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.Gson;
import pucgoedu.treinamais.databinding.ActivityHistoricoProgressoBinding;
import pucgoedu.treinamais.network.dto.RegistroProgressoResponseDto;
import pucgoedu.treinamais.view.common.EstadoCarga;

/**
 * Histórico de progresso do aluno logado. Os dados ficam no {@link HistoricoProgressoViewModel};
 * esta tela só exibe. As fotos não são baixadas aqui: só no detalhe, ao tocar em um registro.
 */
public class HistoricoProgressoActivity extends AppCompatActivity {

    private ActivityHistoricoProgressoBinding B;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityHistoricoProgressoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        RegistrosProgressoAdapter adapter = new RegistrosProgressoAdapter(this::abrirDetalhe);
        B.recyclerRegistros.setLayoutManager(new LinearLayoutManager(this));
        B.recyclerRegistros.setAdapter(adapter);

        HistoricoProgressoViewModel vm = new ViewModelProvider(this).get(HistoricoProgressoViewModel.class);

        B.btnVoltarHistorico.setOnClickListener(v -> finish());
        B.btnTentarNovamenteHistorico.setOnClickListener(v -> vm.recarregar());

        vm.getRegistros().observe(this, adapter::setRegistros);
        vm.getEstado().observe(this, this::exibirEstado);

        vm.carregar(null, "Nenhum registro de progresso ainda.\n"
                + "Use o botão de progresso no painel para criar o primeiro.");
    }

    private void exibirEstado(EstadoCarga estado) {
        boolean carregando = estado.status == EstadoCarga.Status.CARREGANDO;
        boolean sucesso = estado.status == EstadoCarga.Status.SUCESSO;
        boolean erro = estado.status == EstadoCarga.Status.ERRO;

        B.progressHistorico.setVisibility(carregando ? View.VISIBLE : View.GONE);
        B.recyclerRegistros.setVisibility(sucesso ? View.VISIBLE : View.GONE);
        B.painelMensagemHistorico.setVisibility(carregando || sucesso ? View.GONE : View.VISIBLE);
        B.tvMensagemHistorico.setText(estado.mensagem);
        B.btnTentarNovamenteHistorico.setVisibility(erro ? View.VISIBLE : View.GONE);
    }

    private void abrirDetalhe(@NonNull RegistroProgressoResponseDto registro) {
        Intent intent = new Intent(this, DetalheProgressoActivity.class);
        intent.putExtra(DetalheProgressoActivity.EXTRA_REGISTRO_JSON, gson.toJson(registro));
        startActivity(intent);
    }
}
