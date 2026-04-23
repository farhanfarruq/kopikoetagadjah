package com.example.kopikoetagadjah;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {
    private TextView tvWelcome, tvCurrentTime, tvCurrentDate, tvStatusPresensi, tvStatHadir, tvStatTelat;
    private Button btnPresensiMasuk, btnPresensiKeluar, btnRiwayat, btnProfile, btnIzin, btnLogout;
    private ImageView ivDashboardProfile;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String userId;
    private static final int CAMERA_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        // PERBAIKAN: Ambil UID asli dari auth, hentikan SharedPreferences
        if (currentUser == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        userId = currentUser.getUid();

        initViews();
        updateDateTime();
        new Handler().postDelayed(timerRunnable, 1000);

        btnPresensiMasuk.setOnClickListener(v -> checkPermAndStart("masuk"));
        btnPresensiKeluar.setOnClickListener(v -> checkPermAndStart("keluar"));
        btnRiwayat.setOnClickListener(v -> startActivity(new Intent(this, RiwayatActivity.class)));
        btnProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        btnIzin.setOnClickListener(v -> startActivity(new Intent(this, IzinActivity.class)));
        btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void initViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvCurrentDate = findViewById(R.id.tvCurrentDate);
        tvStatusPresensi = findViewById(R.id.tvStatusPresensi);
        tvStatHadir = findViewById(R.id.tvStatHadir);
        tvStatTelat = findViewById(R.id.tvStatTelat);
        ivDashboardProfile = findViewById(R.id.ivDashboardProfile);
        btnPresensiMasuk = findViewById(R.id.btnPresensiMasuk);
        btnPresensiKeluar = findViewById(R.id.btnPresensiKeluar);
        btnRiwayat = findViewById(R.id.btnRiwayat);
        btnProfile = findViewById(R.id.btnProfile);
        btnIzin = findViewById(R.id.btnIzin);
        btnLogout = findViewById(R.id.btnLogout);
    }

    private void updateUserData() {
        mDatabase.child("Users").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String nama    = snapshot.child("nama").getValue(String.class);
                    String fotoB64 = snapshot.child("foto_profil_b64").getValue(String.class);
                    if (nama != null) tvWelcome.setText("Halo, " + nama + "!");
                    if (fotoB64 != null && !fotoB64.isEmpty()) {
                        // Tampilkan foto profil dari Base64 (tidak butuh Firebase Storage)
                        ProfileActivity.loadBase64IntoImageView(fotoB64, ivDashboardProfile);
                    }
                }
            }
            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(DashboardActivity.this, "Gagal memuat data", Toast.LENGTH_SHORT).show();
            }
        });

        checkPresensiStatus();
        loadStatistik();
    }

    private void loadStatistik() {
        mDatabase.child("presensi").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                int totalHadir = (int) snapshot.getChildrenCount();
                int totalTerlambat = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String status = ds.child("status").getValue(String.class);
                    if ("Terlambat".equals(status)) totalTerlambat++;
                }
                tvStatHadir.setText(String.valueOf(totalHadir));
                tvStatTelat.setText(String.valueOf(totalTerlambat));
            }
            @Override
            public void onCancelled(DatabaseError error) {}
        });
    }

    private void checkPresensiStatus() {
        String todayKey = new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault()).format(new Date());

        mDatabase.child("presensi").child(userId).child(todayKey).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    tvStatusPresensi.setText("Belum Presensi");
                    tvStatusPresensi.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    btnPresensiMasuk.setEnabled(true);
                    btnPresensiKeluar.setEnabled(false);
                } else {
                    String jamKeluar = snapshot.child("jam_keluar").getValue(String.class);
                    if (jamKeluar == null || jamKeluar.isEmpty()) {
                        tvStatusPresensi.setText("Sudah Masuk");
                        tvStatusPresensi.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                        btnPresensiMasuk.setEnabled(false);
                        btnPresensiKeluar.setEnabled(true);
                    } else {
                        tvStatusPresensi.setText("Selesai (Pulang)");
                        tvStatusPresensi.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
                        btnPresensiMasuk.setEnabled(false);
                        btnPresensiKeluar.setEnabled(false);
                    }
                }
            }
            @Override
            public void onCancelled(DatabaseError error) {}
        });
    }

    private void checkPermAndStart(String type) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            Intent intent = new Intent(this, PresensiActivity.class);
            intent.putExtra("type", type);
            startActivity(intent); // PERBAIKAN: Gunakan startActivity biasa agar status kereload di onResume
        }
    }

    private void updateDateTime() {
        tvCurrentTime.setText(new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()));
        tvCurrentDate.setText(new SimpleDateFormat("EEEE, dd MMM yyyy", new Locale("id", "ID")).format(new Date()));
    }

    private Runnable timerRunnable = new Runnable() {
        @Override public void run() { updateDateTime(); new Handler().postDelayed(this, 1000); }
    };

    private void showLogoutDialog() {
        new AlertDialog.Builder(this).setTitle("Logout").setMessage("Yakin ingin keluar?")
                .setPositiveButton("Ya", (d, w) -> {
                    mAuth.signOut();
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                }).setNegativeButton("Batal", null).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUserData(); // Otomatis refresh status saat kembali dari halaman absen
    }
}