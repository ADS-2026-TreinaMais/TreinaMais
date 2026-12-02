package pucgoedu.treinamais.view.common;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;

/**
 * Controle "deslize para confirmar": o usuário arrasta o botão circular até o fim da trilha.
 * Soltar antes de {@link #LIMIAR_CONFIRMACAO} faz o botão voltar ao início.
 * Toque simples na trilha não confirma; leitores de tela confirmam com o clique de acessibilidade.
 */
public class DeslizarParaConfirmarView extends View {

    public interface OnConfirmarListener {
        void onConfirmar();
    }

    private static final float LIMIAR_CONFIRMACAO = 0.9f;
    private static final int ALTURA_DP = 56;
    private static final int MARGEM_BOTAO_DP = 4;

    private final Paint paintTrilha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintPreenchimento = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBotao = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSeta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF retangulo = new RectF();
    private final Path seta = new Path();

    private String texto = "Deslize para confirmar";
    private OnConfirmarListener listener;

    private float deslocamento;        // posição do botão: 0 .. deslocamentoMaximo()
    private float toqueInicialX;
    private float deslocamentoInicial;
    private boolean arrastando;
    private boolean confirmado;
    private ValueAnimator animador;

    public DeslizarParaConfirmarView(Context context) {
        this(context, null);
    }

