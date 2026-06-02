package com.mayottausagi.smartcampinglightsystem.libraries;

import android.webkit.JavascriptInterface;

import android.app.Activity;
import android.webkit.WebView;
import android.widget.Toast;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class JavascriptBridge {
    private Activity ActivityEntity;

    private WebView View;

    private Bluetooth BT;

    public JavascriptBridge(Activity activityEntity){ ActivityEntity = activityEntity; }

    @JavascriptInterface
    public void showToast(String data){ Toast.makeText(ActivityEntity, data, Toast.LENGTH_LONG).show(); }

    @JavascriptInterface
    public void showConsole(String data){
        System.out.println(data);
    }
    @JavascriptInterface
    public String BT(String function, String json){
        String response = "";
        chain();

        try {
            JSONObject params = new JSONObject(json);
            Method method;
            if(params.length() == 0){
                method = BT.getClass().getDeclaredMethod(function);
//                response = (method.invoke(BT)).toString();
                method.invoke(BT);
            } else {
                method = BT.getClass().getDeclaredMethod(function, JSONObject.class);
//                response = (method.invoke(BT, params)).toString();
                method.invoke(BT, params);
            }
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        } catch (InvocationTargetException e) {
            throw new RuntimeException(e);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        return response;
    }

    public void sendResponse(String entity, String action, JSONArray data) {
        chain();
        String response = buildResponse(entity, action, data).toString();

        ActivityEntity.runOnUiThread(new Runnable() {
            @Override
            public void run() { View.loadUrl("javascript:android.receive('" + response + "')"); }
        });
    }

    public JSONObject buildResponse(String entity, String action, JSONArray data) {
        JSONObject response = new JSONObject();

        try{
            response.put("entity", entity);
            response.put("action", action);
            response.put("data", data);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        return response;
    }

    public void chain() {
        try {
            if(View == null) { View = (WebView) ActivityEntity.getClass().getDeclaredField("View").get(ActivityEntity); }
            if(BT == null) { BT = (Bluetooth) ActivityEntity.getClass().getDeclaredField("BT").get(ActivityEntity); }
        } catch (NoSuchFieldException e) { throw new RuntimeException(e);
        } catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }
}
