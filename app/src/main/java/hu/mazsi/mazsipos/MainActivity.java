package hu.mazsi.mazsipos;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    private WebView web;
    private SharedPreferences prefs;
    private String serverUrl;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(16,42,67));
        getWindow().setNavigationBarColor(Color.rgb(16,42,67));
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        prefs = getSharedPreferences("mazsipos", MODE_PRIVATE);
        serverUrl = prefs.getString("server_url", "");
        if (serverUrl.isEmpty()) showServerDialog(); else openApp();
    }

    private void showServerDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad,pad,pad,pad);
        TextView info = new TextView(this);
        info.setText("Add meg annak a számítógépnek a címét, amelyen a MazsiPOS szerver fut. Példa: http://192.168.1.25:3000");
        box.addView(info);
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("http://192.168.1.25:3000");
        input.setText(serverUrl);
        box.addView(input);
        new AlertDialog.Builder(this).setTitle("MazsiPOS – szerver beállítása").setView(box).setCancelable(false)
            .setPositiveButton("Csatlakozás", (d,w) -> {
                String value = input.getText().toString().trim();
                if (!value.startsWith("http://") && !value.startsWith("https://")) value = "http://" + value;
                while (value.endsWith("/")) value = value.substring(0,value.length()-1);
                serverUrl = value;
                prefs.edit().putString("server_url", serverUrl).apply();
                openApp();
            })
            .setNegativeButton("Kilépés", (d,w) -> finish()).show();
    }

    private void openApp() {
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(243,246,250));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl(serverUrl);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else new AlertDialog.Builder(this).setMessage("Kilépsz a MazsiPOS-ból?")
            .setNegativeButton("Maradok", null).setPositiveButton("Kilépés", (d,w) -> finish()).show();
    }
}
