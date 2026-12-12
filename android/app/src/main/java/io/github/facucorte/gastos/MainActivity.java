package io.github.facucorte.gastos;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** La app es la página de gastos abierta adentro, sin barra del navegador. */
public class MainActivity extends Activity {
    static final String APP = "https://tusfinanzas.github.io/";
    static final String HOST = "tusfinanzas.github.io";
    private WebView web;

    @Override
    protected void onCreate(Bundle guardado) {
        super.onCreate(guardado);
        web = new WebView(this);
        // Android nuevo dibuja la app debajo de la barra de arriba y la de abajo: se corre la página
        // para que no quede tapada, y el lugar de las barras queda del color oscuro de la app
        FrameLayout marco = new FrameLayout(this);
        marco.setBackgroundColor(0xff151a17);
        marco.addView(web);
        if (Build.VERSION.SDK_INT >= 35) marco.setOnApplyWindowInsetsListener((v, ins) -> {
            android.graphics.Insets s = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            android.graphics.Insets k = ins.getInsets(WindowInsets.Type.ime());
            v.setPadding(s.left, s.top, s.right, Math.max(s.bottom, k.bottom));
            return WindowInsets.CONSUMED;
        });
        setContentView(marco);
        // Botón de atrás en Android 13 o más nuevo
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::atras);
        }
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);   // la sesión y la copia de los datos se guardan acá
        s.setDatabaseEnabled(true);
        s.setUserAgentString(s.getUserAgentString() + " GastosAndroid/" + BuildConfigLite.version(this));
        web.addJavascriptInterface(new Puente(), "AppAndroid");
        web.setWebChromeClient(new WebChromeClient());  // para los carteles de confirmar
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        if (guardado != null) web.restoreState(guardado);
        else web.loadUrl(APP);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }

    @Override
    public void onBackPressed() { atras(); }

    private void atras() {
        // Primero cierra lo que esté abierto en la app (un formulario, el historial)
        web.evaluateJavascript("window.atrasAndroid ? String(atrasAndroid()) : 'false'", v -> {
            if ("\"true\"".equals(v)) return;
            if (web.canGoBack()) web.goBack(); else finish();
        });
    }

    /** Lo que la página le puede pedir a la app. */
    class Puente {
        @JavascriptInterface
        public String version() { return BuildConfigLite.version(MainActivity.this); }

        /** Si la app se instaló desde Google Play (ahí no se puede pasar el instalador como archivo). */
        @JavascriptInterface
        public boolean desdePlay() {
            try {
                String quien = Build.VERSION.SDK_INT >= 30
                    ? getPackageManager().getInstallSourceInfo(getPackageName()).getInstallingPackageName()
                    : getPackageManager().getInstallerPackageName(getPackageName());
                return "com.android.vending".equals(quien);
            } catch (Exception e) { return false; }
        }

        /** Manda la planilla de movimientos (exportar a Excel) a Drive, WhatsApp, mail, etc. */
        @JavascriptInterface
        public boolean compartirPlanilla(String base64) {
            try {
                byte[] datos = Base64.decode(base64, Base64.DEFAULT);
                try (OutputStream out = new FileOutputStream(new File(getCacheDir(), ArchivoApp.PLANILLA))) { out.write(datos); }
            } catch (Exception e) { return false; }
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType(ArchivoApp.TIPO_PLANILLA);
                    i.putExtra(Intent.EXTRA_STREAM, ArchivoApp.URI_PLANILLA);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "Guardar o mandar la planilla"));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "No pude abrir para compartir la planilla.", Toast.LENGTH_LONG).show();
                }
            });
            return true;
        }

        /** Manda el instalador de la app (este mismo archivo) por WhatsApp, mail, etc. */
        @JavascriptInterface
        public void compartirApp() {
            runOnUiThread(() -> {
                try {
                    File destino = new File(getCacheDir(), ArchivoApp.NOMBRE);
                    try (InputStream in = new FileInputStream(getApplicationInfo().sourceDir);
                         OutputStream out = new FileOutputStream(destino)) {
                        byte[] buf = new byte[65536]; int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType(ArchivoApp.TIPO);
                    i.putExtra(Intent.EXTRA_STREAM, ArchivoApp.URI);
                    i.putExtra(Intent.EXTRA_TEXT, "Te paso la app de gastos: tocá el archivo para instalarla.");
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "Mandar la app"));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "No pude preparar el archivo de la app.", Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}
