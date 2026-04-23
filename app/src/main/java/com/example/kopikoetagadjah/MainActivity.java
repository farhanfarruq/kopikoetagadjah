package com.example.kopikoetagadjah;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class MainActivity extends AppCompatActivity {
    private TextInputEditText etUsername, etPassword;
    private Button btnLogin, btnRegister;
    private MaterialButton btnGoogleSignIn;
    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;
    private DatabaseReference mDatabase;

    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    firebaseAuthWithGoogle(account.getIdToken());
                } catch (ApiException e) {
                    Toast.makeText(this, "Google Sign-In gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnGoogleSignIn.setEnabled(true);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("Users");

        // PERBAIKAN: Cek sesi murni dari Firebase Auth, jangan pakai SharedPreferences
        if (mAuth.getCurrentUser() != null) {
            goToDashboard();
            return;
        }

        setContentView(R.layout.activity_main);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);

        btnLogin.setOnClickListener(v -> login());
        btnRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
    }

    private void login() {
        String email = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Email dan password harus diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Masuk...");

        // Pastikan tidak ada sesi lama yang tersangkut sebelum login baru
        if (mAuth.getCurrentUser() != null) {
            mAuth.signOut();
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("MASUK");
                    if (task.isSuccessful()) {
                        goToDashboard();
                    } else {
                        String errMsg = "Login Gagal!";
                        if (task.getException() != null) {
                            String exMsg = task.getException().getMessage();
                            if (exMsg != null) {
                                if (exMsg.contains("no user record") || exMsg.contains("user-not-found")) {
                                    errMsg = "Email tidak terdaftar!";
                                } else if (exMsg.contains("password is invalid") || exMsg.contains("wrong-password")) {
                                    errMsg = "Password salah!";
                                } else if (exMsg.contains("network")) {
                                    errMsg = "Gagal: Periksa koneksi internet!";
                                } else if (exMsg.contains("too-many-requests")) {
                                    errMsg = "Terlalu banyak percobaan, coba lagi nanti.";
                                } else {
                                    errMsg = "Login Gagal! Periksa email/password Anda.";
                                }
                            }
                        }
                        Toast.makeText(this, errMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void signInWithGoogle() {
        btnGoogleSignIn.setEnabled(false);
        // Paksa tampilkan account picker dengan signOut dulu dari GoogleSignInClient
        mGoogleSignInClient.signOut().addOnCompleteListener(this, task -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            googleSignInLauncher.launch(signInIntent);
        });
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    btnGoogleSignIn.setEnabled(true);
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            mDatabase.child(user.getUid()).get()
                                    .addOnSuccessListener(snapshot -> {
                                        if (!snapshot.exists()) {
                                            String nama = user.getDisplayName() != null ? user.getDisplayName() : "Karyawan";
                                            java.util.HashMap<String, Object> data = new java.util.HashMap<>();
                                            data.put("nama", nama);
                                            data.put("email", user.getEmail());
                                            data.put("jam_kerja_masuk", "08:00");
                                            data.put("jam_kerja_keluar", "17:00");
                                            mDatabase.child(user.getUid()).setValue(data);
                                        }
                                        goToDashboard();
                                    })
                                    // PERBAIKAN: Jika DB read gagal, tetap masuk Dashboard
                                    // karena user sudah berhasil login via Google
                                    .addOnFailureListener(e -> goToDashboard());
                        }
                    } else {
                        Toast.makeText(this, "Autentikasi Google gagal.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void goToDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}