package epsevg.edu.setupandroidstudio;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.time.LocalDateTime;

public class MainActivity extends AppCompatActivity {

    EditText etCorreo, etIP;
    Button btnFinalizar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Log.d("XASF-A1", "Esto es simplemente una prueba");
        etCorreo = findViewById(R.id.etCorreo);
        etIP = findViewById(R.id.etIP);
        btnFinalizar = findViewById(R.id.btnAcabar);

        btnFinalizar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String correo = etCorreo.getText().toString();
                String ip = etIP.getText().toString();

                if(validarCorreo(correo) && validarIP(ip)){

                    Intent intent = new Intent(MainActivity.this, SegundaActivity.class);
                    intent.putExtra("correo", correo);
                    intent.putExtra("ip", ip);
                    startActivity(intent);
                } else {
                    Toast.makeText(MainActivity.this,
                            "Correo o IP no válidos",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private boolean validarCorreo(String correo) {
        return Patterns.EMAIL_ADDRESS.matcher(correo).matches();
    }

    private boolean validarIP(String ip) {
        return Patterns.IP_ADDRESS.matcher(ip).matches();
    }
}