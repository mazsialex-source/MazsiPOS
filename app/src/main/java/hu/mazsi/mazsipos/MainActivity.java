package hu.mazsi.mazsipos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int REQUEST_PERMISSIONS = 100;
    private static final int REQUEST_ENABLE_BT = 101;
    private static final UUID APP_UUID =
        UUID.fromString("6d617a73-6970-6f73-2d62-742d636f7265");
    private static final String SERVICE_NAME = "MazsiPOS";

    private BluetoothAdapter bluetooth;
    private BluetoothServerSocket serverSocket;
    private BluetoothSocket activeSocket;
    private Thread serverThread;
    private TextView status;
    private Button hostButton;
    private Button clientButton;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        bluetooth = BluetoothAdapter.getDefaultAdapter();
        showHome();
    }

    private void showHome() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        root.setPadding(pad, dp(36), pad, pad);

        TextView title = new TextView(this);
        title.setText("MazsiPOS");
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Válaszd ki az eszköz szerepét.");
        subtitle.setTextSize(16);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = matchWrap();
        subParams.topMargin = dp(12);
        root.addView(subtitle, subParams);

        hostButton = new Button(this);
        hostButton.setText("Fő eszköz indítása");
        LinearLayout.LayoutParams buttonParams = matchWrap();
        buttonParams.topMargin = dp(32);
        root.addView(hostButton, buttonParams);
        hostButton.setOnClickListener(v -> beginHost());

        clientButton = new Button(this);
        clientButton.setText("Csatlakozás Bluetooth-on");
        LinearLayout.LayoutParams clientParams = matchWrap();
        clientParams.topMargin = dp(12);
        root.addView(clientButton, clientParams);
        clientButton.setOnClickListener(v -> beginClient());

        status = new TextView(this);
        status.setText("Állapot: nincs kapcsolat");
        status.setTextSize(15);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(28);
        root.addView(status, statusParams);

        if (bluetooth == null) {
            hostButton.setEnabled(false);
            clientButton.setEnabled(false);
            status.setText("Ez az eszköz nem támogatja a Bluetooth-t.");
        }
        setContentView(root);
    }

    private void beginHost() {
        if (!ensureBluetoothReady()) return;
        if (!hasBluetoothPermissions()) {
            requestBluetoothPermissions();
            return;
        }
        startBluetoothServer();
    }

    private void beginClient() {
        if (!ensureBluetoothReady()) return;
        if (!hasBluetoothPermissions()) {
            requestBluetoothPermissions();
            return;
        }
        showPairedDevices();
    }

    private boolean ensureBluetoothReady() {
        if (bluetooth == null) {
            showStatus("Ez az eszköz nem támogatja a Bluetooth-t.");
            return false;
        }
        if (!bluetooth.isEnabled()) {
            try {
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                    REQUEST_ENABLE_BT);
            } catch (SecurityException e) {
                showStatus("A Bluetooth bekapcsolásához engedély szükséges.");
            }
            return false;
        }
        return true;
    }

    private boolean hasBluetoothPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
            == PackageManager.PERMISSION_GRANTED;
    }

    private void requestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requestPermissions(new String[] {
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            }, REQUEST_PERMISSIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSIONS) {
            boolean granted = grantResults.length > 0;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) granted = false;
            }
            if (granted) {
                showStatus("Engedély megadva. Válaszd ki újra a kívánt módot.");
            } else {
                showStatus("A Bluetooth használatához engedély szükséges.");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ENABLE_BT) {
            if (resultCode == RESULT_OK) {
                showStatus("Bluetooth bekapcsolva. Válaszd ki újra a kívánt módot.");
            } else {
                showStatus("A Bluetooth kikapcsolva maradt.");
            }
        }
    }

    private void startBluetoothServer() {
        showStatus("Fő eszköz: várakozás a Bluetooth-kapcsolatra…");
        serverThread = new Thread(() -> {
            BluetoothServerSocket localServer = null;
            try {
                localServer = bluetooth.listenUsingRfcommWithServiceRecord(
                    SERVICE_NAME, APP_UUID);
                serverSocket = localServer;
                BluetoothSocket socket = localServer.accept();
                activeSocket = socket;
                runOnUiThread(() ->
                    showStatus("Kapcsolódott egy eszköz: " +
                        safeDeviceName(socket.getRemoteDevice())));
                closeServerSocket();
            } catch (IOException | SecurityException e) {
                runOnUiThread(() ->
                    showStatus("A Bluetooth-szerver nem indítható: " +
                        e.getMessage()));
                closeServerSocket();
            }
        });
        serverThread.start();
    }

    private void showPairedDevices() {
        try {
            Set<BluetoothDevice> devices = bluetooth.getBondedDevices();
            ArrayList<BluetoothDevice> list = new ArrayList<>(devices);
            if (list.isEmpty()) {
                showStatus("Nincs párosított eszköz. Párosítsd a telefonokat az Android Bluetooth-beállításaiban.");
                return;
            }

            ArrayList<String> labels = new ArrayList<>();
            for (BluetoothDevice device : list) {
                String name = safeDeviceName(device);
                labels.add(name + "  (" + device.getAddress() + ")");
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, labels);
            new AlertDialog.Builder(this)
                .setTitle("Válassz párosított fő eszközt")
                .setAdapter(adapter, (dialog, which) -> connectTo(list.get(which)))
                .setNegativeButton("Mégse", null)
                .show();
        } catch (SecurityException e) {
            showStatus("Nincs engedély a párosított eszközök megtekintéséhez.");
        }
    }

    private void connectTo(BluetoothDevice device) {
        showStatus("Csatlakozás ehhez: " + safeDeviceName(device) + "…");
        new Thread(() -> {
            BluetoothSocket socket = null;
            try {
                socket = device.createRfcommSocketToServiceRecord(APP_UUID);
                socket.connect();
                activeSocket = socket;
                runOnUiThread(() ->
                    showStatus("Bluetooth-kapcsolat létrejött: " +
                        safeDeviceName(device)));
            } catch (IOException | SecurityException e) {
                if (socket != null) {
                    try { socket.close(); } catch (IOException ignored) { }
                }
                runOnUiThread(() ->
                    showStatus("Nem sikerült csatlakozni: " + e.getMessage()));
            }
        }).start();
    }

    private String safeDeviceName(BluetoothDevice device) {
        try {
            String name = device.getName();
            return name == null || name.trim().isEmpty() ? "Ismeretlen eszköz" : name;
        } catch (SecurityException e) {
            return "Bluetooth-eszköz";
        }
    }

    private void closeServerSocket() {
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) { }
        serverSocket = null;
    }

    private void showStatus(String message) {
        if (status != null) status.setText("Állapot: " + message);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        closeServerSocket();
        try {
            if (activeSocket != null) activeSocket.close();
        } catch (IOException ignored) { }
        super.onDestroy();
    }
}
