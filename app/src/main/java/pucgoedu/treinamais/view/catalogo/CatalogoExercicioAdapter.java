package pucgoedu.treinamais.view.catalogo;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pucgoedu.treinamais.databinding.ItemCatalogoExercicioBinding;
import pucgoedu.treinamais.network.dto.CatalogoExercicioResponseDto;

import java.util.Objects;

/**
 * Lista do catálogo. Recebe a lista completa a cada página ({@link #submitList});
 * o DiffUtil compara pelo externalId e só insere as linhas novas.
 * A remoção de repetidos fica no {@link CatalogoViewModel}.
 */
public class CatalogoExercicioAdapter
        extends ListAdapter<CatalogoExercicioResponseDto, CatalogoExercicioAdapter.CatalogoViewHolder> {

    private static final DiffUtil.ItemCallback<CatalogoExercicioResponseDto> DIFF =
            new DiffUtil.ItemCallback<CatalogoExercicioResponseDto>() {
                @Override
                public boolean areItemsTheSame(@NonNull CatalogoExercicioResponseDto antigo,
                                               @NonNull CatalogoExercicioResponseDto novo) {
                    return antigo.getExternalId() != null
                            ? Objects.equals(antigo.getExternalId(), novo.getExternalId())
                            : antigo == novo;
                }

                @Override
                public boolean areContentsTheSame(@NonNull CatalogoExercicioResponseDto antigo,
                                                  @NonNull CatalogoExercicioResponseDto novo) {
                    // O ViewModel reaproveita os mesmos objetos entre páginas.
                    return antigo == novo;
                }
            };

    private final OnExercicioClickListener listener;

    public interface OnExercicioClickListener {
        void onExercicioClick(CatalogoExercicioResponseDto exercicio);
    }

    public CatalogoExercicioAdapter(OnExercicioClickListener listener) {
        super(DIFF);
        this.listener = listener;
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
        CatalogoExercicioResponseDto item = getItem(position);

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
