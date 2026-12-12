package io.github.facucorte.gastos;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Deja que otra app (WhatsApp, Gmail) lea el instalador copiado, y nada más. */
public class ArchivoApp extends ContentProvider {
    static final String NOMBRE = "TusFinanzas.apk";
    static final String TIPO = "application/vnd.android.package-archive";
    static final Uri URI = Uri.parse("content://io.github.facucorte.gastos.archivo/" + NOMBRE);

    private File archivo() { return new File(getContext().getCacheDir(), NOMBRE); }

    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri u) { return TIPO; }

    @Override
    public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
        if (!NOMBRE.equals(u.getLastPathSegment())) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(archivo(), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri u, String[] cols, String sel, String[] args, String orden) {
        MatrixCursor c = new MatrixCursor(new String[] { OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE });
        c.addRow(new Object[] { NOMBRE, archivo().length() });
        return c;
    }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
