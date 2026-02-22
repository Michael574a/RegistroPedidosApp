package com.example.registropedidosapp;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PedidoAdapter extends RecyclerView.Adapter<PedidoAdapter.PedidoViewHolder> {

    private List<PedidoDTO> listaPedidos;

    public PedidoAdapter(List<PedidoDTO> listaPedidos) {
        this.listaPedidos = listaPedidos;
    }

    @NonNull
    @Override
    public PedidoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pedido, parent, false);
        return new PedidoViewHolder(view);
    }

    @Override
    public int getItemCount() {
        return listaPedidos.size();
    }

    public static class PedidoViewHolder extends RecyclerView.ViewHolder {
        TextView tvCliente, tvEstado;
        public PedidoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCliente = itemView.findViewById(R.id.txtCliente);
            tvEstado = itemView.findViewById(R.id.txtEstado);
        }
    }
    // Dentro de PedidoAdapter.java, modifica el método onBindViewHolder:

    @Override
    public void onBindViewHolder(@NonNull PedidoViewHolder holder, int position) {PedidoDTO pedido = listaPedidos.get(position);
        holder.tvCliente.setText(pedido.getNombre_cliente());
        holder.tvEstado.setText("Estado: " + pedido.getEstado());


        holder.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(v.getContext(), DetallePedidoActivity.class);
            // Pasamos todos los datos necesarios
            intent.putExtra("nombre", pedido.getNombre_cliente());
            intent.putExtra("telefono", pedido.getTelefono());
            intent.putExtra("direccion", pedido.getDireccion());
            intent.putExtra("detalle", pedido.getDetalle());
            intent.putExtra("pago", pedido.getTipo_pago());
            intent.putExtra("latitud", pedido.getLatitud());
            intent.putExtra("longitud", pedido.getLongitud());
            intent.putExtra("foto", pedido.getFoto_path());
            intent.putExtra("fecha", pedido.getFecha());
            v.getContext().startActivity(intent);
        });

        if (pedido.getEstado().equals("Sincronizado")) {
            holder.tvEstado.setTextColor(Color.GREEN);
        } else if (pedido.getEstado().equals("Error")) {
            holder.tvEstado.setTextColor(Color.RED);
        } else {
            holder.tvEstado.setTextColor(Color.GRAY);
        }
    }
}