package epsevg.edu.setupandroidstudio;

import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

// Volley:
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

public class SegundaActivity extends AppCompatActivity {

    TextView tvMunicipios;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_segunda);

        tvMunicipios = findViewById(R.id.tvMunicipios);

        String url = "https://do.diba.cat/api/dataset/municipis/format/json";

        // new DescargarMunicipiosTask().execute(url);
        obtenerMunicipiosVolley();
    }

    private class DescargarMunicipiosTask extends AsyncTask<String, Void, String> {

        @Override
        protected String doInBackground(String... urls) {
            return obtenerJSON(urls[0]);
        }

        @Override
        protected void onPostExecute(String json) {
            String resultado = parsearMunicipios(json);
            tvMunicipios.setText(resultado);
        }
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

        }catch(Exception e){
            e.printStackTrace();
        }

        return resultado.toString();
    }

    private String parsearMunicipios(String json){

        StringBuilder resultado = new StringBuilder();

        try{

            JSONObject objeto = new JSONObject(json);
            JSONArray elementos = objeto.getJSONArray("elements");

            for(int i = 0; i < elementos.length(); i++){

                JSONObject municipio = elementos.getJSONObject(i);

                String nombre = municipio.getString("municipi_nom");

                JSONObject ajuntament = municipio.getJSONObject("grup_ajuntament");
                String cp = ajuntament.getString("codi_postal");

                resultado.append(nombre)
                        .append(" - ")
                        .append(cp)
                        .append("\n");
            }

        }catch(Exception e){
            e.printStackTrace();
        }

        return resultado.toString();
    }

    private void obtenerMunicipiosVolley(){

        String url = "https://do.diba.cat/api/dataset/municipis/format/json";

        RequestQueue queue = Volley.newRequestQueue(this);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,

                response -> {

                    try{

                        JSONArray elementos = response.getJSONArray("elements");

                        StringBuilder resultado = new StringBuilder(10000);
                        for(int i = 0; i < elementos.length(); i++){

                            JSONObject municipio = elementos.getJSONObject(i);

                            String nombre = municipio.getString("municipi_nom");

                            JSONObject ajuntament = municipio.getJSONObject("grup_ajuntament");
                            String cp = ajuntament.getString("codi_postal");

                            resultado.append(nombre)
                                    .append(" - ")
                                    .append(cp)
                                    .append("\n");
                        }

                        tvMunicipios.setText(resultado.toString());

                    }catch(Exception e){
                        e.printStackTrace();
                    }

                },

                error -> tvMunicipios.setText("Error al obtener datos")
        );

        queue.add(request);
    }

}