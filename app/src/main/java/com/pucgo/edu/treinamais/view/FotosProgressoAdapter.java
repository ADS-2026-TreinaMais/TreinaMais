package com.pucgo.edu.treinamais.view;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pucgo.edu.treinamais.databinding.ItemFotoProgressoBinding;

import java.util.List;

/**
 * Páginas do carrossel de fotos de progresso (ViewPager2).
 * {@code T} identifica a foto: um arquivo local no formulário, o id da foto no histórico.
 * A obtenção das imagens fica a cargo de quem cria o adapter ({@link CarregadorPrevia}).
 */
public class FotosProgressoAdapter<T> extends RecyclerView.Adapter<FotosProgressoAdapter.FotoViewHolder> {

    public interface CarregadorPrevia<T> {
        /** Exibe a foto {@code item} na página (pode ser assíncrono). */
        void carregar(@NonNull T item, @NonNull ItemFotoProgressoBinding pagina);
    }

    private final List<T> fotos;
    private final CarregadorPrevia<T> carregador;

    /** {@code fotos} é a lista da tela; avise o adapter (notify*) quando ela mudar. */
    public FotosProgressoAdapter(@NonNull List<T> fotos, @NonNull CarregadorPrevia<T> carregador) {
        this.fotos = fotos;
        this.carregador = carregador;
        setHasStableIds(true);
    }

    @NonNull
    @Override
    public FotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new FotoViewHolder(ItemFotoProgressoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull FotoViewHolder holder, int position) {
        T item = fotos.get(position);
        holder.binding.ivFoto.setContentDescription(
                "Foto de progresso " + (position + 1) + " de " + fotos.size());
        holder.binding.tvErroFoto.setVisibility(android.view.View.GONE);
        holder.binding.getRoot().setOnClickListener(null);
        holder.binding.getRoot().setClickable(false);
        carregador.carregar(item, holder.binding);
    }

    @Override
    public int getItemCount() {
        return fotos.size();
    }

    @Override
    public long getItemId(int position) {
        return fotos.get(position).hashCode();
    }

    static class FotoViewHolder extends RecyclerView.ViewHolder {
        final ItemFotoProgressoBinding binding;

        FotoViewHolder(ItemFotoProgressoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
