package pucgoedu.treinamais.view.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Estado de uma carga de dados exibida na tela: carregando, com dados, vazia ou com erro. */
public final class EstadoCarga {

    public enum Status { CARREGANDO, SUCESSO, VAZIO, ERRO }

    @NonNull
    public final Status status;
    /** Texto para VAZIO/ERRO (ou para CARREGANDO, quando a tela mostra um aviso). */
    @Nullable
    public final String mensagem;

    private EstadoCarga(@NonNull Status status, @Nullable String mensagem) {
        this.status = status;
        this.mensagem = mensagem;
    }

    public static EstadoCarga carregando(@Nullable String mensagem) {
        return new EstadoCarga(Status.CARREGANDO, mensagem);
    }

    public static EstadoCarga sucesso() {
        return new EstadoCarga(Status.SUCESSO, null);
    }

    public static EstadoCarga vazio(@NonNull String mensagem) {
        return new EstadoCarga(Status.VAZIO, mensagem);
    }

    public static EstadoCarga erro(@NonNull String mensagem) {
        return new EstadoCarga(Status.ERRO, mensagem);
    }
}
