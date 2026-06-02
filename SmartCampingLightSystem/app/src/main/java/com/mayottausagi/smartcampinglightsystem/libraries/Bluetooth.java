package com.mayottausagi.smartcampinglightsystem.libraries;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import androidx.core.app.ActivityCompat;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;
import android.util.ArraySet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;

public class Bluetooth {
    private static String[] PERMISSIONS_STORAGE = {
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_LOCATION_EXTRA_COMMANDS,
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_PRIVILEGED
    };

    private static String[] PERMISSIONS_LOCATION = {
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_LOCATION_EXTRA_COMMANDS,
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_PRIVILEGED
    };

    private Activity ActivityEntity;

    private JavascriptBridge JSBridge;

    private Set<BluetoothDevice> findedDevices = new ArraySet<BluetoothDevice>();

    private BluetoothSocket BTConnection;
    private BluetoothAdapter BTAdapter = BluetoothAdapter.getDefaultAdapter();
    @SuppressLint("MissingPermission")
    private BroadcastReceiver BTReceiver = new BroadcastReceiver() {
        public Boolean started = false;
        public Thread DataReceiver = new Thread(new Runnable(){
            private byte[] mmBuffer; // mmBuffer store for the stream

            @Override
            public void run(){
                mmBuffer = new byte[1024];

                // Keep listening to the InputStream until an exception occurs.
                while (true) {
                    try {
                        int numBytes = BTConnection.getInputStream().read(mmBuffer);
                        JSONObject response = new JSONObject(new String(mmBuffer, 0, numBytes));
                        String action = response.getString("action");
                        JSONArray data = new JSONArray(response.getString("data"));

                        JSBridge.sendResponse("BT", action, data);
                    } catch (Exception e) { }
                }
            }
        }, "DataReceiver");

        @Override
        public void onReceive(Context context, Intent intent) {
            BluetoothDevice device = (BluetoothDevice) intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            System.out.println(intent.getAction());
            switch(intent.getAction()){
                case BluetoothDevice.ACTION_FOUND:
                    pushFindedDevice(device);
                    break;
                case BluetoothDevice.ACTION_BOND_STATE_CHANGED:
                    switch (device.getBondState()) {
                        case BluetoothDevice.BOND_BONDED:
                            JSBridge.showToast("Bonding Success.");
                            pushBondedDevice(device);
                            end();
                            break;
                        case BluetoothDevice.BOND_BONDING:
                            JSBridge.showToast("Bonding...");
                        case BluetoothDevice.BOND_NONE:
                        default:
//                            JSBridge.showToast("Bonding Error.");
                            break;
                    }
                    break;
                case BluetoothDevice.ACTION_ACL_CONNECTED:
                    JSBridge.showToast("Connected.");
                    setBondedDevice(device);
                    break;
                case BluetoothDevice.ACTION_ACL_DISCONNECTED:
                    JSBridge.showToast("Disconnected.");
                    JSBridge.sendResponse("BT", "device_clear", new JSONArray());
                    end();
                    break;
                case BluetoothAdapter.ACTION_DISCOVERY_FINISHED:
                    try {
                        findDevices(new JSONObject().put("status", "start"));
                    } catch (JSONException e) { throw new RuntimeException(e); }
                    break;
            }
        }

        public void pushFindedDevice(BluetoothDevice device) {
            int check = findedDevices.size();
            findedDevices.add(device);
            if(check != findedDevices.size() && !(bindedDevices().contains(device))){
                String deviceName = device.getName();
                String deviceAddress = device.getAddress();
                if(deviceName != null && deviceName.matches("^.*@SCL$")){
                    try {
                        JSONArray devices = new JSONArray()
                            .put(
                                new JSONObject()
                                    .put("name", deviceName)
                                    .put("address", deviceAddress)
                            );
                        chain();
                        JSBridge.sendResponse("BT", "device_find", devices);
                    } catch (JSONException e) { throw new RuntimeException(e); }
                }
            }
        }

        public void pushBondedDevice(BluetoothDevice device) {
            String deviceName = device.getName();
            String deviceAddress = device.getAddress();
            if(deviceName != null && deviceName.matches("^.*@SCL$")) {
                try {
                    JSONArray devices = new JSONArray()
                        .put(
                            new JSONObject()
                                .put("name", deviceName)
                                .put("address", deviceAddress)
                        );
                    chain();
                    JSBridge.sendResponse("BT", "device_bond", devices);
                } catch (JSONException e) {
                    throw new RuntimeException(e);
                }
            }
        }

        public void setBondedDevice(BluetoothDevice device) {
            String deviceName = device.getName();
            String deviceAddress = device.getAddress();
            DataReceiver.start();

            try {
                JSONArray devices = new JSONArray()
                        .put(
                                new JSONObject()
                                        .put("name", deviceName)
                                        .put("address", deviceAddress)
                        );
                chain();
                JSBridge.sendResponse("BT", "device_set", devices);
            } catch (JSONException e) { throw new RuntimeException(e); }
        }

        public void start(ArrayList<String> filters) {
            statusControl(); started = true;
            IntentFilter intentFilter = new IntentFilter();
            for(int i=0; i < filters.size(); i++)
                intentFilter.addAction((String) filters.get(i));
            ActivityEntity.registerReceiver(this, intentFilter);
        }

        public void end() {
            started = false;
            findedDevices = new ArraySet<BluetoothDevice>();
            ActivityEntity.unregisterReceiver(this);
        }

        public void statusControl() {
            if(started){ ActivityEntity.unregisterReceiver(this); }
        }
    };

