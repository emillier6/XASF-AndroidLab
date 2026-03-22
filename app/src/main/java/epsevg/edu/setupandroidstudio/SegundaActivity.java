package epsevg.edu.setupandroidstudio;

import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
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

    EditText etURL;
    Button btnAsyncTask, btnVolley;
    RecyclerView recyclerMunicipios;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_segunda);

        etURL = findViewById(R.id.etURL);
        btnAsyncTask = findViewById(R.id.btnAsyncTask);
        btnVolley = findViewById(R.id.btnVolley);
        recyclerMunicipios = findViewById(R.id.recyclerMunicipios);

        recyclerMunicipios.setLayoutManager(new LinearLayoutManager(this));

        btnAsyncTask.setOnClickListener(v -> {
            String url = etURL.getText().toString().trim();
            setBotonesHabilitados(false);
            new DescargarMunicipiosTask().execute(url);
        });

        btnVolley.setOnClickListener(v -> {
            String url = etURL.getText().toString().trim();
            setBotonesHabilitados(false);
            obtenerMunicipiosVolley(url);
        });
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

    // -------------------------------------------------------------------------
    // Parser compartido
    // -------------------------------------------------------------------------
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