package com.mayottausagi.smartcampinglightsystem;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebView;

import com.mayottausagi.smartcampinglightsystem.libraries.Bluetooth;
import com.mayottausagi.smartcampinglightsystem.libraries.JavascriptBridge;

public class HomeActivity extends Activity {
    public View ActivityView;
    public WebView View;
    public JavascriptBridge JSBridge;
    public Bluetooth BT;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setFullScreen();
        init();
    }

    @Override
    public void onResume() {
        super.onResume();
        setFullScreen();
    }

    public void setFullScreen(){
        getWindow().getDecorView().setSystemUiVisibility(
            ActivityView.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            ActivityView.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            ActivityView.SYSTEM_UI_FLAG_FULLSCREEN |
            ActivityView.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            ActivityView.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
            ActivityView.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
    }

    public void init() {
        View = (WebView) new WebView(this);
        BT = (Bluetooth) new Bluetooth(this);
        JSBridge = (JavascriptBridge) new JavascriptBridge(this);

//        View.setWebViewClient(new WebViewClient());

//        View.setNestedScrollingEnabled(false);

//        View.getSettings().setAllowContentAccess(true);
//        View.getSettings().setAllowFileAccess(true);
//        View.getSettings().setAllowFileAccessFromFileURLs(true);
//        View.getSettings().setAllowUniversalAccessFromFileURLs(true);
        View.getSettings().setJavaScriptEnabled(true);
        View.addJavascriptInterface(JSBridge, "JSBridge");
        View.loadUrl("file:///android_asset/pages/home.htm");

        setContentView(View);
    }
}
