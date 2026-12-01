package com.pucgo.edu.treinamais.view;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pucgo.edu.treinamais.databinding.ItemExercicioDetalheBinding;
import com.pucgo.edu.treinamais.network.dto.ExercicioResponseDto;

import java.util.ArrayList;
import java.util.List;

public class ExercicioDetalheAdapter extends RecyclerView.Adapter<ExercicioDetalheAdapter.ExercicioViewHolder> {

    private final List<ExercicioResponseDto> exercicios = new ArrayList<>();
    private final OnExercicioClickListener listener;

    public interface OnExercicioClickListener {
        void onExercicioClick(ExercicioResponseDto exercicio);
    }

    public ExercicioDetalheAdapter(OnExercicioClickListener listener) {
        this.listener = listener;
    }

    public void setExercicios(List<ExercicioResponseDto> novos) {
        exercicios.clear();
        if (novos != null) {
            exercicios.addAll(novos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExercicioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExercicioDetalheBinding binding = ItemExercicioDetalheBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ExercicioViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ExercicioViewHolder holder, int position) {
        ExercicioResponseDto ex = exercicios.get(position);

        holder.binding.tvNomeExercicioDetalhe.setText(
                ex.getNomeExercicio() != null ? ex.getNomeExercicio() : "Exercício"
        );

        StringBuilder resumo = new StringBuilder();
        if (ex.getSeries() != null) {
            resumo.append(ex.getSeries()).append("x ");
        }
        if (ex.getRepeticoes() != null && !ex.getRepeticoes().trim().isEmpty()) {
            resumo.append(ex.getRepeticoes().trim());
        }
        if (ex.getCarga() != null && !ex.getCarga().trim().isEmpty()) {
            resumo.append(" • Carga: ").append(ex.getCarga().trim());
        }
        if (ex.getDescansoSegundos() != null) {
            resumo.append(" • Descanso: ").append(ex.getDescansoSegundos()).append("s");
        }
        holder.binding.tvSerieRepExercicioDetalhe.setText(resumo.toString().trim());

        if (ex.getObservacoes() != null && !ex.getObservacoes().trim().isEmpty()) {
            holder.binding.tvObsExercicioDetalhe.setText("Obs: " + ex.getObservacoes().trim());
            holder.binding.tvObsExercicioDetalhe.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvObsExercicioDetalhe.setVisibility(View.GONE);
        }

        boolean temMidiaOuInstrucao = temTexto(ex.getGifUrl()) || temTexto(ex.getInstrucoes());
        holder.binding.tvHintDemonstracao.setVisibility(temMidiaOuInstrucao ? View.VISIBLE : View.GONE);

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) {
                listener.onExercicioClick(ex);
            }
        });
    }

    @Override
    public int getItemCount() {
        return exercicios.size();
    }

    private boolean temTexto(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }

    static class ExercicioViewHolder extends RecyclerView.ViewHolder {

        private final ItemExercicioDetalheBinding binding;

        ExercicioViewHolder(@NonNull ItemExercicioDetalheBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
