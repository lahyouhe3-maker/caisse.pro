
package com.caissepro.citaq;

import android.app.Activity;
import android.os.Bundle;
import android.util.Base64;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        PrinterBridge bridge = new PrinterBridge();
        webView.addJavascriptInterface(bridge, "CitaqBridge");
        webView.addJavascriptInterface(bridge, "AndroidPrinter");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && url.startsWith("rawbt:")) {
                    handleRawbtUrl(url);
                    return true;
                }
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                String js = "(function(){"
                        + "window.print = function(){"
                        + "  var sels = ['#receipt-preview','#receiptPreview','#ticket-preview','#ticketPreview','#receipt','#ticket','.receipt-paper','.ticket-paper','.receipt','.ticket','#print-area','#printArea','pre'];"
                        + "  var txt = '';"
                        + "  for (var i = 0; i < sels.length; i++) {"
                        + "    var el = document.querySelector(sels[i]);"
                        + "    if (el) {"
                        + "      var t = (el.innerText || el.textContent || '').trim();"
                        + "      if (t.length > 15) { txt = t; break; }"
                        + "    }"
                        + "  }"
                        + "  if (!txt) {"
                        + "    txt = (document.body.innerText || document.body.textContent || '').trim();"
                        + "  }"
                        + "  if (window.CitaqBridge) { window.CitaqBridge.printText(txt); }"
                        + "};"
                        + "})();";
                view.evaluateJavascript(js, null);
            }
        });

        webView.loadUrl("file:///android_asset/caisse.html");
    }

    private void handleRawbtUrl(String url) {
        try {
            String payload = url.substring("rawbt:".length());
            String text;
            if (payload.startsWith("base64,")) {
                byte[] decoded = Base64.decode(payload.substring("base64,".length()), Base64.DEFAULT);
                text = new String(decoded, StandardCharsets.UTF_8);
            } else {
                text = URLDecoder.decode(payload, "UTF-8");
            }
            // Nettoyer d'eventuels octets ESC/POS avant de reformater proprement
            String cleanText = text.replaceAll("[\\x00-\\x09\\x0B-\\x0C\\x0E-\\x1F]", "");
            final boolean ok = CitaqPrinter.printText(cleanText, true);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (!ok) {
                        Toast.makeText(MainActivity.this, "Erreur imprimante (/dev/ttyS1)", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public class PrinterBridge {
        @JavascriptInterface
        public void printText(final String text) {
            final boolean ok = CitaqPrinter.printText(text, true);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (!ok) {
                        Toast.makeText(MainActivity.this, "Erreur imprimante (/dev/ttyS1)", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        @JavascriptInterface
        public void openCashDrawer() {
            CitaqPrinter.openCashDrawer();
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
