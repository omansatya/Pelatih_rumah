package id.pelatih.rumah;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.WindowManager;
import android.webkit.*;
import java.io.*;
import java.net.*;
import org.json.*;

public class MainActivity extends Activity {
  private static final String HALAMAN = "file:///android_asset/index.html";
  private static final String MODEL = "gemini-3.8-flash";
  private static final int GALERI = 1, KAMERA = 2, EKSPOR = 3, IMPOR = 4;
  private WebView web;
  private ValueCallback<Uri[]> tunggu;
  private String isiEkspor;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.setBackgroundColor(getResources().getColor(R.color.latar));
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    web.addJavascriptInterface(new Jembatan(), "HP");
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
        if (url.startsWith(HALAMAN)) return false;
        if (url.startsWith("https://")) {
          try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (ActivityNotFoundException e) { }
        }
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (tunggu != null) tunggu.onReceiveValue(null);
        tunggu = cb;
        try {
          if (p.isCaptureEnabled()) {
            FotoProvider.berkas(MainActivity.this).delete();
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, FotoProvider.URI);
            i.setClipData(ClipData.newRawUri("", FotoProvider.URI));
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(i, KAMERA);
          } else {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, GALERI);
          }
        } catch (ActivityNotFoundException e) {
          tunggu = null;
          cb.onReceiveValue(null);
          js("pesanHP(" + JSONObject.quote("Aplikasi kamera atau galeri tidak ditemukan.") + ")");
        }
        return true;
      }
    });
    web.loadUrl(HALAMAN);
  }

  @Override protected void onActivityResult(int kode, int hasil, Intent data) {
    super.onActivityResult(kode, hasil, data);
    Uri uri = data == null ? null : data.getData();
    if (kode == GALERI || kode == KAMERA) {
      if (tunggu == null) return;
      Uri[] r = null;
      if (hasil == RESULT_OK) {
        if (kode == KAMERA) { if (FotoProvider.berkas(this).length() > 0) r = new Uri[]{FotoProvider.URI}; }
        else if (uri != null) r = new Uri[]{uri};
      }
      tunggu.onReceiveValue(r);
      tunggu = null;
      return;
    }
    if (hasil != RESULT_OK || uri == null) return;
    try {
      if (kode == EKSPOR && isiEkspor != null) {
        OutputStream o = getContentResolver().openOutputStream(uri, "w");
        try { o.write(isiEkspor.getBytes("UTF-8")); } finally { o.close(); }
        js("pesanHP(" + JSONObject.quote("Cadangan tersimpan.") + ")");
      } else if (kode == IMPOR) {
        js("terimaCadangan(" + JSONObject.quote(baca(getContentResolver().openInputStream(uri))) + ")");
      }
    } catch (Exception e) {
      js("pesanHP(" + JSONObject.quote("File tidak bisa dibuka atau ditulis.") + ")");
    }
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("window.kembali?kembali():false", new ValueCallback<String>() {
      @Override public void onReceiveValue(String v) { if (!"true".equals(v)) finish(); }
    });
  }
  @Override protected void onDestroy() { if (web != null) web.destroy(); web = null; super.onDestroy(); }

  private void js(final String kode) {
    runOnUiThread(new Runnable() { @Override public void run() { if (web != null) web.evaluateJavascript(kode, null); } });
  }
  private static String baca(InputStream in) throws IOException {
    if (in == null) return "";
    try {
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      byte[] b = new byte[8192];
      for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 20000000) throw new IOException("terlalu besar"); }
      return o.toString("UTF-8");
    } finally { in.close(); }
  }
  private SharedPreferences pref() { return getSharedPreferences("setelan", MODE_PRIVATE); }

  /** Fungsi yang bisa dipanggil halaman lewat window.HP. */
  class Jembatan {
    private final File data = new File(getFilesDir(), "catatan.json"), baru = new File(getFilesDir(), "catatan.baru");

    @JavascriptInterface public synchronized String muat() throws IOException {
      return data.exists() ? baca(new FileInputStream(data)) : "{}";
    }
    @JavascriptInterface public synchronized boolean simpan(String teks) {
      try {
        new JSONObject(teks);
        FileOutputStream o = new FileOutputStream(baru);
        try { o.write(teks.getBytes("UTF-8")); o.getFD().sync(); } finally { o.close(); }
        return baru.renameTo(data);
      } catch (Exception e) { return false; }
    }
    @JavascriptInterface public void layarNyala(final boolean ya) {
      runOnUiThread(new Runnable() { @Override public void run() {
        if (ya) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
      } });
    }
    @JavascriptInterface public boolean adaKunci() { return pref().getString("kunci", "").length() > 0; }
    @JavascriptInterface public String model() { return pref().getString("model", MODEL); }
    @JavascriptInterface public void setKunci(String k) { pref().edit().putString("kunci", k.trim()).apply(); }
    @JavascriptInterface public void setModel(String m) {
      m = m.trim();
      pref().edit().putString("model", m.matches("[A-Za-z0-9._-]{3,80}") ? m : MODEL).apply();
    }
    @JavascriptInterface public void ekspor(final String teks, final String nama) {
      runOnUiThread(new Runnable() { @Override public void run() {
        isiEkspor = teks;
        buka(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, nama), EKSPOR);
      } });
    }
    @JavascriptInterface public void impor() {
      runOnUiThread(new Runnable() { @Override public void run() {
        buka(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), IMPOR);
      } });
    }
    @JavascriptInterface public void hitungFoto(final int no, final String base64, final String perintah) {
      new Thread(new Runnable() { @Override public void run() {
        js("hasilFoto(" + no + "," + JSONObject.quote(gemini(base64, perintah)) + ")");
      } }).start();
    }
  }
  private void buka(Intent i, int kode) {
    try { startActivityForResult(i, kode); }
    catch (ActivityNotFoundException e) { js("pesanHP(" + JSONObject.quote("Aplikasi pengelola file tidak ditemukan.") + ")"); }
  }

  /** Mengembalikan teks JSON: {items, catatan} atau {galat}. */
  private String gemini(String base64, String perintah) {
    HttpURLConnection c = null;
    try {
      String kunci = pref().getString("kunci", ""), model = pref().getString("model", MODEL);
      if (kunci.length() == 0) return galat("Isi API key Gemini dulu di bawah.");
      JSONArray bagian = new JSONArray()
        .put(new JSONObject().put("inline_data", new JSONObject().put("mime_type", "image/jpeg").put("data", base64)))
        .put(new JSONObject().put("text", perintah));
      String isi = new JSONObject()
        .put("contents", new JSONArray().put(new JSONObject().put("role", "user").put("parts", bagian)))
        .put("generationConfig", new JSONObject().put("responseMimeType", "application/json")).toString();
      c = (HttpURLConnection) new URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent").openConnection();
      c.setConnectTimeout(20000);
      c.setReadTimeout(120000);
      c.setDoOutput(true);
      c.setRequestProperty("Content-Type", "application/json");
      c.setRequestProperty("x-goog-api-key", kunci);
      OutputStream o = c.getOutputStream();
      try { o.write(isi.getBytes("UTF-8")); } finally { o.close(); }
      int kode = c.getResponseCode();
      if (kode == 429) return galat("Kuota Gemini sedang habis. Coba lagi nanti atau catat manual.");
      if (kode == 404) return galat("Model " + model + " tidak ditemukan. Ganti nama modelnya di bawah.");
      if (kode == 400 || kode == 401 || kode == 403) return galat("Gemini menolak permintaan. Periksa API key.");
      if (kode != 200) return galat("Gemini sedang bermasalah (kode " + kode + "). Coba lagi nanti.");
      JSONArray p = new JSONObject(baca(c.getInputStream())).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
      StringBuilder t = new StringBuilder();
      for (int i = 0; i < p.length(); i++) if (!p.getJSONObject(i).optBoolean("thought")) t.append(p.getJSONObject(i).optString("text"));
      return new JSONObject(t.substring(t.indexOf("{"), t.lastIndexOf("}") + 1)).toString();
    } catch (IOException e) {
      return galat("Tidak tersambung. Periksa internet, lalu coba lagi.");
    } catch (Exception e) {
      return galat("Hasilnya tidak terbaca. Coba hitung lagi.");
    } finally { if (c != null) c.disconnect(); }
  }
  private static String galat(String m) { return "{\"galat\":" + JSONObject.quote(m) + "}"; }
}
