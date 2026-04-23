package com.example.kopikoetagadjah;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class RiwayatAdapter extends RecyclerView.Adapter<RiwayatAdapter.ViewHolder> {
    private Context context;
    private List<Presensi> list;

    public RiwayatAdapter(Context context, List<Presensi> list) {
        this.context = context;
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_riwayat, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Presensi p = list.get(position);

        holder.tvTanggal.setText(p.getTanggal());
        holder.tvStatus.setText(p.getStatus());
        holder.tvJamMasuk.setText("Masuk: " + p.getJamMasuk());

        if (p.getJamKeluar() != null && !p.getJamKeluar().isEmpty()) {
            holder.tvJamKeluar.setText("Keluar: " + p.getJamKeluar());
            holder.tvJamKeluar.setVisibility(View.VISIBLE);
        } else {
            holder.tvJamKeluar.setVisibility(View.GONE);
        }

        // PERBAIKAN: Foto disimpan sebagai Base64, bukan URL — decode manual
        loadBase64Image(p.getFotoMasuk(), holder.ivFotoMasuk);
        loadBase64Image(p.getFotoKeluar(), holder.ivFotoKeluar);

        // Lokasi klik → buka Maps
        if (p.getLokasiMasuk() != null && !p.getLokasiMasuk().isEmpty()) {
            holder.tvLokasi.setText("📍 " + p.getLokasiMasuk());
            holder.tvLokasi.setOnClickListener(v -> {
                try {
                    String[] parts = p.getLokasiMasuk().replace("Lat:", "").replace("Long:", "").split(",");
                    String uri = "geo:" + parts[0].trim() + "," + parts[1].trim() +
                            "?q=" + parts[0].trim() + "," + parts[1].trim();
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                    intent.setPackage("com.google.android.apps.maps");
                    if (intent.resolveActivity(context.getPackageManager()) != null) {
                        context.startActivity(intent);
                    } else {
                        context.startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://maps.google.com/?q=" + parts[0].trim() + "," + parts[1].trim())));
                    }
                } catch (Exception e) { e.printStackTrace(); }
            });
        }
    }

    /**
     * Decode Base64 string → Bitmap → ImageView.
     * Sembunyikan ImageView jika string null/kosong/tidak valid.
     */
    private void loadBase64Image(String base64, ImageView imageView) {
        if (base64 == null || base64.isEmpty()) {
            imageView.setVisibility(View.GONE);
            return;
        }
        try {
            byte[] decoded = Base64.decode(base64, Base64.NO_WRAP);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap);
                imageView.setVisibility(View.VISIBLE);
            } else {
                imageView.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            imageView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTanggal, tvStatus, tvJamMasuk, tvJamKeluar, tvLokasi;
        ImageView ivFotoMasuk, ivFotoKeluar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTanggal   = itemView.findViewById(R.id.tvTanggal);
            tvStatus    = itemView.findViewById(R.id.tvStatus);
            tvJamMasuk  = itemView.findViewById(R.id.tvJamMasuk);
            tvJamKeluar = itemView.findViewById(R.id.tvJamKeluar);
            tvLokasi    = itemView.findViewById(R.id.tvLokasi);
            ivFotoMasuk  = itemView.findViewById(R.id.ivFotoMasuk);
            ivFotoKeluar = itemView.findViewById(R.id.ivFotoKeluar);
        }
    }
}