package epsevg.edu.setupandroidstudio;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;


import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class SegundaActivity extends AppCompatActivity {

    private static final int PERMISO_LOCALIZACION = 100;
    EditText etIP, etPuerto;
    Button btnProbarConexion, btnGetTemp, btnActOn, btnActOff;

    TextView tvEstadoWifi, tvSSID, tvBSSID, tvRSSI, tvVelocidad, tvFrecuencia;
    TextView tvTemperatura, tvEstadoActuador, tvRespuestaServidor;

    // BroadcastReceiver que escucha cambios de conectividad
    private final BroadcastReceiver receptorRed = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // Cada vez que la red cambia, re-evaluamos el estado WiFi
            comprobarYMostrarWifi();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_segunda);

        etIP = findViewById(R.id.etIP);
        etPuerto = findViewById(R.id.etPuerto);

        btnProbarConexion = findViewById(R.id.btnProbarConexion);
        btnGetTemp = findViewById(R.id.btnGetTemp);
        btnActOn = findViewById(R.id.btnActOn);
        btnActOff = findViewById(R.id.btnActOff);

        tvEstadoWifi = findViewById(R.id.tvEstadoWifi);
        tvSSID       = findViewById(R.id.tvSSID);
        tvBSSID      = findViewById(R.id.tvBSSID);
        tvRSSI       = findViewById(R.id.tvRSSI);
        tvVelocidad  = findViewById(R.id.tvVelocidad);
        tvFrecuencia = findViewById(R.id.tvFrecuencia);

        tvTemperatura = findViewById(R.id.tvTemperatura);
        tvEstadoActuador = findViewById(R.id.tvEstadoActuador);
        tvRespuestaServidor = findViewById(R.id.tvRespuestaServidor);

        setBotonesHabilitados(false);

        // Pedir permiso de localización (necesario para leer el SSID en API 26+)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    PERMISO_LOCALIZACION);
        } else {
            comprobarYMostrarWifi();
        }

        btnProbarConexion.setOnClickListener(v -> {
            if (!hayConexionWifi()) {
                mostrarSinWifi();
                return;
            }
            enviarComandoAlServidor("PING");
        });

        btnGetTemp.setOnClickListener(v -> {
            if (!hayConexionWifi()) {
                mostrarSinWifi();
                return;
            }
            enviarComandoAlServidor("GET TEMP");
        });

        btnActOn.setOnClickListener(v -> {
            if (!hayConexionWifi()) {
                mostrarSinWifi();
                return;
            }
            enviarComandoAlServidor("SET ACT 1");
        });

        btnActOff.setOnClickListener(v -> {
            if (!hayConexionWifi()) {
                mostrarSinWifi();
                return;
            }
            enviarComandoAlServidor("SET ACT 0");
        });
    }

    // -------------------------------------------------------------------------
    // Ciclo de vida: registro y baja del BroadcastReceiver
    // -------------------------------------------------------------------------

    @Override
    protected void onResume() {
        super.onResume();
        // Registramos el receptor mientras la actividad está visible
        IntentFilter filtro = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(receptorRed, filtro);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Lo damos de baja para no recibir eventos innecesarios en segundo plano
        unregisterReceiver(receptorRed);
    }

    // -------------------------------------------------------------------------
    // Permiso de localización
    // -------------------------------------------------------------------------

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISO_LOCALIZACION) {
            comprobarYMostrarWifi();
        }
    }

    // -------------------------------------------------------------------------
    // WiFi: comprobación y visualización
    // -------------------------------------------------------------------------

    /**
     * Devuelve true si la red activa en este momento es WiFi.
     * Se llama tanto al arrancar como justo antes de cada descarga.
     */
    private boolean hayConexionWifi() {
        ConnectivityManager cm =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network redActiva = cm.getActiveNetwork();
        if (redActiva == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(redActiva);
        return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }

    /**
     * Verifica si la red activa es WiFi usando ConnectivityManager.
     * Si lo es, rellena la tarjeta de información y habilita los botones.
     * Si no, muestra un aviso y mantiene los botones bloqueados.
     */
    private void comprobarYMostrarWifi() {

        if (hayConexionWifi()) {
            mostrarInfoWifi();
            setBotonesHabilitados(true);
        } else {
            mostrarSinWifi();
        }
    }

    private void mostrarSinWifi() {
        tvEstadoWifi.setText("Sin conexión WiFi");
        tvEstadoWifi.setTextColor(0xFFD32F2F);

        tvSSID.setText("—");
        tvBSSID.setText("—");
        tvRSSI.setText("—");
        tvVelocidad.setText("—");
        tvFrecuencia.setText("—");

        setBotonesHabilitados(false);

        Toast.makeText(
                this,
                "No hay WiFi. Conéctate a una red WiFi para continuar.",
                Toast.LENGTH_LONG
        ).show();
    }

    /**
     * Lee los parámetros de la conexión WiFi activa con WifiManager
     * y los muestra en la tarjeta de información.
     */
    @SuppressWarnings("deprecation") // getConnectionInfo() obsoleto en API 31
    private void mostrarInfoWifi() {

        // En Android 8.0+ el SSID requiere permiso de localizacion Y que el GPS este activo.
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm != null && !lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            Toast.makeText(this,
                    "Activa la ubicacion (GPS) del dispositivo para ver el SSID",
                    Toast.LENGTH_LONG).show();
        }

        WifiManager wm = (WifiManager)
                getApplicationContext().getSystemService(Context.WIFI_SERVICE);

        if (wm == null) return;

        WifiInfo info = wm.getConnectionInfo();

        // --- SSID ---
        // En API 26+ devuelve "<unknown ssid>" sin permiso ACCESS_FINE_LOCATION
        String ssid = info.getSSID();
        if (ssid != null) ssid = ssid.replace("\"", ""); // quita las comillas que añade Android
        tvSSID.setText(ssid);

        // --- BSSID (dirección MAC del punto de acceso) ---
        tvBSSID.setText(info.getBSSID());

        // --- RSSI (potencia de la señal en dBm) ---
        int rssi  = info.getRssi();
        int nivel = WifiManager.calculateSignalLevel(rssi, 5); // escala 0-4
        String[] barras = {"▂___", "▂▄__", "▂▄▆_", "▂▄▆█"};
        String iconoBarra = (nivel >= 1 && nivel <= 4) ? barras[nivel - 1] : "sin señal";
        tvRSSI.setText(rssi + " dBm  " + iconoBarra);

        // --- Velocidad de enlace ---
        tvVelocidad.setText(info.getLinkSpeed() + " " + WifiInfo.LINK_SPEED_UNITS);

        // --- Frecuencia (2.4 GHz o 5 GHz) ---
        tvFrecuencia.setText(info.getFrequency() + " " + WifiInfo.FREQUENCY_UNITS);

        // Actualizar cabecera con el nombre de la red
        tvEstadoWifi.setText("WiFi conectado: " + ssid);
        tvEstadoWifi.setTextColor(0xFF388E3C); // verde
    }

    /** Habilita o deshabilita ambos botones a la vez. */
    private void setBotonesHabilitados(boolean habilitados) {
        btnProbarConexion.setEnabled(habilitados);
        btnGetTemp.setEnabled(habilitados);
        btnActOn.setEnabled(habilitados);
        btnActOff.setEnabled(habilitados);
    }

    private void enviarComandoAlServidor(String comando) {
        String ip = etIP.getText().toString().trim();
        String puertoTexto = etPuerto.getText().toString().trim();

        if (ip.isEmpty() || puertoTexto.isEmpty()) {
            Toast.makeText(this, "Introduce IP y puerto", Toast.LENGTH_SHORT).show();
            return;
        }

        int puerto;
        try {
            puerto = Integer.parseInt(puertoTexto);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Puerto no válido", Toast.LENGTH_SHORT).show();
            return;
        }

        tvRespuestaServidor.setText("Enviando comando: " + comando);

        new Thread(() -> {
            try (
                    Socket socket = new Socket(ip, puerto);
                    PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader entrada = new BufferedReader(
                            new InputStreamReader(socket.getInputStream())
                    )
            ) {
                salida.println(comando);
                String respuesta = entrada.readLine();

                runOnUiThread(() -> procesarRespuesta(comando, respuesta));

            } catch (Exception e) {
                runOnUiThread(() -> {
                    tvRespuestaServidor.setText("Error: " + e.getMessage());
                    Toast.makeText(
                            SegundaActivity.this,
                            "No se pudo conectar con el servidor",
                            Toast.LENGTH_SHORT
                    ).show();
                });
            }
        }).start();
    }

    private void procesarRespuesta(String comando, String respuesta) {
        if (respuesta == null || respuesta.isEmpty()) {
            tvRespuestaServidor.setText("Respuesta vacía del servidor");
            return;
        }

        tvRespuestaServidor.setText("Respuesta: " + respuesta);

        if (comando.equals("GET TEMP") && respuesta.startsWith("TEMP=")) {
            String valor = respuesta.replace("TEMP=", "");
            tvTemperatura.setText("Temperatura: " + valor + " ºC");
        } else if (respuesta.startsWith("OK ACT=1")) {
            tvEstadoActuador.setText("Actuador: ON");
        } else if (respuesta.startsWith("OK ACT=0")) {
            tvEstadoActuador.setText("Actuador: OFF");
        } else if (respuesta.equals("PONG")) {
            Toast.makeText(this, "Conexión correcta con el servidor", Toast.LENGTH_SHORT).show();
        }
    }
}