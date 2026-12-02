package pucgoedu.treinamais.view.progresso;

import pucgoedu.treinamais.view.common.CarrosselFotos;

import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import pucgoedu.treinamais.databinding.ActivityProgressoBinding;
import pucgoedu.treinamais.databinding.DialogDadosFaltandoBinding;
import pucgoedu.treinamais.databinding.ItemFotoProgressoBinding;
import pucgoedu.treinamais.network.ApiClient;
import pucgoedu.treinamais.network.dto.RegistroProgressoRequestDto;
import pucgoedu.treinamais.network.dto.RegistroProgressoResponseDto;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Formulário de registro de progresso do aluno (POST /api/progresso/me):
 * medidas corporais, observação e até 4 fotos tiradas com a câmera (carrossel com ViewPager2).
 * Campos deixados em branco são enviados como null, após confirmação do aluno.
 */
public class ProgressoActivity extends AppCompatActivity {

    private static final String TAG = "Progresso";

    private static final String ESTADO_FOTOS = "estado_fotos";
    private static final String ESTADO_FOTO_PENDENTE = "estado_foto_pendente";

    /** Mesmo limite do backend (ProgressoService.MAX_FOTOS_POR_REGISTRO). */
    private static final int MAX_FOTOS = 4;
    private static final String PASTA_FOTOS = "fotos_progresso";
    private static final int LADO_MAX_FOTO = 1600;
    private static final int LADO_MAX_PREVIEW = 1080;
    private static final int LADO_MAX_THUMB = 320;
    private static final int QUALIDADE_JPEG = 85;
    private static final MediaType TIPO_JPEG = MediaType.get("image/jpeg");
    private static final MediaType TIPO_JSON = MediaType.get("application/json; charset=utf-8");

    /** Campo numérico do formulário, com a mesma faixa validada pelo backend. */
    private static final class Campo {
        final TextInputLayout layout;
        final String nome;
        final String chaveApi;
        final double min;
        final double max;
        final String unidade;

        Campo(TextInputLayout layout, String nome, String chaveApi, double min, double max, String unidade) {
            this.layout = layout;
            this.nome = nome;
            this.chaveApi = chaveApi;
            this.min = min;
            this.max = max;
            this.unidade = unidade;
        }

        String texto() {
            return layout.getEditText() == null ? "" : layout.getEditText().getText().toString().trim();
        }
    }

    private ActivityProgressoBinding B;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ActivityResultLauncher<Uri> tirarFotoLauncher;

    private Campo campoPeso, campoGordura, campoCintura, campoBraco;
    private List<Campo> campos;

    /** Fotos aceitas (exibidas no carrossel e enviadas ao salvar), na ordem em que foram tiradas. */
    private final List<File> arquivosFotos = new ArrayList<>();
    /** Prévias já decodificadas (no máximo {@link #MAX_FOTOS}). */
    private final Map<File, Bitmap> previas = new HashMap<>();
    private CarrosselFotos<File> carrossel;
    /** Arquivo entregue ao app de câmera, aguardando o resultado. */
    @Nullable private File arquivoFotoPendente;
    private boolean enviando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        B = ActivityProgressoBinding.inflate(getLayoutInflater());
        setContentView(B.getRoot());

        campoPeso = new Campo(B.tilPeso, "Peso", "pesoKg", 20, 400, "kg");
        campoGordura = new Campo(B.tilGordura, "Gordura corporal", "percentualGordura", 2, 70, "%");
        campoCintura = new Campo(B.tilCintura, "Cintura", "cinturaCm", 30, 250, "cm");
        campoBraco = new Campo(B.tilBraco, "Braço", "bracoCm", 10, 100, "cm");
        campos = Arrays.asList(campoPeso, campoGordura, campoCintura, campoBraco);

        String hoje = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        B.tvDataRegistro.setText("Registro de hoje, " + hoje);

