package com.example.kopikoetagadjah;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public class IzinActivity extends AppCompatActivity {
    private TextView tvTanggalIzin;
    private Spinner spTipeIzin;
    private TextInputEditText etAlasan;
    private Button btnAjukan;
    private DatabaseReference mDatabase;
    private String userId;
    private Calendar calendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_izin);

        mDatabase = FirebaseDatabase.getInstance("https://kopikoetagadjah-default-rtdb.asia-southeast1.firebasedatabase.app").getReference();
        // PERBAIKAN: Pakai FirebaseAuth bukan SharedPreferences
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { finish(); return; }
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        calendar = Calendar.getInstance();

        tvTanggalIzin = findViewById(R.id.tvTanggalIzin);
        spTipeIzin = findViewById(R.id.spTipeIzin);
        etAlasan = findViewById(R.id.etAlasan);
        btnAjukan = findViewById(R.id.btnAjukanIzin);

        String[] tipe = {"Sakit", "Izin", "Cuti"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, tipe);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTipeIzin.setAdapter(adapter);

        updateLabel();

        tvTanggalIzin.setOnClickListener(v -> {
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                calendar.set(Calendar.YEAR, year);
                calendar.set(Calendar.MONTH, month);
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                updateLabel();
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
        });

        btnAjukan.setOnClickListener(v -> ajukanIzin());
    }

    private void updateLabel() {
        tvTanggalIzin.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime()));
    }

    private void ajukanIzin() {
        if (userId == null) {
            Toast.makeText(this, "Sesi tidak valid, silakan login ulang", Toast.LENGTH_SHORT).show();
            return;
        }
        String tanggal = tvTanggalIzin.getText().toString();
        String tipe = spTipeIzin.getSelectedItem().toString();
        String alasan = etAlasan.getText().toString().trim();

        if (alasan.isEmpty()) {
            Toast.makeText(this, "Mohon isi alasan", Toast.LENGTH_SHORT).show();
            return;
        }

        String izinId = mDatabase.child("izin").child(userId).push().getKey();
        HashMap<String, Object> data = new HashMap<>();
        data.put("tanggal", tanggal);
        data.put("tipe", tipe);
        data.put("alasan", alasan);

        mDatabase.child("izin").child(userId).child(izinId).setValue(data);
        Toast.makeText(this, "✅ Pengajuan Berhasil!", Toast.LENGTH_SHORT).show();
        finish();
    }
}