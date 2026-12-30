package id.inventori.gudang;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class PengaturanActivity extends Activity {
    private EditText input;
    private TextView hasil;
    private Button tombolTes;

    static String alamatTersimpan(Context c) {
        return c.getSharedPreferences("app", MODE_PRIVATE).getString("alamat", "");
    }

    // Tambahkan http:// dan garis miring penutup bila belum ada
    private String rapikan() {
        String a = input.getText().toString().trim();
        if (a.isEmpty()) return "";
        if (!a.matches("(?i)^https?://.*")) a = "http://" + a;
        a = a.replaceFirst("(?i)^http", "http");
        return a.endsWith("/") ? a : a + "/";
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(p, p, p, p);

        TextView label = new TextView(this);
        label.setText("Alamat web aplikasi stok\nContoh: http://192.168.1.10/stok/");
        input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(alamatTersimpan(this));
        tombolTes = new Button(this);
        tombolTes.setText("Tes koneksi");
        Button simpan = new Button(this);
        simpan.setText("Simpan dan buka");
        hasil = new TextView(this);

        box.addView(label);
        box.addView(input);
        box.addView(tombolTes);
        box.addView(simpan);
        box.addView(hasil);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);

        tombolTes.setOnClickListener(v -> tes());
        simpan.setOnClickListener(v -> {
            String a = rapikan();
            if (a.isEmpty()) {
                input.setError("Isi alamat web");
                return;
            }
            getSharedPreferences("app", MODE_PRIVATE).edit().putString("alamat", a).apply();
            finish();
        });
    }

    private void tes() {
        final String a = rapikan();
        if (a.isEmpty()) {
            input.setError("Isi alamat web");
            return;
        }
        tombolTes.setEnabled(false);
        hasil.setText("Menghubungi " + a + " ...");
        new Thread(() -> {
            String pesan;
            HttpURLConnection k = null;
            try {
                long mulai = System.currentTimeMillis();
                k = (HttpURLConnection) new URL(a).openConnection();
                k.setConnectTimeout(8000);
                k.setReadTimeout(8000);
                int kode = k.getResponseCode();
                long ms = System.currentTimeMillis() - mulai;
                if (kode >= 400) {
                    pesan = "Server terjangkau, tetapi membalas error HTTP " + kode + ". Periksa folder pada alamat.";
                } else {
                    StringBuilder isi = new StringBuilder();
                    try (BufferedReader r = new BufferedReader(new InputStreamReader(k.getInputStream(), "UTF-8"))) {
                        String baris;
                        while ((baris = r.readLine()) != null && isi.length() < 100000) isi.append(baris);
                    }
                    pesan = isi.indexOf("Inventori") >= 0
                            ? "Berhasil terhubung ke aplikasi stok (" + ms + " ms)."
                            : "Terhubung (HTTP " + kode + "), tetapi halaman ini bukan aplikasi stok. Periksa alamatnya.";
                }
            } catch (Exception e) {
                pesan = "Gagal terhubung: " + e.getMessage();
            } finally {
                if (k != null) k.disconnect();
            }
            final String tampil = pesan;
            runOnUiThread(() -> {
                hasil.setText(tampil);
                tombolTes.setEnabled(true);
            });
        }).start();
    }
}