    public DeslizarParaConfirmarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        paintTrilha.setColor(MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorSurfaceContainerHighest, Color.LTGRAY));
        paintPreenchimento.setColor(MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorPrimaryContainer, Color.GRAY));
        paintBotao.setColor(MaterialColors.getColor(this,
                androidx.appcompat.R.attr.colorPrimary, Color.DKGRAY));

        paintSeta.setColor(MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorOnPrimary, Color.WHITE));
        paintSeta.setStyle(Paint.Style.STROKE);
        paintSeta.setStrokeWidth(dp(2.5f));
        paintSeta.setStrokeCap(Paint.Cap.ROUND);
        paintSeta.setStrokeJoin(Paint.Join.ROUND);

        paintTexto.setColor(MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY));
        paintTexto.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 14, getResources().getDisplayMetrics()));
        paintTexto.setTextAlign(Paint.Align.CENTER);
        paintTexto.setFakeBoldText(true);

        setFocusable(true);
        setContentDescription(texto);
    }

    public void setTexto(@NonNull String texto) {
        this.texto = texto;
        setContentDescription(texto);
        invalidate();
    }

    public void setOnConfirmarListener(@Nullable OnConfirmarListener listener) {
        this.listener = listener;
    }

    /** Volta o botão ao início e permite confirmar de novo. */
    public void reiniciar() {
        confirmado = false;
        animarPara(0f, null);
    }

    // ---------------------------------------------------------------- medidas e desenho

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int largura = resolveSize((int) dp(280), widthMeasureSpec);
        int altura = resolveSize((int) dp(ALTURA_DP), heightMeasureSpec);
        setMeasuredDimension(largura, altura);
    }

    private float diametroBotao() {
        return getHeight() - 2 * dp(MARGEM_BOTAO_DP);
    }

    private float deslocamentoMaximo() {
        return Math.max(0f, getWidth() - 2 * dp(MARGEM_BOTAO_DP) - diametroBotao());
    }

    private float progresso() {
        float max = deslocamentoMaximo();
        return max == 0f ? 0f : deslocamento / max;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float raio = h / 2f;
        float margem = dp(MARGEM_BOTAO_DP);
        float diametro = diametroBotao();

        // Trilha
        retangulo.set(0, 0, w, h);
        canvas.drawRoundRect(retangulo, raio, raio, paintTrilha);

        // Parte já percorrida
        float fimPreenchimento = margem + deslocamento + diametro + margem;
        retangulo.set(0, 0, fimPreenchimento, h);
        canvas.drawRoundRect(retangulo, raio, raio, paintPreenchimento);

        // Texto (some à medida que o botão avança)
        paintTexto.setAlpha((int) (255 * Math.max(0f, 1f - progresso() * 1.6f)));
        float centroTextoX = (h + w) / 2f; // centralizado no espaço à direita do botão
        float baseTexto = h / 2f - (paintTexto.descent() + paintTexto.ascent()) / 2f;
        canvas.drawText(texto, centroTextoX, baseTexto, paintTexto);

        // Botão
        float cx = margem + deslocamento + diametro / 2f;
        float cy = h / 2f;
        canvas.drawCircle(cx, cy, diametro / 2f, paintBotao);

        // Seta ">" ou visto "✓" depois de confirmar
        float t = diametro * 0.16f;
        seta.reset();
        if (confirmado) {
            seta.moveTo(cx - t * 1.2f, cy);
            seta.lineTo(cx - t * 0.3f, cy + t);
            seta.lineTo(cx + t * 1.3f, cy - t);
        } else {
            seta.moveTo(cx - t * 0.5f, cy - t);
            seta.lineTo(cx + t * 0.6f, cy);
            seta.lineTo(cx - t * 0.5f, cy + t);
        }
        canvas.drawPath(seta, paintSeta);
    }

    // ---------------------------------------------------------------- toque

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled() || confirmado) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                float margem = dp(MARGEM_BOTAO_DP);
                float inicioBotao = margem + deslocamento;
                float fimBotao = inicioBotao + diametroBotao();
                // Só arrasta se o toque começar sobre o botão (com folga para dedos)
                if (event.getX() < inicioBotao - margem * 2 || event.getX() > fimBotao + margem * 2) {
                    return false;
                }
                if (animador != null) {
                    animador.cancel();
                }
                arrastando = true;
                toqueInicialX = event.getX();
                deslocamentoInicial = deslocamento;
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            case MotionEvent.ACTION_MOVE:
                if (arrastando) {
                    float novo = deslocamentoInicial + (event.getX() - toqueInicialX);
                    deslocamento = Math.max(0f, Math.min(novo, deslocamentoMaximo()));
                    invalidate();
                }
                return arrastando;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!arrastando) {
                    return false;
                }
                arrastando = false;
                getParent().requestDisallowInterceptTouchEvent(false);
                if (event.getActionMasked() == MotionEvent.ACTION_UP && progresso() >= LIMIAR_CONFIRMACAO) {
                    confirmar();
                } else {
                    animarPara(0f, null);
                }
                return true;
            default:
                return false;
        }
    }

    /** Usado por leitores de tela (TalkBack): o clique de acessibilidade confirma. */
    @Override
    public boolean performClick() {
        super.performClick();
        if (isEnabled() && !confirmado) {
            confirmar();
        }
        return true;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(android.widget.Button.class.getName());
        info.setClickable(isEnabled() && !confirmado);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
    }

    private void confirmar() {
        confirmado = true;
        animarPara(deslocamentoMaximo(), () -> {
            if (listener != null) {
                listener.onConfirmar();
            }
        });
    }

    private void animarPara(float alvo, @Nullable Runnable aoTerminar) {
        if (animador != null) {
            animador.cancel();
        }
        animador = ValueAnimator.ofFloat(deslocamento, alvo);
        animador.setDuration(180);
        animador.setInterpolator(new DecelerateInterpolator());
        animador.addUpdateListener(a -> {
            deslocamento = (float) a.getAnimatedValue();
            invalidate();
        });
        if (aoTerminar != null) {
            animador.addListener(new android.animation.AnimatorListenerAdapter() {
                private boolean cancelado;

                @Override
                public void onAnimationCancel(android.animation.Animator animation) {
                    cancelado = true;
                }

                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    if (!cancelado) {
                        aoTerminar.run();
                    }
                }
            });
        }
        animador.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animador != null) {
            animador.cancel();
        }
        super.onDetachedFromWindow();
    }

    private float dp(float valor) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, valor, getResources().getDisplayMetrics());
    }
}
