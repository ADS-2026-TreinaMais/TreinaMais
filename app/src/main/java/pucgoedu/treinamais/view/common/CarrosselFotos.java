package pucgoedu.treinamais.view.common;

import pucgoedu.treinamais.view.progresso.FotosProgressoAdapter;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayoutMediator;
import pucgoedu.treinamais.databinding.ViewCarrosselFotosBinding;

import java.util.List;

/**
 * Liga o layout view_carrossel_fotos.xml: páginas, setas, bolinhas e contador "2/4".
 * As setas somem nas pontas; bolinhas e contador só aparecem com 2 fotos ou mais.
 *
 * @param <T> identificador de cada foto (ver {@link FotosProgressoAdapter})
 */
public class CarrosselFotos<T> {

    private final ViewCarrosselFotosBinding b;
    private final List<T> fotos;
    private final FotosProgressoAdapter<T> adapter;
    @Nullable private final Runnable aoMudar;
    private boolean lixeiraVisivel;

    /**
     * @param fotos   lista exibida (a mesma que a tela altera; avise com notificar*)
     * @param aoMudar chamado após cada atualização dos controles (troca de página, inclusão, exclusão)
     */
    public CarrosselFotos(@NonNull ViewCarrosselFotosBinding binding,
                          @NonNull List<T> fotos,
                          @NonNull FotosProgressoAdapter.CarregadorPrevia<T> carregador,
                          @Nullable Runnable aoMudar) {
        this.b = binding;
        this.fotos = fotos;
        this.aoMudar = aoMudar;
        this.adapter = new FotosProgressoAdapter<>(fotos, carregador);

        b.pagerFotos.setAdapter(adapter);
        new TabLayoutMediator(b.tabDots, b.pagerFotos, (tab, posicao) ->
                tab.setContentDescription("Foto " + (posicao + 1))).attach();
        b.pagerFotos.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                atualizar();
            }
        });
        b.btnFotoAnterior.setOnClickListener(v -> irPara(getPaginaAtual() - 1));
        b.btnFotoProxima.setOnClickListener(v -> irPara(getPaginaAtual() + 1));
    }

    /** Texto mostrado quando não há fotos. */
    public void setTextoVazio(@NonNull String texto) {
        b.tvSemFoto.setText(texto);
    }

    /** Exibe a lixeira e define a ação dela (a foto da página atual é a alvo). */
    public void habilitarLixeira(@NonNull View.OnClickListener aoExcluir) {
        lixeiraVisivel = true;
        b.btnExcluirFoto.setOnClickListener(aoExcluir);
        atualizar();
    }

    public void setLixeiraHabilitada(boolean habilitada) {
        b.btnExcluirFoto.setEnabled(habilitada);
    }

    public int getPaginaAtual() {
        return b.pagerFotos.getCurrentItem();
    }

    public void irPara(int posicao) {
        if (posicao >= 0 && posicao < fotos.size()) {
            b.pagerFotos.setCurrentItem(posicao);
        }
    }

    public void notificarInserida(int posicao) {
        adapter.notifyItemInserted(posicao);
        b.pagerFotos.setCurrentItem(posicao, false);
        atualizar();
    }

    public void notificarRemovida(int posicao) {
        adapter.notifyItemRemoved(posicao);
        // Rebind das demais páginas para atualizar "Foto x de y".
        adapter.notifyItemRangeChanged(0, fotos.size());
        atualizar();
        // O ViewPager2 só ajusta a página atual após o próximo layout.
        b.pagerFotos.post(this::atualizar);
    }

    /** Rebind da página de {@code item} (ex.: a imagem terminou de baixar). */
    public void notificarAlterada(@NonNull T item) {
        int posicao = fotos.indexOf(item);
        if (posicao >= 0) {
            adapter.notifyItemChanged(posicao);
        }
    }

    /** Ajusta visibilidade de páginas, setas, bolinhas, contador e lixeira. */
    public void atualizar() {
        int total = fotos.size();
        boolean temFotos = total > 0;
        boolean varias = total > 1;
        int atual = Math.max(0, Math.min(getPaginaAtual(), total - 1));

        b.tvSemFoto.setVisibility(temFotos ? View.GONE : View.VISIBLE);
        b.pagerFotos.setVisibility(temFotos ? View.VISIBLE : View.GONE);

        b.tvContadorFotos.setVisibility(varias ? View.VISIBLE : View.GONE);
        b.tvContadorFotos.setText((atual + 1) + "/" + total);
        b.btnExcluirFoto.setVisibility(lixeiraVisivel && temFotos ? View.VISIBLE : View.GONE);
        b.barraFotoTopo.setVisibility(varias || (lixeiraVisivel && temFotos) ? View.VISIBLE : View.GONE);

        b.tabDots.setVisibility(varias ? View.VISIBLE : View.GONE);
        b.btnFotoAnterior.setVisibility(varias && atual > 0 ? View.VISIBLE : View.GONE);
        b.btnFotoProxima.setVisibility(varias && atual < total - 1 ? View.VISIBLE : View.GONE);

        if (aoMudar != null) {
            aoMudar.run();
        }
    }
}
