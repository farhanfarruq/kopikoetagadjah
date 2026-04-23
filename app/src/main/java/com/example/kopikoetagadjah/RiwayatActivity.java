package com.example.kopikoetagadjah;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class RiwayatActivity extends AppCompatActivity {
    private RecyclerView rvRiwayat;
    private TextView tvEmpty;
    private RiwayatAdapter adapter;
    private DatabaseReference mDatabase;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_riwayat);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Riwayat Presensi");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference();
        // PERBAIKAN: Pakai FirebaseAuth bukan SharedPreferences
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { finish(); return; }
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        rvRiwayat = findViewById(R.id.rvRiwayat);
        tvEmpty = findViewById(R.id.tvEmpty);
        rvRiwayat.setLayoutManager(new LinearLayoutManager(this));

        loadRiwayat();
    }

    private void loadRiwayat() {
        if (userId == null) return;

        mDatabase.child("presensi").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                List<Presensi> list = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Presensi p = new Presensi();
                    p.setTanggal(ds.child("tanggal").getValue(String.class));
                    p.setJamMasuk(ds.child("jam_masuk").getValue(String.class));
                    p.setJamKeluar(ds.child("jam_keluar").getValue(String.class));
                    p.setStatus(ds.child("status").getValue(String.class));
                    p.setLokasiMasuk(ds.child("lokasi_masuk").getValue(String.class));
                    p.setFotoMasuk(ds.child("foto_masuk").getValue(String.class));
                    p.setFotoKeluar(ds.child("foto_keluar").getValue(String.class));
                    list.add(p);
                }

                if (list.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    rvRiwayat.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    rvRiwayat.setVisibility(View.VISIBLE);
                    adapter = new RiwayatAdapter(RiwayatActivity.this, list);
                    rvRiwayat.setAdapter(adapter);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                tvEmpty.setVisibility(View.VISIBLE);
                tvEmpty.setText("Gagal memuat riwayat");
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}