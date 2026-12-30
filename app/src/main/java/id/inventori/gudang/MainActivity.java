package id.inventori.gudang;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.view.Menu;
import android.view.MenuItem;
import android.webkit.*;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> pilihFile;
    private String alamat = "";
    private boolean gagal;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        // window.print() tidak berfungsi di WebView, jadi diteruskan ke Android
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void print() { runOnUiThread(() -> cetak()); }
        }, "AndroidPrint");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                if (gagal) return;
                v.evaluateJavascript("window.print=function(){AndroidPrint.print()}", null);
                if (url.contains("surat_jalan")) cetak();
            }
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (!r.isForMainFrame()) return;
                gagal = true;
                v.loadData("<h3>Tidak bisa terhubung ke server</h3><p>Periksa jaringan, lalu buka menu di kanan atas: "
                        + "Muat ulang atau Pengaturan alamat.</p>", "text/html; charset=utf-8", "utf-8");
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pilihFile != null) pilihFile.onReceiveValue(null);
                pilihFile = cb;
                try {
                    startActivityForResult(p.createIntent(), 1);
                } catch (ActivityNotFoundException e) {
                    pilihFile = null;
                    return false;
                }
                return true;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        String baru = PengaturanActivity.alamatTersimpan(this);
        if (baru.isEmpty()) {
            if (alamat.isEmpty()) {
                alamat = "-";
                bukaPengaturan();
            }
        } else if (!baru.equals(alamat)) {
            alamat = baru;
            muat();
        }
    }

    private void muat() {
        gagal = false;
        web.loadUrl(alamat);
    }

    private void cetak() {
        PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
        pm.print("Dokumen Inventori", web.createPrintDocumentAdapter("dokumen"), new PrintAttributes.Builder().build());
    }

    private void bukaPengaturan() {
        startActivity(new Intent(this, PengaturanActivity.class));
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && pilihFile != null) {
            pilihFile.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            pilihFile = null;
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu m) {
        m.add(0, 1, 0, "Muat ulang");
        m.add(0, 2, 1, "Pengaturan alamat");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem i) {
        if (i.getItemId() == 2) bukaPengaturan();
        else if (alamat.startsWith("http")) {
            if (gagal) muat();
            else web.reload();
        } else Toast.makeText(this, "Alamat web belum diisi", Toast.LENGTH_SHORT).show();
        return true;
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack() && !gagal) web.goBack();
        else super.onBackPressed();
    }
}
