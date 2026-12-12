package io.github.facucorte.gastos;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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
        setContentView(web);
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
    public void onBackPressed() {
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
