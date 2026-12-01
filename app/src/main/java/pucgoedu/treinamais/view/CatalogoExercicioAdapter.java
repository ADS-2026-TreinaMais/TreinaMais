package pucgoedu.treinamais.view;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import pucgoedu.treinamais.databinding.ItemCatalogoExercicioBinding;
import pucgoedu.treinamais.network.dto.CatalogoExercicioResponseDto;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CatalogoExercicioAdapter extends RecyclerView.Adapter<CatalogoExercicioAdapter.CatalogoViewHolder> {

    private final List<CatalogoExercicioResponseDto> itens = new ArrayList<>();
    private final OnExercicioClickListener listener;

    public interface OnExercicioClickListener {
        void onExercicioClick(CatalogoExercicioResponseDto exercicio);
    }

    public CatalogoExercicioAdapter(OnExercicioClickListener listener) {
        this.listener = listener;
    }

    public void setItens(List<CatalogoExercicioResponseDto> novosItens) {
        itens.clear();
        if (novosItens != null) {
            itens.addAll(novosItens);
        }
        notifyDataSetChanged();
    }

    public void adicionarItens(List<CatalogoExercicioResponseDto> novosItens) {
        if (novosItens == null || novosItens.isEmpty()) {
            return;
        }
        // Ignora exercícios já exibidos (ex.: troca entre API e cache local no meio da paginação).
        Set<String> idsExistentes = new HashSet<>();
        for (CatalogoExercicioResponseDto item : itens) {
            if (item.getExternalId() != null) {
                idsExistentes.add(item.getExternalId());
            }
        }
        List<CatalogoExercicioResponseDto> inedites = new ArrayList<>();
        for (CatalogoExercicioResponseDto item : novosItens) {
            String id = item.getExternalId();
            if (id == null || idsExistentes.add(id)) {
                inedites.add(item);
            }
        }
        if (inedites.isEmpty()) {
            return;
        }
        int inicio = itens.size();
        itens.addAll(inedites);
        notifyItemRangeInserted(inicio, inedites.size());
    }

    @NonNull
    @Override
    public CatalogoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCatalogoExercicioBinding binding = ItemCatalogoExercicioBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new CatalogoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CatalogoViewHolder holder, int position) {
        CatalogoExercicioResponseDto item = itens.get(position);

        holder.binding.tvNomeExercicioCatalogo.setText(
                item.getNome() != null ? item.getNome() : "Exercício"
        );

        String bodyParts = TextUtils.join(", ", item.getBodyParts());
        String equipments = TextUtils.join(", ", item.getEquipments());
        String detalhes = montarResumo(bodyParts, equipments);
        holder.binding.tvDetalhesExercicioCatalogo.setText(
                detalhes.isEmpty() ? "Sem detalhes" : detalhes
        );

        String targetMuscles = TextUtils.join(", ", item.getTargetMuscles());
        if (!targetMuscles.isEmpty()) {
            holder.binding.tvMusculosExercicioCatalogo.setText("Alvo: " + targetMuscles);
            holder.binding.tvMusculosExercicioCatalogo.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvMusculosExercicioCatalogo.setVisibility(View.GONE);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) {
                listener.onExercicioClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    private String montarResumo(String parteA, String parteB) {
        if (!parteA.isEmpty() && !parteB.isEmpty()) {
            return parteA + " • " + parteB;
        }
        return !parteA.isEmpty() ? parteA : parteB;
    }

    static class CatalogoViewHolder extends RecyclerView.ViewHolder {

        private final ItemCatalogoExercicioBinding binding;

        CatalogoViewHolder(@NonNull ItemCatalogoExercicioBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
