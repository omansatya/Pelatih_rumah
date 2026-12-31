package id.pelatih.rumah;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Memberi aplikasi kamera satu tempat sementara untuk menyimpan foto. */
public class FotoProvider extends ContentProvider {
  static final Uri URI = Uri.parse("content://id.pelatih.rumah.foto/kamera.jpg");
  static File berkas(Context c) { return new File(c.getCacheDir(), "kamera.jpg"); }
  @Override public boolean onCreate() { return true; }
  @Override public String getType(Uri u) { return "image/jpeg"; }
  @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
    if (!URI.equals(u)) throw new FileNotFoundException();
    return ParcelFileDescriptor.open(berkas(getContext()), ParcelFileDescriptor.parseMode(mode));
  }
  @Override public Cursor query(Uri u, String[] kolom, String s, String[] a, String o) {
    if (kolom == null) kolom = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
    MatrixCursor c = new MatrixCursor(kolom, 1);
    Object[] isi = new Object[kolom.length];
    for (int i = 0; i < kolom.length; i++) {
      if (OpenableColumns.DISPLAY_NAME.equals(kolom[i])) isi[i] = "kamera.jpg";
      else if (OpenableColumns.SIZE.equals(kolom[i])) isi[i] = berkas(getContext()).length();
    }
    c.addRow(isi);
    return c;
  }
  @Override public Uri insert(Uri u, ContentValues v) { return null; }
  @Override public int delete(Uri u, String s, String[] a) { return 0; }
  @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
