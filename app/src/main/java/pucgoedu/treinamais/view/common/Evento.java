package pucgoedu.treinamais.view.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Valor de uso único publicado por um ViewModel (toast, rolar para o topo, ir para o login...).
 * O LiveData reentrega o último valor quando a tela é recriada (ex.: rotação); com este
 * invólucro a ação só acontece uma vez: {@link #consumir()} devolve null nas chamadas seguintes.
 */
public final class Evento<T> {

    private final T conteudo;
    private boolean consumido;

    public Evento(@NonNull T conteudo) {
        this.conteudo = conteudo;
    }

    /** O conteúdo na primeira chamada; null nas demais. */
    @Nullable
    public synchronized T consumir() {
        if (consumido) {
            return null;
        }
        consumido = true;
        return conteudo;
    }
}
