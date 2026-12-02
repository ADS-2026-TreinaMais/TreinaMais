package pucgoedu.treinamais.view.progresso;

import pucgoedu.treinamais.view.common.CarrosselFotos;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import pucgoedu.treinamais.databinding.ActivityDetalheProgressoBinding;
import pucgoedu.treinamais.databinding.ItemFotoProgressoBinding;
import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.RegistroProgressoResponseDto;
import pucgoedu.treinamais.util.FormatoProgresso;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Detalhe de um registro de progresso. Recebe o registro (JSON) da lista e só então
 * baixa as fotos (GET /api/progresso/fotos/{id}), uma por página do carrossel.
 */
public class DetalheProgressoActivity extends AppCompatActivity {

    public static final String EXTRA_REGISTRO_JSON = "registro_json";

    private static final String TAG = "DetalheProgresso";
    private static final int LADO_MAX_EXIBICAO = 1080;

    private ActivityDetalheProgressoBinding B;
    private CarrosselFotos<Long> carrossel;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    private final List<Long> idsFotos = new ArrayList<>();
    private final Map<Long, Bitmap> imagens = new HashMap<>();
    private final Set<Long> baixando = new HashSet<>();
    private final Set<Long> falhas = new HashSet<>();
    private final Set<Call<ResponseBody>> chamadas = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityDetalheProgressoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());
        B.btnVoltarDetalhe.setOnClickListener(v -> finish());

        RegistroProgressoResponseDto registro = lerRegistro();
        if (registro == null) {
            Toast.makeText(this, "Registro não encontrado.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        LocalDate data = FormatoProgresso.lerData(registro.getDataRegistro());
        B.tvDataDetalhe.setText(FormatoProgresso.data(data));
        B.tvTempoDecorridoDetalhe.setText(FormatoProgresso.tempoDecorrido(data));

        if (registro.getFotos() != null) {
            for (RegistroProgressoResponseDto.Foto foto : registro.getFotos()) {
                if (foto != null && foto.getIdFoto() != null) {
                    idsFotos.add(foto.getIdFoto());
                }
            }
        }
        carrossel = new CarrosselFotos<>(B.carrossel, idsFotos, this::exibirFoto, null);
        carrossel.setTextoVazio("Nenhuma foto neste registro");
        carrossel.atualizar();

        preencherMedidas(registro);
    }

    @Override
    protected void onDestroy() {
        for (Call<ResponseBody> chamada : chamadas) {
            chamada.cancel();
        }
        executor.shutdownNow();
        super.onDestroy();
    }

    @Nullable
    private RegistroProgressoResponseDto lerRegistro() {
        String json = getIntent().getStringExtra(EXTRA_REGISTRO_JSON);
        if (json == null) {
            return null;
        }
        try {
            return new Gson().fromJson(json, RegistroProgressoResponseDto.class);
        } catch (JsonParseException e) {
            Log.e(TAG, "Registro inválido no Intent", e);
            return null;
        }
    }

    // ------------------------------------------------------------------ fotos

    /** Usado pelo adapter: mostra a imagem baixada, o erro, ou inicia o download. */
    private void exibirFoto(@NonNull Long idFoto, @NonNull ItemFotoProgressoBinding pagina) {
        Bitmap imagem = imagens.get(idFoto);
        if (imagem != null) {
            pagina.ivFoto.setImageBitmap(imagem);
            pagina.progressFoto.setVisibility(View.GONE);
            return;
        }

        pagina.ivFoto.setImageDrawable(null);
        if (falhas.contains(idFoto)) {
            pagina.progressFoto.setVisibility(View.GONE);
            pagina.tvErroFoto.setVisibility(View.VISIBLE);
            pagina.getRoot().setOnClickListener(v -> {
                falhas.remove(idFoto);
                carrossel.notificarAlterada(idFoto); // rebind inicia novo download
            });
            return;
        }

        pagina.progressFoto.setVisibility(View.VISIBLE);
        if (baixando.add(idFoto)) {
            baixarFoto(idFoto);
        }
    }

    private void baixarFoto(long idFoto) {
        Call<ResponseBody> chamada = ApiClient.getInstance(this).getAuthApiService().baixarFotoProgresso(idFoto);
        chamadas.add(chamada);
        executor.execute(() -> {
            Bitmap imagem = null;
            int codigo = -1;
            try {
                Response<ResponseBody> resposta = chamada.execute();
                codigo = resposta.code();
                if (resposta.isSuccessful() && resposta.body() != null) {
                    try (ResponseBody corpo = resposta.body()) {
                        imagem = decodificar(corpo.bytes());
                    }
                }
            } catch (IOException | OutOfMemoryError e) {
                if (!chamada.isCanceled()) {
                    Log.e(TAG, "Falha ao baixar a foto " + idFoto, e);
                }
            }
            if (imagem == null && codigo != -1) {
                Log.e(TAG, "Foto " + idFoto + " não carregada: HTTP " + codigo);
            }

            Bitmap resultado = imagem;
            runOnUiThread(() -> {
                chamadas.remove(chamada);
                if (isDestroyed()) return;
                baixando.remove(idFoto);
                if (resultado != null) {
                    imagens.put(idFoto, resultado);
                } else {
                    falhas.add(idFoto);
                }
                carrossel.notificarAlterada(idFoto);
            });
        });
    }

    /** Decodifica já reduzida ao tamanho de exibição. */
    @Nullable
    private static Bitmap decodificar(byte[] bytes) {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, limites);
        if (limites.outWidth <= 0 || limites.outHeight <= 0) {
            return null;
        }
        int amostra = 1;
        while (Math.max(limites.outWidth, limites.outHeight) / (amostra * 2) >= LADO_MAX_EXIBICAO) {
            amostra *= 2;
        }
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inSampleSize = amostra;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opcoes);
    }

    // ------------------------------------------------------------------ medidas

    private void preencherMedidas(RegistroProgressoResponseDto r) {
        adicionarMedida("Peso", FormatoProgresso.medida(r.getPesoKg(), "kg"));
        adicionarMedida("Gordura corporal", FormatoProgresso.medida(r.getPercentualGordura(), "%"));
        adicionarMedida("Cintura", FormatoProgresso.medida(r.getCinturaCm(), "cm"));
        adicionarMedida("Braço", FormatoProgresso.medida(r.getBracoCm(), "cm"));

        String obs = r.getObservacao();
        if (obs != null && !obs.trim().isEmpty()) {
            TextView rotulo = criarTexto("Observação", 13, false);
            rotulo.setTextColor(0xFF888888);
            rotulo.setPadding(0, dp(8), 0, 0);
            TextView texto = criarTexto(obs.trim(), 15, false);
            texto.setPadding(0, dp(2), 0, dp(8));
            B.cardMedidas.addView(rotulo);
            B.cardMedidas.addView(texto);
        }

        boolean vazio = B.cardMedidas.getChildCount() == 0;
        B.tvTituloMedidas.setVisibility(vazio ? View.GONE : View.VISIBLE);
        B.cardMedidas.setVisibility(vazio ? View.GONE : View.VISIBLE);
    }

    /** Linha "Rótulo ........ valor"; ignorada se o valor não foi informado. */
    private void adicionarMedida(String rotulo, @Nullable String valor) {
        if (valor == null) {
            return;
        }
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_VERTICAL);
        linha.setPadding(0, dp(8), 0, dp(8));

        TextView tvRotulo = criarTexto(rotulo, 15, false);
        linha.addView(tvRotulo, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        linha.addView(criarTexto(valor, 17, true));
        B.cardMedidas.addView(linha);
    }

    private TextView criarTexto(String texto, int sp, boolean negrito) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (negrito) {
            tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return tv;
    }

    private int dp(int valor) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, valor, getResources().getDisplayMetrics()));
    }
}
