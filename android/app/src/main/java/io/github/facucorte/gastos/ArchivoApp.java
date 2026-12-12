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

/** Deja que otra app (WhatsApp, Gmail, Drive) lea el instalador copiado o la planilla exportada, y nada más. */
public class ArchivoApp extends ContentProvider {
    static final String NOMBRE = "TusFinanzas.apk";
    static final String TIPO = "application/vnd.android.package-archive";
    static final Uri URI = Uri.parse("content://io.github.facucorte.gastos.archivo/" + NOMBRE);
    static final String PLANILLA = "Movimientos-TusFinanzas.xlsx";
    static final String TIPO_PLANILLA = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    static final Uri URI_PLANILLA = Uri.parse("content://io.github.facucorte.gastos.archivo/" + PLANILLA);

    /** Solo estos dos archivos, siempre dentro de la caché de la app. */
    private File archivo(Uri u) throws FileNotFoundException {
        String n = u.getLastPathSegment();
        if (!NOMBRE.equals(n) && !PLANILLA.equals(n)) throw new FileNotFoundException();
        return new File(getContext().getCacheDir(), n);
    }

    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri u) { return PLANILLA.equals(u.getLastPathSegment()) ? TIPO_PLANILLA : TIPO; }

    @Override
    public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
        return ParcelFileDescriptor.open(archivo(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri u, String[] cols, String sel, String[] args, String orden) {
        File f;
        try { f = archivo(u); } catch (FileNotFoundException e) { return null; }
        MatrixCursor c = new MatrixCursor(new String[] { OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE });
        c.addRow(new Object[] { f.getName(), f.length() });
        return c;
    }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
