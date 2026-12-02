package pucgoedu.treinamais.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.Cache;
import okhttp3.CacheControl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Carrega GIFs demonstrativos (CDN da ExerciseDB) com cache em dois níveis:
 * memória (LruCache dos bytes, vale enquanto o app está aberto) e disco (cache HTTP do OkHttp,
 * sobrevive a reinícios). Assim cada GIF é baixado uma única vez por aparelho e continua
 * disponível offline ou com a CDN fora do ar.
 */
public final class GifLoader {

    private static final String PASTA_CACHE_DISCO = "gifs_exercicios";
    private static final long TAMANHO_CACHE_DISCO = 50L * 1024 * 1024;   // 50 MB
    private static final int TAMANHO_CACHE_MEMORIA = 8 * 1024 * 1024;    // 8 MB
    // Os GIFs da ExerciseDB não mudam; forçamos validade longa mesmo que a CDN não envie Cache-Control.
    private static final String CACHE_CONTROL_FORCADO = "public, max-age=" + TimeUnit.DAYS.toSeconds(30);

    private static final LruCache<String, byte[]> CACHE_MEMORIA = new LruCache<String, byte[]>(TAMANHO_CACHE_MEMORIA) {
        @Override
        protected int sizeOf(String key, byte[] value) {
            return value.length;
        }
    };

    private static volatile OkHttpClient httpClient;

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private GifLoader() {
    }

    private static OkHttpClient obterCliente(Context context) {
        if (httpClient == null) {
            synchronized (GifLoader.class) {
                if (httpClient == null) {
                    Cache cacheDisco = new Cache(
                            new File(context.getCacheDir(), PASTA_CACHE_DISCO),
                            TAMANHO_CACHE_DISCO
                    );
                    httpClient = new OkHttpClient.Builder()
                            .connectTimeout(10, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS)
                            .cache(cacheDisco)
                            .addNetworkInterceptor(chain -> {
                                Response resposta = chain.proceed(chain.request());
                                if (!resposta.isSuccessful()) {
                                    return resposta;
                                }
                                return resposta.newBuilder()
                                        .removeHeader("Pragma")
                                        .header("Cache-Control", CACHE_CONTROL_FORCADO)
                                        .build();
                            })
                            .build();
                }
            }
        }
        return httpClient;
    }

    public static void carregar(String url, ImageView imageView, ProgressBar progressBar, TextView tvErro) {
        if (url == null || url.trim().isEmpty()) {
            imageView.setVisibility(View.GONE);
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (tvErro != null) tvErro.setVisibility(View.GONE);
            return;
        }

        String urlLimpa = url.trim();
        imageView.setTag(urlLimpa);
        imageView.setImageDrawable(null);
        imageView.setVisibility(View.VISIBLE);
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (tvErro != null) tvErro.setVisibility(View.GONE);

        Context appContext = imageView.getContext().getApplicationContext();
        EXECUTOR.execute(() -> {
            Drawable drawable = baixarEDecodificar(appContext, urlLimpa, imageView);
            MAIN_HANDLER.post(() -> {
                if (!urlLimpa.equals(imageView.getTag())) {
                    return;
                }
                if (progressBar != null) progressBar.setVisibility(View.GONE);

                if (drawable != null) {
                    imageView.setImageDrawable(drawable);
                    // API 28+ reproduz o GIF animado nativamente.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                            && drawable instanceof AnimatedImageDrawable) {
                        ((AnimatedImageDrawable) drawable).start();
                    }
                } else {
                    imageView.setVisibility(View.GONE);
                    if (tvErro != null) {
                        tvErro.setText("Não foi possível carregar o GIF demonstrativo.");
                        tvErro.setVisibility(View.VISIBLE);
                    }
                }
            });
        });
    }

    private static Drawable baixarEDecodificar(Context context, String url, ImageView imageView) {
        try {
            byte[] bytes = obterBytes(context, url);
            if (bytes == null || bytes.length == 0) {
                return null;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.Source source = ImageDecoder.createSource(ByteBuffer.wrap(bytes));
                return ImageDecoder.decodeDrawable(source);
            }

            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            return bitmap != null ? new BitmapDrawable(imageView.getResources(), bitmap) : null;
        } catch (Exception e) {
            return null;
        }
    }

    // Memória → disco/rede (OkHttp decide) → em caso de falha de rede, cache de disco mesmo expirado.
    private static byte[] obterBytes(Context context, String url) throws IOException {
        byte[] emMemoria = CACHE_MEMORIA.get(url);
        if (emMemoria != null) {
            return emMemoria;
        }

        OkHttpClient cliente = obterCliente(context);
        byte[] bytes;
        try {
            bytes = executar(cliente, new Request.Builder().url(url).build());
        } catch (IOException semRede) {
            bytes = executar(cliente, new Request.Builder()
                    .url(url)
                    .cacheControl(CacheControl.FORCE_CACHE)
                    .build());
        }

        if (bytes != null && bytes.length > 0) {
            CACHE_MEMORIA.put(url, bytes);
        }
        return bytes;
    }

    private static byte[] executar(OkHttpClient cliente, Request request) throws IOException {
        try (Response response = cliente.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                return null;
            }
            return body.bytes();
        }
    }
}
