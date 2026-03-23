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
import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

// Volley:
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

public class SegundaActivity extends AppCompatActivity {

    private static final int PERMISO_LOCALIZACION = 100;
    EditText etURL;
    Button btnAsyncTask, btnVolley;
    RecyclerView recyclerMunicipios;

    TextView tvEstadoWifi, tvSSID, tvBSSID, tvRSSI, tvVelocidad, tvFrecuencia;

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

        etURL = findViewById(R.id.etURL);
        btnAsyncTask = findViewById(R.id.btnAsyncTask);
        btnVolley = findViewById(R.id.btnVolley);
        recyclerMunicipios = findViewById(R.id.recyclerMunicipios);

        tvEstadoWifi = findViewById(R.id.tvEstadoWifi);
        tvSSID       = findViewById(R.id.tvSSID);
        tvBSSID      = findViewById(R.id.tvBSSID);
        tvRSSI       = findViewById(R.id.tvRSSI);
        tvVelocidad  = findViewById(R.id.tvVelocidad);
        tvFrecuencia = findViewById(R.id.tvFrecuencia);

        recyclerMunicipios.setLayoutManager(new LinearLayoutManager(this));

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

        btnAsyncTask.setOnClickListener(v -> {
            if (!hayConexionWifi()) {
                Toast.makeText(this, "Se ha perdido la conexión WiFi", Toast.LENGTH_SHORT).show();
                setBotonesHabilitados(false);
                tvEstadoWifi.setText("Sin conexión WiFi");
                tvEstadoWifi.setTextColor(0xFFD32F2F);
                return;
            }
            String url = etURL.getText().toString().trim();
            setBotonesHabilitados(false);
            new DescargarMunicipiosTask().execute(url);
        });

        btnVolley.setOnClickListener(v -> {
            if (!hayConexionWifi()) {
                Toast.makeText(this, "Se ha perdido la conexión WiFi", Toast.LENGTH_SHORT).show();
                setBotonesHabilitados(false);
                tvEstadoWifi.setText("Sin conexión WiFi");
                tvEstadoWifi.setTextColor(0xFFD32F2F);
                return;
            }
            String url = etURL.getText().toString().trim();
            setBotonesHabilitados(false);
            obtenerMunicipiosVolley(url);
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
            tvEstadoWifi.setText("Sin conexión WiFi");
            tvEstadoWifi.setTextColor(0xFFD32F2F); // rojo
            tvSSID.setText("—");
            tvBSSID.setText("—");
            tvRSSI.setText("—");
            tvVelocidad.setText("—");
            tvFrecuencia.setText("—");
            setBotonesHabilitados(false);
            Toast.makeText(this,
                    "No hay WiFi. Conéctate a una red WiFi para continuar.",
                    Toast.LENGTH_LONG).show();
        }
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
        btnAsyncTask.setEnabled(habilitados);
        btnVolley.setEnabled(habilitados);
    }

    /** Carga la lista en el RecyclerView y vuelve a activar los botones. */
    private void mostrarMunicipios(List<String[]> municipios) {
        recyclerMunicipios.setAdapter(new MunicipioAdapter(municipios));
        setBotonesHabilitados(true);
    }

    // -------------------------------------------------------------------------
    // AsyncTask
    // -------------------------------------------------------------------------
    private class DescargarMunicipiosTask extends AsyncTask<String, Void, List<String[]>> {

        @Override
        protected List<String[]> doInBackground(String... urls) {
            String json = obtenerJSON(urls[0]);
            return parsearMunicipios(json);
        }

        @Override
        protected void onPostExecute(List<String[]> municipios) {
            mostrarMunicipios(municipios);
        }
    }

    // -------------------------------------------------------------------------
    // Volley
    // -------------------------------------------------------------------------
    private void obtenerMunicipiosVolley(String url){

        RequestQueue queue = Volley.newRequestQueue(this);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,

                response -> {

                    try{
                        List<String[]> lista = parsearMunicipios(response);
                        mostrarMunicipios(lista);
                    }catch(Exception e){
                        e.printStackTrace();
                        setBotonesHabilitados(true);
                    }
                },

                error -> {
                    error.printStackTrace();
                    setBotonesHabilitados(true);
                }
        );

        queue.add(request);
    }

    private String obtenerJSON(String urlString){

        StringBuilder resultado = new StringBuilder();

        try{

            URL url = new URL(urlString);

            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream())
            );

            String linea;

            while((linea = reader.readLine()) != null){
                resultado.append(linea);
            }

            reader.close();
            conn.disconnect();

        }catch(Exception e){
            e.printStackTrace();
        }
        return resultado.toString();
    }

    // -------------------------------------------------------------------------
    // Parser compartido
    // -------------------------------------------------------------------------

    /** Parsea un JSON en formato String (usado por AsyncTask). */
    private List<String[]> parsearMunicipios(String json) {
        try {
            return parsearMunicipios(new JSONObject(json));
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /** Parsea un JSONObject (usado por Volley). */
    private List<String[]> parsearMunicipios(JSONObject objeto){

        List<String[]> lista = new ArrayList<>();

        try{
            JSONArray elementos = objeto.getJSONArray("elements");

            for(int i = 0; i < elementos.length(); i++){

                JSONObject municipio = elementos.getJSONObject(i);

                String nombre = municipio.getString("municipi_nom");

                JSONObject ajuntament = municipio.getJSONObject("grup_ajuntament");
                String cp = ajuntament.getString("codi_postal");

                lista.add(new String[]{nombre, cp});
            }

        }catch(Exception e){
            e.printStackTrace();
        }

        return lista;
    }
}