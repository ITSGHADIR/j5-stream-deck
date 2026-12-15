package com.macrodeck.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;

public class MainActivity extends Activity {

    private static final String PREFS = "macrodeck";
    private static final String KEY_URL = "url";

    private WebView web;
    private SharedPreferences prefs;
    private String url;
    private boolean dialogOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        url = prefs.getString(KEY_URL, null);

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setBuiltInZoomControls(false);
        s.setSupportZoom(false);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    showAddressDialog("تعذّر الاتصال. تأكد من العنوان ومن أن الجهازين على نفس الشبكة.");
                }
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // نقبل شهادة عنوان الكمبيوتر المحفوظ فقط
                String saved = url == null ? null : Uri.parse(url).getHost();
                String current = Uri.parse(error.getUrl()).getHost();
                if (saved != null && saved.equals(current)) {
                    handler.proceed();
                } else {
                    handler.cancel();
                }
            }
        });

        if (url == null) {
            showAddressDialog("أدخل عنوان Macro Deck الظاهر في لوحة الشبكة على الكمبيوتر.");
        } else {
            web.loadUrl(url);
        }
    }

    private void showAddressDialog(String message) {
        if (dialogOpen) return;
        dialogOpen = true;

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setSingleLine(true);
        input.setText(url == null ? "https://" : url);
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("عنوان Macro Deck")
                .setMessage(message)
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("اتصال", (d, w) -> {
                    String s = input.getText().toString().trim();
                    if (s.isEmpty()) return;
                    if (!s.startsWith("http://") && !s.startsWith("https://")) {
                        s = "https://" + s;
                    }
                    url = s;
                    prefs.edit().putString(KEY_URL, s).apply();
                    web.loadUrl(s);
                })
                .setNegativeButton("إلغاء", (d, w) -> {
                    if (url == null) finish();
                })
                .setOnDismissListener(d -> {
                    dialogOpen = false;
                    hideSystemUi();
                })
                .show();
    }

    @Override
    public void onBackPressed() {
        String[] items = {"إعادة تحميل", "تغيير العنوان", "خروج"};
        new AlertDialog.Builder(this)
                .setItems(items, (d, i) -> {
                    if (i == 0) {
                        web.reload();
                    } else if (i == 1) {
                        showAddressDialog("أدخل العنوان الجديد.");
                    } else {
                        finish();
                    }
                })
                .show();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
