package com.example.kopikoetagadjah;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;

public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText etEmail, etPassword, etNama;
    private MaterialButton btnSubmit;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("Users");

        etEmail = findViewById(R.id.etRegUsername);
        etPassword = findViewById(R.id.etRegPassword);
        etNama = findViewById(R.id.etRegNama);
        btnSubmit = findViewById(R.id.btnRegSubmit);

        btnSubmit.setOnClickListener(v -> {
            if (isLoading) return;

            String email = etEmail.getText().toString().trim();
            String nama = etNama.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || nama.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Semua kolom harus diisi!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!email.contains("@")) {
                Toast.makeText(this, "Format email tidak valid!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(this, "Password minimal 6 karakter!", Toast.LENGTH_SHORT).show();
                return;
            }

            setLoading(true);

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        setLoading(false);
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                String userId = user.getUid();
                                HashMap<String, String> userMap = new HashMap<>();
                                userMap.put("nama", nama);
                                userMap.put("email", email);
                                userMap.put("jam_kerja_masuk", "08:00");
                                userMap.put("jam_kerja_keluar", "17:00");

                                // Fire-and-forget: tulis DB di background, tidak perlu tunggu
                                mDatabase.child(userId).setValue(userMap);

                                // Langsung signOut agar sesi tidak tersimpan → tidak auto-login
                                mAuth.signOut();

                                Toast.makeText(this, "✅ Karyawan \"" + nama + "\" berhasil didaftarkan!", Toast.LENGTH_LONG).show();
                                finish();
                            }
                        } else {
                            String errMsg = task.getException() != null ? task.getException().getMessage() : "Terjadi kesalahan";
                            if (errMsg != null && errMsg.contains("already in use")) {
                                errMsg = "Email sudah terdaftar! Gunakan email lain.";
                            }
                            Toast.makeText(this, "Gagal: " + errMsg, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        btnSubmit.setEnabled(!loading);
        btnSubmit.setText(loading ? "Mendaftarkan..." : "DAFTAR SEKARANG");
    }
}