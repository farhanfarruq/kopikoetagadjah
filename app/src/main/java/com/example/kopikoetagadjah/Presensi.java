package com.example.kopikoetagadjah;

public class Presensi {
    private int id;
    private String userId; // PERBAIKAN: Ubah dari int ke String
    private String tanggal;
    private String jamMasuk;
    private String jamKeluar;
    private String fotoMasuk;
    private String fotoKeluar;
    private String status;
    private String lokasiMasuk;
    private String lokasiKeluar;

    public Presensi() {}

    public Presensi(int id, String userId, String tanggal, String jamMasuk, String jamKeluar,
                    String fotoMasuk, String fotoKeluar, String status,
                    String lokasiMasuk, String lokasiKeluar) {
        this.id = id;
        this.userId = userId;
        this.tanggal = tanggal;
        this.jamMasuk = jamMasuk;
        this.jamKeluar = jamKeluar;
        this.fotoMasuk = fotoMasuk;
        this.fotoKeluar = fotoKeluar;
        this.status = status;
        this.lokasiMasuk = lokasiMasuk;
        this.lokasiKeluar = lokasiKeluar;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTanggal() { return tanggal; }
    public void setTanggal(String tanggal) { this.tanggal = tanggal; }

    public String getJamMasuk() { return jamMasuk; }
    public void setJamMasuk(String jamMasuk) { this.jamMasuk = jamMasuk; }

    public String getJamKeluar() { return jamKeluar; }
    public void setJamKeluar(String jamKeluar) { this.jamKeluar = jamKeluar; }

    public String getFotoMasuk() { return fotoMasuk; }
    public void setFotoMasuk(String fotoMasuk) { this.fotoMasuk = fotoMasuk; }

    public String getFotoKeluar() { return fotoKeluar; }
    public void setFotoKeluar(String fotoKeluar) { this.fotoKeluar = fotoKeluar; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLokasiMasuk() { return lokasiMasuk; }
    public void setLokasiMasuk(String lokasiMasuk) { this.lokasiMasuk = lokasiMasuk; }

    public String getLokasiKeluar() { return lokasiKeluar; }
    public void setLokasiKeluar(String lokasiKeluar) { this.lokasiKeluar = lokasiKeluar; }
}