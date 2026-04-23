package com.example.kopikoetagadjah;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class PresensiActivity extends AppCompatActivity {
    private ImageView ivPreview;
    private TextView tvTitle, tvDateTime, tvLocation, tvInfo;
    private Button btnAmbilFoto, btnSubmit, btnBatal;
    private DatabaseReference mDatabase;
    private String presensiType;
    private Bitmap capturedBitmap = null;
    private String userId;
    private FusedLocationProviderClient fusedLocationClient;
    private String currentLocation = null;
    private static final int CAMERA_REQUEST_CODE = 101;
    private static final int LOCATION_PERMISSION_CODE = 102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_presensi);

        Spinner spinnerShift = findViewById(R.id.spinnerShiftPresensi);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.shift_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerShift.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) finish();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        presensiType = getIntent().getStringExtra("type");

        ivPreview = findViewById(R.id.ivPreview);
        tvTitle = findViewById(R.id.tvTitle);
        tvDateTime = findViewById(R.id.tvDateTime);
        tvLocation = findViewById(R.id.tvLocation);
        tvInfo = findViewById(R.id.tvInfo);
        btnAmbilFoto = findViewById(R.id.btnAmbilFoto);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnBatal = findViewById(R.id.btnBatal);

        if ("masuk".equals(presensiType)) {
            tvTitle.setText("Absen Masuk");
            tvInfo.setText("Foto selfie di lokasi kerja.");
        } else {
            tvTitle.setText("Absen Pulang");
            tvInfo.setText("Hati-hati di jalan!");
        }

        tvDateTime.setText(new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date()));
        btnSubmit.setEnabled(false);

        btnAmbilFoto.setOnClickListener(v -> openCamera());
        btnSubmit.setOnClickListener(v -> submitPresensi());
        btnBatal.setOnClickListener(v -> finish());

        getLocationFast();
    }

    @SuppressLint("MissingPermission")
    private void getLocationFast() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_CODE);
            return;
        }
        tvLocation.setText("Mencari lokasi akurat...");
        CancellationTokenSource tokenSource = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) updateLocationUI(location);
                    else tvLocation.setText("Lokasi tidak ditemukan, pastikan GPS menyala.");
                })
                .addOnFailureListener(e -> tvLocation.setText("Lokasi Gagal: Cek GPS/Internet"));
    }

    private void updateLocationUI(Location location) {
        currentLocation = "Lat: " + location.getLatitude() + ", Long: " + location.getLongitude();
        tvLocation.setText("📍 " + currentLocation);
        if (capturedBitmap != null) btnSubmit.setEnabled(true);
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(intent, CAMERA_REQUEST_CODE);
        } else {
            Toast.makeText(this, "Kamera tidak tersedia", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            capturedBitmap = (Bitmap) data.getExtras().get("data");
            ivPreview.setImageBitmap(capturedBitmap);
            ivPreview.setVisibility(View.VISIBLE);
            if (currentLocation != null) btnSubmit.setEnabled(true);
            else Toast.makeText(this, "Tunggu info lokasi muncul...", Toast.LENGTH_SHORT).show();
        }
    }

    private void submitPresensi() {
        if (currentLocation == null || userId == null || capturedBitmap == null) {
            Toast.makeText(this, "Lengkapi foto dan tunggu lokasi!", Toast.LENGTH_SHORT).show();
            return;
        }

        setSubmitLoading(true);

        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String todayKey = today.replace("-", "_");

        // Kompres bitmap → Base64 (gratis, tidak pakai Firebase Storage)
        String fotoBase64 = bitmapToBase64(capturedBitmap, 640, 480, 60);
        if (fotoBase64 == null) {
            setSubmitLoading(false);
            Toast.makeText(this, "Gagal memproses foto, coba lagi.", Toast.LENGTH_SHORT).show();
            return;
        }

        simpanPresensi(time, today, todayKey, fotoBase64);
    }

    /**
     * Konversi Bitmap ke string Base64 dengan kompresi.
     * Maks ukuran: maxW x maxH piksel, kualitas JPEG: quality (0-100).
     */
    private String bitmapToBase64(Bitmap original, int maxW, int maxH, int quality) {
        try {
            // Scale down kalau gambar terlalu besar
            int w = original.getWidth();
            int h = original.getHeight();
            float scale = Math.min((float) maxW / w, (float) maxH / h);
            if (scale < 1f) {
                int newW = (int) (w * scale);
                int newH = (int) (h * scale);
                original = Bitmap.createScaledBitmap(original, newW, newH, true);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            original.compress(Bitmap.CompressFormat.JPEG, quality, baos);
            byte[] bytes = baos.toByteArray();
            return Base64.encodeToString(bytes, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private void simpanPresensi(String time, String today, String todayKey, String fotoBase64) {
        DatabaseReference presensiRef = mDatabase.child("presensi").child(userId).child(todayKey);

        if ("masuk".equals(presensiType)) {
            String status = isLate(time, "08:00") ? "Terlambat" : "Tepat Waktu";

            // Cek apakah sudah absen hari ini menggunakan .get() (modern API)
            presensiRef.get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            setSubmitLoading(false);
                            Toast.makeText(PresensiActivity.this, "Sudah presensi masuk hari ini!", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            // Belum absen, simpan data
                            HashMap<String, Object> data = new HashMap<>();
                            data.put("tanggal", today);
                            data.put("jam_masuk", time);
                            data.put("lokasi_masuk", currentLocation);
                            data.put("foto_masuk", fotoBase64);
                            data.put("status", status);
                            data.put("jam_keluar", "");
                            data.put("lokasi_keluar", "");
                            data.put("foto_keluar", "");

                            // Fire-and-forget: tidak perlu tunggu callback DB
                            presensiRef.setValue(data);
                            setSubmitLoading(false);
                            Toast.makeText(PresensiActivity.this, "✅ Absen Masuk Berhasil! (" + status + ")", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    })
                    .addOnFailureListener(e -> {
                        // DB tidak bisa dibaca (masalah koneksi/URL) — tetap coba simpan
                        HashMap<String, Object> data = new HashMap<>();
                        data.put("tanggal", today);
                        data.put("jam_masuk", time);
                        data.put("lokasi_masuk", currentLocation);
                        data.put("foto_masuk", fotoBase64);
                        data.put("status", status);
                        data.put("jam_keluar", "");
                        data.put("lokasi_keluar", "");
                        data.put("foto_keluar", "");

                        presensiRef.setValue(data);
                        setSubmitLoading(false);
                        Toast.makeText(PresensiActivity.this, "✅ Absen Masuk Tersimpan! (" + status + ")", Toast.LENGTH_SHORT).show();
                        finish();
                    });
        } else {
            HashMap<String, Object> updateData = new HashMap<>();
            updateData.put("jam_keluar", time);
            updateData.put("lokasi_keluar", currentLocation);
            updateData.put("foto_keluar", fotoBase64);

            // Fire-and-forget
            presensiRef.updateChildren(updateData);
            setSubmitLoading(false);
            Toast.makeText(this, "✅ Absen Pulang Berhasil!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }


    private void setSubmitLoading(boolean loading) {
        btnSubmit.setEnabled(!loading);
        btnSubmit.setText(loading ? "Menyimpan..." : "Simpan Absen");
    }

    private boolean isLate(String jamMasuk, String batasMasuk) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            return sdf.parse(jamMasuk).after(sdf.parse(batasMasuk));
        } catch (Exception e) { return false; }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            getLocationFast();
        }
    }
}