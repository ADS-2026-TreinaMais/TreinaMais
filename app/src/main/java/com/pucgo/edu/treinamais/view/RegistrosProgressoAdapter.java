package com.pucgo.edu.treinamais.view;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pucgo.edu.treinamais.databinding.ItemRegistroProgressoBinding;
import com.pucgo.edu.treinamais.network.dto.RegistroProgressoResponseDto;
import com.pucgo.edu.treinamais.util.FormatoProgresso;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Lista do histórico de progresso: cada linha mostra data, tempo decorrido e peso. */
public class RegistrosProgressoAdapter
        extends RecyclerView.Adapter<RegistrosProgressoAdapter.RegistroViewHolder> {

    public interface OnRegistroClickListener {
        void onRegistroClick(@NonNull RegistroProgressoResponseDto registro);
    }

    private final List<RegistroProgressoResponseDto> registros = new ArrayList<>();
    private final OnRegistroClickListener listener;

    public RegistrosProgressoAdapter(@NonNull OnRegistroClickListener listener) {
        this.listener = listener;
    }

    public void setRegistros(List<RegistroProgressoResponseDto> novos) {
        registros.clear();
        if (novos != null) {
            registros.addAll(novos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RegistroViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new RegistroViewHolder(ItemRegistroProgressoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RegistroViewHolder holder, int position) {
        RegistroProgressoResponseDto registro = registros.get(position);
        LocalDate data = FormatoProgresso.lerData(registro.getDataRegistro());

        holder.binding.tvDataRegistroItem.setText(FormatoProgresso.data(data));
        holder.binding.tvTempoDecorridoItem.setText(FormatoProgresso.tempoDecorrido(data));

        String peso = FormatoProgresso.medida(registro.getPesoKg(), "kg");
        holder.binding.tvPesoItem.setText(peso != null ? peso : ""); // sem peso: campo vazio

        holder.binding.getRoot().setOnClickListener(v -> listener.onRegistroClick(registro));
    }

    @Override
    public int getItemCount() {
        return registros.size();
    }

    static class RegistroViewHolder extends RecyclerView.ViewHolder {
        final ItemRegistroProgressoBinding binding;

        RegistroViewHolder(ItemRegistroProgressoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
