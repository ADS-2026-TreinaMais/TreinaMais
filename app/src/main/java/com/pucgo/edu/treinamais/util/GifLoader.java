package com.pucgo.edu.treinamais.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class GifLoader {

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private GifLoader() {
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

        EXECUTOR.execute(() -> {
            Drawable drawable = baixarEDecodificar(urlLimpa, imageView);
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

    private static Drawable baixarEDecodificar(String url, ImageView imageView) {
        Request request = new Request.Builder().url(url).build();
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                return null;
            }
            byte[] bytes = body.bytes();
            if (bytes.length == 0) {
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
}
