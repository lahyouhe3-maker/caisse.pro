package com.caissepro.citaq;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {

    private WebView webView;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        webView.addJavascriptInterface(new PosBridge(), "AndroidPOS");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Intercepte window.print() de Caisse Pro pour envoyer le ticket vers /dev/ttyS1
                String hookJs =
                    "(function(){" +
                    "  window.print = function() {" +
                    "    var el = document.querySelector('#receiptPreview, .receipt-preview, #ticketPreview, pre');" +
                    "    var txt = el ? (el.innerText || el.textContent) : '';" +
                    "    if (!txt || txt.trim().length < 5) {" +
                    "      txt = 'Caisse Pro\\nTicket imprime\\n';" +
                    "    }" +
                    "    if (window.AndroidPOS) { window.AndroidPOS.printReceipt(txt); }" +
                    "  };" +
                    "})();";
                view.loadUrl("javascript:" + hookJs);
            }
        });

        setContentView(webView);
        webView.loadUrl("file:///android_asset/caisse.html");
    }

    public class PosBridge {
        @JavascriptInterface
        public boolean printReceipt(final String text) {
            final boolean ok = CitaqPrinter.printText(text, true);
            runOnUiThread(() -> {
                if (!ok) {
                    Toast.makeText(MainActivity.this, "Erreur d'acces imprimante (/dev/ttyS1)", Toast.LENGTH_SHORT).show();
                }
            });
            return ok;
        }

        @JavascriptInterface
        public boolean openCashDrawer() {
            return CitaqPrinter.openCashDrawer();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