        // O resultado da câmera chega depois do onCreate, então o estado já estará restaurado.
        tirarFotoLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), this::aoReceberFoto);

        if (savedInstanceState != null) {
            arquivoFotoPendente = arquivoSalvo(savedInstanceState.getString(ESTADO_FOTO_PENDENTE));
            ArrayList<String> caminhos = savedInstanceState.getStringArrayList(ESTADO_FOTOS);
            if (caminhos != null) {
                for (String caminho : caminhos) {
                    File f = arquivoSalvo(caminho);
                    if (f != null && arquivosFotos.size() < MAX_FOTOS) {
                        arquivosFotos.add(f);
                    }
                }
            }
        }
        configurarCarrossel();

        for (Campo campo : campos) {
            limparErroAoDigitar(campo.layout);
        }
        limparErroAoDigitar(B.tilObservacao);

        B.btnTirarFoto.setOnClickListener(v -> tirarFoto());
        B.btnSalvarProgresso.setOnClickListener(v -> aoClicarSalvar());
        B.btnVoltarProgresso.setOnClickListener(v -> finish());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> caminhos = new ArrayList<>();
        for (File f : arquivosFotos) {
            caminhos.add(f.getAbsolutePath());
        }
        outState.putStringArrayList(ESTADO_FOTOS, caminhos);
        if (arquivoFotoPendente != null) {
            outState.putString(ESTADO_FOTO_PENDENTE, arquivoFotoPendente.getAbsolutePath());
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (isFinishing()) {
            // Fotos temporárias só existem enquanto o formulário está aberto.
            File[] arquivos = new File(getCacheDir(), PASTA_FOTOS).listFiles();
            if (arquivos != null) {
                for (File f : arquivos) {
                    apagar(f);
                }
            }
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------------ foto

    private void tirarFoto() {
        if (arquivosFotos.size() >= MAX_FOTOS) {
            return;
        }
        File pasta = new File(getCacheDir(), PASTA_FOTOS);
        if (!pasta.exists() && !pasta.mkdirs()) {
            Toast.makeText(this, "Não foi possível preparar a foto.", Toast.LENGTH_SHORT).show();
            return;
        }
        arquivoFotoPendente = new File(pasta, "foto_" + System.currentTimeMillis() + ".jpg");
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", arquivoFotoPendente);
        try {
            tirarFotoLauncher.launch(uri);
        } catch (ActivityNotFoundException e) {
            arquivoFotoPendente = null;
            Toast.makeText(this, "Nenhum app de câmera encontrado.", Toast.LENGTH_SHORT).show();
        }
    }

    private void aoReceberFoto(Boolean sucesso) {
        File nova = arquivoFotoPendente;
        arquivoFotoPendente = null;
        if (nova == null) {
            return;
        }
        if (Boolean.TRUE.equals(sucesso) && nova.length() > 0 && arquivosFotos.size() < MAX_FOTOS) {
            arquivosFotos.add(nova);
            int posicao = arquivosFotos.size() - 1;
            carrossel.notificarInserida(posicao); // e mostra a foto recém-tirada
        } else {
            apagar(nova);
        }
    }

    // ------------------------------------------------------------------ carrossel de fotos

    private void configurarCarrossel() {
        carrossel = new CarrosselFotos<>(B.carrossel, arquivosFotos, this::carregarPrevia,
                this::atualizarBotaoCamera);
        carrossel.setTextoVazio("Nenhuma foto tirada");
        carrossel.habilitarLixeira(v -> confirmarExclusaoFoto());
    }

    /** Texto e estado do botão da câmera conforme o limite de fotos. */
    private void atualizarBotaoCamera() {
        int total = arquivosFotos.size();
        boolean cheio = total >= MAX_FOTOS;
        B.btnTirarFoto.setText(cheio ? "LIMITE DE " + MAX_FOTOS + " FOTOS" : "TIRAR FOTO (" + total + "/" + MAX_FOTOS + ")");
        B.btnTirarFoto.setEnabled(!cheio && !enviando);
    }

    /** Usado pelo adapter: mostra a prévia do cache ou a decodifica em segundo plano. */
    private void carregarPrevia(@NonNull File arquivo, @NonNull ItemFotoProgressoBinding pagina) {
        pagina.ivFoto.setTag(arquivo);
        Bitmap emCache = previas.get(arquivo);
        if (emCache != null) {
            pagina.ivFoto.setImageBitmap(emCache);
            pagina.progressFoto.setVisibility(View.GONE);
            return;
        }

        pagina.ivFoto.setImageDrawable(null);
        pagina.progressFoto.setVisibility(View.VISIBLE);
        executor.execute(() -> {
            Bitmap previa = null;
            try {
                previa = carregarBitmap(arquivo, LADO_MAX_PREVIEW);
            } catch (IOException | OutOfMemoryError e) {
                Log.e(TAG, "Falha ao carregar a prévia da foto", e);
            }
            Bitmap resultado = previa;
            runOnUiThread(() -> {
                if (isDestroyed() || !arquivosFotos.contains(arquivo)) {
                    return; // tela fechada ou foto excluída enquanto carregava
                }
                if (resultado == null) {
                    removerFoto(arquivo);
                    Toast.makeText(this, "Não foi possível ler a foto. Tente novamente.", Toast.LENGTH_SHORT).show();
                    return;
                }
                previas.put(arquivo, resultado);
                // A página pode ter sido reaproveitada para outra foto nesse meio tempo.
                if (arquivo.equals(pagina.ivFoto.getTag())) {
                    pagina.ivFoto.setImageBitmap(resultado);
                    pagina.progressFoto.setVisibility(View.GONE);
                }
            });
        });
    }

    private void confirmarExclusaoFoto() {
        int posicao = carrossel.getPaginaAtual();
        if (enviando || posicao < 0 || posicao >= arquivosFotos.size()) {
            return;
        }
        File foto = arquivosFotos.get(posicao);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Excluir foto")
                .setMessage("Deseja excluir esta foto?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) -> removerFoto(foto))
                .show();
    }

    private void removerFoto(File foto) {
        int posicao = arquivosFotos.indexOf(foto);
        if (posicao < 0) {
            return;
        }
        arquivosFotos.remove(posicao);
        previas.remove(foto);
        apagar(foto);
        carrossel.notificarRemovida(posicao); // prévias das demais páginas vêm do cache
    }

    // ------------------------------------------------------------------ validação

    private void aoClicarSalvar() {
        if (enviando) {
            return;
        }

        // 1) Valores preenchidos precisam ser números dentro da faixa aceita.
        boolean valido = true;
        for (Campo campo : campos) {
            campo.layout.setError(null);
            String texto = campo.texto();
            if (texto.isEmpty()) {
                continue;
            }
            Double valor = converter(texto);
            if (valor == null) {
                campo.layout.setError("Valor inválido");
                valido = false;
            } else if (valor < campo.min || valor > campo.max) {
                campo.layout.setError("Entre " + formatar(campo.min) + " e " + formatar(campo.max) + " " + campo.unidade);
                valido = false;
            }
        }
        if (!valido) {
            return;
        }

        // 2) Lista do que ficou em branco.
        List<String> faltando = new ArrayList<>();
        for (Campo campo : campos) {
            if (campo.texto().isEmpty()) {
                faltando.add(campo.nome);
            }
        }
        boolean semMedidas = faltando.size() == campos.size();
        boolean semFotos = arquivosFotos.isEmpty();
        if (semFotos) {
            faltando.add("Foto de progresso");
        }

        if (semMedidas && semFotos) {
            // O backend exige ao menos uma medida ou uma foto: não há o que salvar.
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Registro vazio")
                    .setMessage("Preencha ao menos uma medida ou tire uma foto para salvar o registro.")
                    .setPositiveButton("Voltar", null)
                    .show();
        } else if (!faltando.isEmpty()) {
            mostrarAvisoDadosFaltando(faltando);
        } else {
            enviarRegistro();
        }
    }

    private void mostrarAvisoDadosFaltando(List<String> faltando) {
        DialogDadosFaltandoBinding dialogBinding = DialogDadosFaltandoBinding.inflate(getLayoutInflater());
        dialogBinding.tvListaFaltando.setText("• " + TextUtils.join("\n• ", faltando));
        dialogBinding.deslizarConfirmar.setTexto("Deslize para salvar assim");

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle("Dados não preenchidos")
                .setView(dialogBinding.getRoot())
                .setNegativeButton("Voltar e preencher", null)
                .show();

        dialogBinding.deslizarConfirmar.setOnConfirmarListener(() -> {
            dialogo.dismiss();
            enviarRegistro();
        });
    }

    // ------------------------------------------------------------------ envio

    private void enviarRegistro() {
        definirEnviando(true);

        Double peso = converter(campoPeso.texto());
        Double gordura = converter(campoGordura.texto());
        Double cintura = converter(campoCintura.texto());
        Double braco = converter(campoBraco.texto());
        String obs = B.etObservacao.getText() == null ? "" : B.etObservacao.getText().toString().trim();
        String observacao = obs.isEmpty() ? null : obs;
        List<File> arquivos = new ArrayList<>(arquivosFotos);

        // Compressão das imagens fora da thread principal.
        executor.execute(() -> {
            // Fotos, miniaturas e metadados vão na mesma ordem, como o backend espera.
            List<MultipartBody.Part> fotos = new ArrayList<>();
            List<MultipartBody.Part> thumbs = new ArrayList<>();
            List<RegistroProgressoRequestDto.FotoMetadados> metadados = null;
            int atual = 0;
            try {
                if (!arquivos.isEmpty()) {
                    metadados = new ArrayList<>();
                }
                for (; atual < arquivos.size(); atual++) {
                    Bitmap grande = carregarBitmap(arquivos.get(atual), LADO_MAX_FOTO);
                    Bitmap miniatura = reduzir(grande, LADO_MAX_THUMB);
                    metadados.add(new RegistroProgressoRequestDto.FotoMetadados(grande.getWidth(), grande.getHeight()));
                    String nome = "foto_" + (atual + 1);
                    fotos.add(MultipartBody.Part.createFormData("fotos", nome + ".jpg",
                            RequestBody.create(comprimir(grande), TIPO_JPEG)));
                    thumbs.add(MultipartBody.Part.createFormData("thumbs", nome + "_thumb.jpg",
                            RequestBody.create(comprimir(miniatura), TIPO_JPEG)));
                    // Libera a memória antes da próxima foto.
                    if (miniatura != grande) {
                        miniatura.recycle();
                    }
                    grande.recycle();
                }
            } catch (IOException | OutOfMemoryError e) {
                Log.e(TAG, "Falha ao preparar a foto " + (atual + 1), e);
                int numero = atual + 1;
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    definirEnviando(false);
                    Toast.makeText(this, "Não foi possível preparar a foto " + numero
                            + ". Exclua-a e tire novamente.", Toast.LENGTH_LONG).show();
                });
                return;
            }

            String json = new Gson().toJson(new RegistroProgressoRequestDto(
                    peso, gordura, cintura, braco, observacao, metadados));
            RequestBody dados = RequestBody.create(json, TIPO_JSON);

            runOnUiThread(() -> {
                if (isDestroyed()) return;
                chamarApi(dados, fotos, thumbs);
            });
        });
    }

    private void chamarApi(RequestBody dados, List<MultipartBody.Part> fotos, List<MultipartBody.Part> thumbs) {
        ApiClient.getInstance(this).getAuthApiService()
                .criarRegistroProgresso(dados, fotos, thumbs)
                .enqueue(new Callback<RegistroProgressoResponseDto>() {
                    @Override
                    public void onResponse(Call<RegistroProgressoResponseDto> call,
                                           Response<RegistroProgressoResponseDto> response) {
                        if (isDestroyed()) return;
                        if (response.isSuccessful()) {
                            Toast.makeText(ProgressoActivity.this, "Progresso registrado!", Toast.LENGTH_SHORT).show();
                            finish();
                            return;
                        }
                        definirEnviando(false);
                        Log.e(TAG, "Falha ao salvar progresso: HTTP " + response.code());
                        if (response.code() != 401) { // 401 já redireciona para o login
                            mostrarErroServidor(response.code(), response.errorBody());
                        }
                    }

                    @Override
                    public void onFailure(Call<RegistroProgressoResponseDto> call, Throwable t) {
                        if (isDestroyed()) return;
                        definirEnviando(false);
                        Log.e(TAG, "Erro de rede ao salvar progresso: " + t.getMessage(), t);
                        Toast.makeText(ProgressoActivity.this,
                                "Erro de rede ao salvar. Verifique a conexão e tente novamente.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    /** Mostra a mensagem do backend ({"mensagem": ...} ou {"erros": {campo: msg}}). */
    private void mostrarErroServidor(int codigo, @Nullable ResponseBody corpo) {
        String mensagem = null;
        try {
            if (corpo != null) {
                JsonObject json = JsonParser.parseString(corpo.string()).getAsJsonObject();
                if (json.has("mensagem") && !json.get("mensagem").isJsonNull()) {
                    mensagem = json.get("mensagem").getAsString();
                } else if (json.has("erros") && json.get("erros").isJsonObject()) {
                    List<String> outros = new ArrayList<>();
                    for (Map.Entry<String, JsonElement> erro : json.getAsJsonObject("erros").entrySet()) {
                        String texto = erro.getValue().getAsString();
                        TextInputLayout layout = layoutDoCampo(erro.getKey());
                        if (layout != null) {
                            layout.setError(texto);
                        } else {
                            outros.add(texto);
                        }
                    }
                    mensagem = outros.isEmpty() ? "Corrija os campos destacados." : TextUtils.join("\n", outros);
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "Corpo de erro não reconhecido", e);
        }
        if (mensagem == null) {
            mensagem = "Não foi possível salvar o registro (código " + codigo + ").";
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Erro ao salvar")
                .setMessage(mensagem)
                .setPositiveButton("OK", null)
                .show();
    }

    @Nullable
    private TextInputLayout layoutDoCampo(String chaveApi) {
        if ("observacao".equals(chaveApi)) {
            return B.tilObservacao;
        }
        for (Campo campo : campos) {
            if (campo.chaveApi.equals(chaveApi)) {
                return campo.layout;
            }
        }
        return null;
    }

    private void definirEnviando(boolean valor) {
        enviando = valor;
        B.progressEnvio.setVisibility(valor ? View.VISIBLE : View.GONE);
        B.btnSalvarProgresso.setEnabled(!valor);
        carrossel.setLixeiraHabilitada(!valor);
        B.btnSalvarProgresso.setText(valor ? "SALVANDO..." : "SALVAR REGISTRO");
        atualizarBotaoCamera();
    }

    // ------------------------------------------------------------------ utilitários

    /** Aceita vírgula ou ponto como separador decimal. */
    @Nullable
    private static Double converter(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            double valor = Double.parseDouble(texto.trim().replace(',', '.'));
            return Double.isNaN(valor) || Double.isInfinite(valor) ? null : valor;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatar(double valor) {
        return valor == Math.rint(valor) ? String.valueOf((long) valor) : String.valueOf(valor).replace('.', ',');
    }

    private static void limparErroAoDigitar(TextInputLayout layout) {
        if (layout.getEditText() == null) return;
        layout.getEditText().addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (layout.getError() != null) {
                    layout.setError(null);
                }
            }
        });
    }

    @Nullable
    private static File arquivoSalvo(@Nullable String caminho) {
        if (caminho == null) return null;
        File f = new File(caminho);
        return f.exists() ? f : null;
    }

    private static void apagar(@Nullable File arquivo) {
        if (arquivo != null && arquivo.exists() && !arquivo.delete()) {
            Log.w(TAG, "Não foi possível apagar " + arquivo.getName());
        }
    }

    /** Lê a imagem já reduzida (lado maior <= ladoMax) e na orientação correta (EXIF). */
    private static Bitmap carregarBitmap(File arquivo, int ladoMax) throws IOException {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(arquivo.getAbsolutePath(), limites);
        if (limites.outWidth <= 0 || limites.outHeight <= 0) {
            throw new IOException("Imagem inválida");
        }

        int amostra = 1;
        while (Math.max(limites.outWidth, limites.outHeight) / (amostra * 2) >= ladoMax) {
            amostra *= 2;
        }
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inSampleSize = amostra;
        Bitmap bitmap = BitmapFactory.decodeFile(arquivo.getAbsolutePath(), opcoes);
        if (bitmap == null) {
            throw new IOException("Imagem inválida");
        }
        bitmap = reduzir(bitmap, ladoMax);

        int graus = rotacaoExif(arquivo);
        if (graus != 0) {
            Matrix matriz = new Matrix();
            matriz.postRotate(graus);
            Bitmap girado = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matriz, true);
            if (girado != bitmap) {
                bitmap.recycle();
            }
            bitmap = girado;
        }
        return bitmap;
    }

    private static Bitmap reduzir(Bitmap bitmap, int ladoMax) {
        int maior = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (maior <= ladoMax) {
            return bitmap;
        }
        float escala = ladoMax / (float) maior;
        return Bitmap.createScaledBitmap(bitmap,
                Math.max(1, Math.round(bitmap.getWidth() * escala)),
                Math.max(1, Math.round(bitmap.getHeight() * escala)),
                true);
    }

    private static int rotacaoExif(File arquivo) {
        try {
            int orientacao = new ExifInterface(arquivo.getAbsolutePath())
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientacao) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }

    private static byte[] comprimir(Bitmap bitmap) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, QUALIDADE_JPEG, saida)) {
            throw new IOException("Falha ao comprimir a imagem");
        }
        return saida.toByteArray();
    }
}
