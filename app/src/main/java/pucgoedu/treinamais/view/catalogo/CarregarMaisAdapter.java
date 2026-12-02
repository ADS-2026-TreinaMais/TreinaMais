package pucgoedu.treinamais.view.catalogo;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import pucgoedu.treinamais.databinding.ItemCarregarMaisBinding;

/**
 * Rodapé com o botão CARREGAR MAIS, usado num ConcatAdapter depois da lista do catálogo.
 * Tem 0 ou 1 item, conforme ainda haja páginas para carregar.
 */
public class CarregarMaisAdapter extends RecyclerView.Adapter<CarregarMaisAdapter.RodapeViewHolder> {

    private final Runnable aoClicar;
    private boolean visivel;
    private boolean carregando;

    public CarregarMaisAdapter(@NonNull Runnable aoClicar) {
        this.aoClicar = aoClicar;
    }

    public void setVisivel(boolean visivel) {
        if (this.visivel == visivel) {
            return;
        }
        this.visivel = visivel;
        if (visivel) {
            notifyItemInserted(0);
        } else {
            notifyItemRemoved(0);
        }
    }

    /** Desabilita o botão enquanto a próxima página está sendo buscada. */
    public void setCarregando(boolean carregando) {
        if (this.carregando == carregando) {
            return;
        }
        this.carregando = carregando;
        if (visivel) {
            notifyItemChanged(0);
        }
    }

    @NonNull
    @Override
    public RodapeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new RodapeViewHolder(ItemCarregarMaisBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RodapeViewHolder holder, int position) {
        holder.binding.btnCarregarMais.setEnabled(!carregando);
        holder.binding.btnCarregarMais.setOnClickListener(v -> aoClicar.run());
    }

    @Override
    public int getItemCount() {
        return visivel ? 1 : 0;
    }

    static class RodapeViewHolder extends RecyclerView.ViewHolder {
        final ItemCarregarMaisBinding binding;

        RodapeViewHolder(ItemCarregarMaisBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
