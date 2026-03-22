package epsevg.edu.setupandroidstudio;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MunicipioAdapter extends RecyclerView.Adapter<MunicipioAdapter.ViewHolder> {

    // Cada elemento es un array [nombre, codigoPostal]
    private final List<String[]> municipios;

    public MunicipioAdapter(List<String[]> municipios) {
        this.municipios = municipios;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_municipio, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String[] municipio = municipios.get(position);
        holder.tvNombre.setText(municipio[0]);
        holder.tvCP.setText("CP: " + municipio[1]);
    }

    @Override
    public int getItemCount() {
        return municipios.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvCP;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvCP     = itemView.findViewById(R.id.tvCP);
        }
    }
}