    public Bluetooth(Activity activity){
        ActivityEntity = activity;
        checkPermissions();
        on();
    }

    @SuppressLint("MissingPermission")
    public ArraySet<BluetoothDevice> bindedDevices() {
        Set<BluetoothDevice> BindedDevices = new ArraySet<BluetoothDevice>();
        for(BluetoothDevice BT : BTAdapter.getBondedDevices())
            if(BT.getName() != null && BT.getName().matches("^.*@SCL$")) { BindedDevices.add(BT); };
        return (ArraySet<BluetoothDevice>) BindedDevices;
    }

    @SuppressLint("MissingPermission")
    public JSONArray listDevices() {
        JSONArray response = new JSONArray();

        Iterator<BluetoothDevice> devices = bindedDevices().stream().iterator();

        while(devices.hasNext()) {
            try{
                BluetoothDevice deviceInstance = (BluetoothDevice) devices.next();
                JSONObject device = new JSONObject()
                    .put("name", deviceInstance.getName())
                    .put("address", deviceInstance.getAddress());
                response.put(device);
            } catch (JSONException e) { throw new RuntimeException(e); }
        }

        chain();
        JSBridge.sendResponse("BT", "device_list", response);

        return response;
    }
    @SuppressLint("MissingPermission")
    public void findDevices(JSONObject params) {
        try{
            switch(params.getString("status")){
                case "start":
                    ArrayList<String> filters = new ArrayList<String>();
                    filters.add(BluetoothDevice.ACTION_FOUND);
                    filters.add(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
                    filters.add(BluetoothAdapter.ACTION_DISCOVERY_STARTED);

                    BTReceiver.getClass().getDeclaredMethod("start", ArrayList.class).invoke(BTReceiver, filters);
                    BTAdapter.startDiscovery();
                    break;
                case "stop":
                    BTReceiver.getClass().getDeclaredMethod("end").invoke(BTReceiver);
                    BTAdapter.cancelDiscovery();
                    break;
            }
        } catch (InvocationTargetException e) { throw new RuntimeException(e);
        } catch (IllegalAccessException e) { throw new RuntimeException(e);
        } catch (NoSuchMethodException e) { throw new RuntimeException(e);
        } catch (JSONException e) { throw new RuntimeException(e); }
    }

    @SuppressLint("MissingPermission")
    public void bindDevice(JSONObject params) {
        try{
            ArrayList<String> filters = new ArrayList<String>();
            filters.add(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
            BTReceiver.getClass().getDeclaredMethod("start", ArrayList.class).invoke(BTReceiver, filters);

            BluetoothDevice device = BTAdapter.getRemoteDevice(params.getString("address"));
            device.createBond();
        } catch (JSONException e) { throw new RuntimeException(e);
        } catch (InvocationTargetException e) { throw new RuntimeException(e);
        } catch (IllegalAccessException e) { throw new RuntimeException(e);
        } catch (NoSuchMethodException e) { throw new RuntimeException(e); }
    }

    @SuppressLint("MissingPermission")
    public void setDevice(JSONObject params) {
        try{
            ArrayList<String> filters = new ArrayList<String>();
            filters.add(BluetoothDevice.ACTION_ACL_CONNECTED);
            filters.add(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            BTReceiver.getClass().getDeclaredMethod("start", ArrayList.class).invoke(BTReceiver, filters);

            BluetoothDevice device = BTAdapter.getRemoteDevice(params.getString("address"));

            Method isConnected = device.getClass().getMethod("isConnected", (Class[]) null);
            boolean connected = (boolean) isConnected.invoke(device, (Object[]) null);
            if(connected){
                ActivityEntity.sendBroadcast((new Intent(BluetoothDevice.ACTION_ACL_CONNECTED)).putExtra(BluetoothDevice.EXTRA_DEVICE, device));
            }

            BTConnection = device.createRfcommSocketToServiceRecord(device.getUuids()[0].getUuid());
            BTConnection.connect();
        } catch (JSONException e) { throw new RuntimeException(e);
        } catch (InvocationTargetException e) { throw new RuntimeException(e);
        } catch (IllegalAccessException e) { throw new RuntimeException(e);
        } catch (NoSuchMethodException e) { throw new RuntimeException(e);
        } catch (IOException e) { throw new RuntimeException(e); }
    }

    @SuppressLint("MissingPermission")
    public void clearDevice() {
        try{
            ArrayList<String> filters = new ArrayList<String>();
            filters.add(BluetoothDevice.ACTION_ACL_CONNECTED);
            filters.add(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            BTReceiver.getClass().getDeclaredMethod("start", ArrayList.class).invoke(BTReceiver, filters);

            BTConnection.getOutputStream().close();
            BTConnection.getInputStream().close();
            BTConnection.close();

//            boolean connected = BTConnection.isConnected();
//            if(connected){
//                ActivityEntity.sendBroadcast((new Intent(BluetoothDevice.ACTION_ACL_DISCONNECTED)).putExtra(BluetoothDevice.EXTRA_DEVICE, device));
//            }
        } catch (IOException e) { throw new RuntimeException(e);
        } catch (InvocationTargetException e) { throw new RuntimeException(e);
        } catch (IllegalAccessException e) { throw new RuntimeException(e);
        } catch (NoSuchMethodException e) { throw new RuntimeException(e); }
    }

    @SuppressLint("MissingPermission")
    public void broadcast(JSONObject params) {
        try{
            BluetoothDevice device = BTAdapter.getRemoteDevice(new JSONObject(params.getString("device")).getString("address"));
            String command = "@" + params.getString("command") + ":";
            byte[] commands = command.getBytes();
            for(int i = 0; i < commands.length; i++){ BTConnection.getOutputStream().write(commands[i]); Thread.sleep(2); }
        } catch (JSONException e) { throw new RuntimeException(e);
        } catch (IOException e) { throw new RuntimeException(e);
        } catch (InterruptedException e) { throw new RuntimeException(e); }
    }

    @SuppressLint("MissingPermission")
    public boolean on() {
        boolean BTStatus = BTAdapter.isEnabled();

        if (!BTStatus) {
            Intent action = new Intent(BTAdapter.ACTION_REQUEST_ENABLE);
            ActivityEntity.startActivity(action);
        }

        BTAdapter.enable();

        return BTStatus;
    }

    @SuppressLint("MissingPermission")
    public boolean off() {
        BTAdapter.disable();

        return true;
    }

    private void checkPermissions(){
        if (ActivityCompat.checkSelfPermission(ActivityEntity, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            // We don't have permission so prompt the user
            ActivityCompat.requestPermissions(
                    ActivityEntity,
                    PERMISSIONS_STORAGE,
                    1
            );
        }

        if (ActivityCompat.checkSelfPermission(ActivityEntity, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED){
            ActivityCompat.requestPermissions(
                    ActivityEntity,
                    PERMISSIONS_LOCATION,
                    1
            );
        }
    }

    public void chain() {
        try {
            if(JSBridge == null) { JSBridge = (JavascriptBridge) ActivityEntity.getClass().getDeclaredField("JSBridge").get(ActivityEntity); }
        } catch (NoSuchFieldException e) { throw new RuntimeException(e);
        } catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }
}
