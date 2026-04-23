package com.example.kopikoetagadjah;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {
    private ImageView ivProfile;
    private TextInputEditText etEditNama, etEditPass;
    private TextView tvJamMasuk, tvJamKeluar;
    private Button btnUpdate, btnGantiFoto;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private String userId;
    private static final int PICK_IMAGE_REQUEST = 105;
    private static final int STORAGE_PERMISSION_CODE = 106;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        // Tidak lagi pakai Firebase Storage — semua foto disimpan sebagai Base64 di Realtime DB
        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference();

        if (mAuth.getCurrentUser() != null) {
            userId = mAuth.getCurrentUser().getUid();
        } else {
            finish();
            return;
        }

        ivProfile    = findViewById(R.id.ivProfilePicture);
        etEditNama   = findViewById(R.id.etEditNama);
        etEditPass   = findViewById(R.id.etEditPass);
        tvJamMasuk   = findViewById(R.id.tvJamMasukSet);
        tvJamKeluar  = findViewById(R.id.tvJamKeluarSet);
        btnUpdate    = findViewById(R.id.btnUpdateProfile);
        btnGantiFoto = findViewById(R.id.btnChangePhoto);

        loadUserData();

        btnGantiFoto.setOnClickListener(v -> checkStoragePermissionAndPick());
        tvJamMasuk.setOnClickListener(v  -> showTimePicker(tvJamMasuk));
        tvJamKeluar.setOnClickListener(v -> showTimePicker(tvJamKeluar));
        btnUpdate.setOnClickListener(v   -> updateProfile());
    }

    // ─── Runtime permission sesuai versi Android ──────────────────────────────
    private void checkStoragePermissionAndPick() {
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, STORAGE_PERMISSION_CODE);
        } else {
            openImagePicker();
        }
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_CODE
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openImagePicker();
        } else {
            Toast.makeText(this, "Izin akses galeri diperlukan!", Toast.LENGTH_LONG).show();
        }
    }

    // ─── Load data user dari Realtime DB ──────────────────────────────────────
    private void loadUserData() {
        mDatabase.child("Users").child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                String nama      = snapshot.child("nama").getValue(String.class);
                String jamMasuk  = snapshot.child("jam_kerja_masuk").getValue(String.class);
                String jamKeluar = snapshot.child("jam_kerja_keluar").getValue(String.class);
                String fotoB64   = snapshot.child("foto_profil_b64").getValue(String.class);

                if (nama != null)      etEditNama.setText(nama);
                tvJamMasuk.setText(jamMasuk  != null ? jamMasuk  : "08:00");
                tvJamKeluar.setText(jamKeluar != null ? jamKeluar : "17:00");

                // Tampilkan foto profil dari Base64
                if (fotoB64 != null && !fotoB64.isEmpty()) {
                    loadBase64IntoImageView(fotoB64, ivProfile);
                }
            }
            @Override
            public void onCancelled(DatabaseError error) {}
        });
    }

    // ─── Helper: decode Base64 → Bitmap → ImageView ───────────────────────────
    static void loadBase64IntoImageView(String base64, ImageView imageView) {
        try {
            byte[] decodedBytes = Base64.decode(base64, Base64.NO_WRAP);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
            if (bitmap != null) imageView.setImageBitmap(bitmap);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ─── Kompres Bitmap → Base64 ──────────────────────────────────────────────
    private String bitmapToBase64(Bitmap original, int maxW, int maxH, int quality) {
        try {
            int w = original.getWidth();
            int h = original.getHeight();
            float scale = Math.min((float) maxW / w, (float) maxH / h);
            if (scale < 1f) {
                original = Bitmap.createScaledBitmap(original,
                        (int)(w * scale), (int)(h * scale), true);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            original.compress(Bitmap.CompressFormat.JPEG, quality, baos);
            return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private void showTimePicker(TextView target) {
        Calendar cal = Calendar.getInstance();
        new TimePickerDialog(this,
                (view, hour, minute) ->
                        target.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute)),
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
    }

    private void updateProfile() {
        String nama = etEditNama.getText().toString().trim();
        String pass = etEditPass.getText().toString().trim();
        String jamM = tvJamMasuk.getText().toString();
        String jamK = tvJamKeluar.getText().toString();

        if (nama.isEmpty()) {
            Toast.makeText(this, "Nama tidak boleh kosong!", Toast.LENGTH_SHORT).show();
            return;
        }

        HashMap<String, Object> updates = new HashMap<>();
        updates.put("nama", nama);
        updates.put("jam_kerja_masuk", jamM);
        updates.put("jam_kerja_keluar", jamK);

        mDatabase.child("Users").child(userId).updateChildren(updates)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        if (!pass.isEmpty()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                user.updatePassword(pass).addOnCompleteListener(t -> {
                                    Toast.makeText(this,
                                            t.isSuccessful()
                                                    ? "Profil & Password tersimpan!"
                                                    : "Profil tersimpan, password gagal (terlalu lemah/butuh re-login)",
                                            Toast.LENGTH_LONG).show();
                                    finish();
                                });
                                return;
                            }
                        }
                        Toast.makeText(this, "Profil berhasil disimpan!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Gagal Update!", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ─── Pilih foto dari galeri → kompres → simpan Base64 ke DB ───────────────
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGE_REQUEST || resultCode != RESULT_OK || data == null) return;

        try {
            Uri uri = data.getData();
            if (uri == null) {
                Toast.makeText(this, "Gagal memilih gambar.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Decode gambar
            Bitmap bitmap;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                bitmap = ImageDecoder.decodeBitmap(
                        ImageDecoder.createSource(getContentResolver(), uri));
            } else {
                bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
            }

            // Preview langsung
            ivProfile.setImageBitmap(bitmap);

            // Disable tombol & tunjukkan progress
            btnGantiFoto.setEnabled(false);
            btnGantiFoto.setText("Menyimpan...");
            Toast.makeText(this, "Menyimpan foto profil...", Toast.LENGTH_SHORT).show();

            // Kompres ke Base64 (200×200, kualitas 70%) — ukuran ~10–20KB
            String base64 = bitmapToBase64(bitmap, 200, 200, 70);
            if (base64 == null) {
                btnGantiFoto.setEnabled(true);
                btnGantiFoto.setText("Ganti Foto");
                Toast.makeText(this, "Gagal memproses foto.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Simpan ke Realtime Database, bukan Firebase Storage
            mDatabase.child("Users").child(userId).child("foto_profil_b64")
                    .setValue(base64)
                    .addOnCompleteListener(t -> {
                        btnGantiFoto.setEnabled(true);
                        btnGantiFoto.setText("Ganti Foto");
                        if (t.isSuccessful()) {
                            Toast.makeText(this, "✅ Foto profil berhasil diperbarui!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Gagal menyimpan foto ke database.", Toast.LENGTH_SHORT).show();
                        }
                    });

        } catch (Exception e) {
            e.printStackTrace();
            btnGantiFoto.setEnabled(true);
            btnGantiFoto.setText("Ganti Foto");
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}