package com.pucgo.edu.treinamais.view;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pucgo.edu.treinamais.databinding.ItemExercicioFormBinding;
import com.pucgo.edu.treinamais.network.dto.ExercicioRequestDto;

import java.util.List;

public class ExercicioFormAdapter extends RecyclerView.Adapter<ExercicioFormAdapter.ExercicioFormViewHolder> {

    private final List<ExercicioRequestDto> exercicios;
    private final Listener listener;

    public interface Listener {
        void onEditar(int position);
        void onRemover(int position);
    }

    public ExercicioFormAdapter(List<ExercicioRequestDto> exercicios, Listener listener) {
        this.exercicios = exercicios;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExercicioFormViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExercicioFormBinding binding = ItemExercicioFormBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ExercicioFormViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ExercicioFormViewHolder holder, int position) {
        ExercicioRequestDto ex = exercicios.get(position);

        holder.binding.tvNomeExercicioForm.setText(
                (position + 1) + ". " + (ex.getNomeExercicio() != null ? ex.getNomeExercicio() : "Exercício")
        );

        StringBuilder resumo = new StringBuilder();
        resumo.append(ex.getSeries() != null ? ex.getSeries() : 3)
                .append("x ")
                .append(ex.getRepeticoes() != null ? ex.getRepeticoes() : "10-12");
        if (ex.getCarga() != null && !ex.getCarga().trim().isEmpty()) {
            resumo.append(" • ").append(ex.getCarga().trim());
        }
        if (ex.getDescansoSegundos() != null) {
            resumo.append(" • ").append(ex.getDescansoSegundos()).append("s");
        }
        holder.binding.tvResumoExercicioForm.setText(resumo.toString());

        boolean doCatalogo = (ex.getExercicioExternoId() != null && !ex.getExercicioExternoId().trim().isEmpty())
                || (ex.getGifUrl() != null && !ex.getGifUrl().trim().isEmpty());
        holder.binding.tvOrigemExercicioForm.setVisibility(doCatalogo ? View.VISIBLE : View.GONE);

        holder.binding.getRoot().setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onEditar(pos);
            }
        });

        holder.binding.btnRemoverExercicioForm.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onRemover(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return exercicios.size();
    }

    static class ExercicioFormViewHolder extends RecyclerView.ViewHolder {

        private final ItemExercicioFormBinding binding;

        ExercicioFormViewHolder(@NonNull ItemExercicioFormBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
