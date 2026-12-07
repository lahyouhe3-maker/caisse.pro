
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
                        + "function padLine(l, r, w){"
                        + "  var sp = w - l.length - r.length;"
                        + "  if (sp < 1) sp = 1;"
                        + "  return l + Array(sp + 1).join(' ') + r;"
                        + "}"
                        + "function extractLines(node, out){"
                        + "  if (!node) return;"
                        + "  if (node.nodeType === 3) {"
                        + "    var t = node.nodeValue.replace(/\\s+/g, ' ').trim();"
                        + "    if (t) out.push(t);"
                        + "    return;"
                        + "  }"
                        + "  if (node.nodeType !== 1) return;"
                        + "  var tag = node.tagName;"
                        + "  if (tag === 'HR') { out.push('------------------------------------------------'); return; }"
                        + "  if (tag === 'BR') { out.push(''); return; }"
                        + "  var kids = node.children;"
                        + "  if (kids && kids.length === 2 && kids[0].children.length === 0 && kids[1].children.length === 0) {"
                        + "    var l = (kids[0].textContent || '').replace(/\\s+/g, ' ').trim();"
                        + "    var r = (kids[1].textContent || '').replace(/\\s+/g, ' ').trim();"
                        + "    if (l || r) {"
                        + "      var w = (l.toUpperCase().indexOf('TOTAL') !== -1) ? 24 : 48;"
                        + "      out.push(padLine(l, r, w));"
                        + "      return;"
                        + "    }"
                        + "  }"
                        + "  var isBlock = /^(DIV|P|TR|LI|H1|H2|H3|H4|H5|H6|SECTION|HEADER|FOOTER)$/.test(tag);"
                        + "  if (isBlock && kids.length === 0) {"
                        + "    var txt = (node.textContent || '').replace(/\\s+/g, ' ').trim();"
                        + "    if (txt) out.push(txt);"
                        + "    return;"
                        + "  }"
                        + "  for (var i = 0; i < node.childNodes.length; i++) {"
                        + "    extractLines(node.childNodes[i], out);"
                        + "  }"
                        + "}"
                        + "window.print = function(){"
                        + "  var sels = ['#receipt-preview','#receiptPreview','#ticket-preview','#ticketPreview','#receipt','#ticket','.receipt-paper','.ticket-paper','.receipt','.ticket','#print-area','#printArea','pre'];"
                        + "  var target = null;"
                        + "  for (var i = 0; i < sels.length; i++) {"
                        + "    var el = document.querySelector(sels[i]);"
                        + "    if (el && (el.textContent || '').trim().length > 15) { target = el; break; }"
                        + "  }"
                        + "  var lines = [];"
                        + "  if (target) { extractLines(target, lines); }"
                        + "  var finalTxt = lines.length ? lines.join('\\n') : (document.body.innerText || document.body.textContent || '').trim();"
                        + "  if (window.CitaqBridge) { window.CitaqBridge.printText(finalTxt); }"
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
