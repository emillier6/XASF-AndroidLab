package epsevg.edu.setupandroidstudio;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ListView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class SegundaActivity extends AppCompatActivity {

    // -------------------------------------------------------------------------
    // Componentes Bluetooth
    // -------------------------------------------------------------------------

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket bluetoothSocket;
    private BluetoothServerSocket bluetoothServerSocket;

    private InputStream inputStream;
    private OutputStream outputStream;

    private BluetoothDevice dispositivoSeleccionado;

    private static final UUID UUID_BT =
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    // -------------------------------------------------------------------------
    // Elementos de interfaz
    // -------------------------------------------------------------------------
    EditText etMensaje;
    Button btnActivarBluetooth, btnVisibleBluetooth, btnBuscarDispositivos, btnEsperarConexion, btnConectar,btnEnviar;
    TextView tvEstadoBluetooth, tvNombreDispositivo, tvMacBluetooth, tvEstadoConexion, tvChat;
    ListView listDispositivos;

    // -------------------------------------------------------------------------
    // Lista de dispositivos encontrados
    // -------------------------------------------------------------------------

    private final ArrayList<String> listaDispositivos = new ArrayList<>();
    private ArrayAdapter<String> adapterDispositivos;

    // -------------------------------------------------------------------------
    // BroadcastReceiver Bluetooth Discovery
    // -------------------------------------------------------------------------

    private final BroadcastReceiver bluetoothReceiver =
            new BroadcastReceiver() {

                @Override
                public void onReceive(Context context, Intent intent) {

                    String action = intent.getAction();

                    // -------------------------------------------------------------
                    // Dispositivo encontrado
                    // -------------------------------------------------------------

                    if (BluetoothDevice.ACTION_FOUND.equals(action)) {

                        BluetoothDevice dispositivo =
                                intent.getParcelableExtra(
                                        BluetoothDevice.EXTRA_DEVICE
                                );

                        if (dispositivo != null) {

                            try {

                                String nombre = dispositivo.getName();

                                if (nombre == null)
                                    nombre = "Dispositivo sin nombre";

                                String direccion =
                                        dispositivo.getAddress();

                                String info =
                                        nombre + "\n" + direccion;

                                // evitar duplicados
                                if (!listaDispositivos.contains(info)) {

                                    listaDispositivos.add(info);

                                    adapterDispositivos.notifyDataSetChanged();
                                }

                            } catch (SecurityException e) {

                                Toast.makeText(
                                        context,
                                        "Permiso Bluetooth requerido",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                    }

                    // -------------------------------------------------------------
                    // Fin búsqueda
                    // -------------------------------------------------------------

                    else if (
                            BluetoothAdapter.ACTION_DISCOVERY_FINISHED
                                    .equals(action)
                    ) {

                        Toast.makeText(
                                context,
                                "Búsqueda finalizada",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
            };

    // -------------------------------------------------------------------------
    // Launcher para activar Bluetooth
    // -------------------------------------------------------------------------

    private final ActivityResultLauncher<Intent> activarBluetoothLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> actualizarEstadoBluetooth()
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_segunda);

        // ---------------------------------------------------------------------
        // Inicializar BluetoothAdapter
        // ---------------------------------------------------------------------

        BluetoothManager bluetoothManager =
                (BluetoothManager) getSystemService(
                        Context.BLUETOOTH_SERVICE
                );

        bluetoothAdapter = bluetoothManager.getAdapter();

        // ---------------------------------------------------------------------
        // Vincular elementos XML
        // ---------------------------------------------------------------------

        tvEstadoBluetooth = findViewById(R.id.tvEstadoBluetooth);
        tvNombreDispositivo = findViewById(R.id.tvNombreDispositivo);
        tvMacBluetooth = findViewById(R.id.tvMacBluetooth);
        tvEstadoConexion = findViewById(R.id.tvEstadoConexion);

        btnActivarBluetooth = findViewById(R.id.btnActivarBluetooth);
        btnVisibleBluetooth = findViewById(R.id.btnVisibleBluetooth);
        btnBuscarDispositivos = findViewById(R.id.btnBuscarDispositivos);
        btnEsperarConexion = findViewById(R.id.btnEsperarConexion);
        btnConectar = findViewById(R.id.btnConectar);
        btnEnviar = findViewById(R.id.btnEnviar);

        listDispositivos = findViewById(R.id.listDispositivos);

        etMensaje = findViewById(R.id.etMensaje);

        tvChat = findViewById(R.id.tvChat);

        // ---------------------------------------------------------------------
        // Configurar ListView
        // ---------------------------------------------------------------------

        adapterDispositivos = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                listaDispositivos
        );

        listDispositivos.setAdapter(adapterDispositivos);

        // ---------------------------------------------------------------------
        // Verificar soporte Bluetooth
        // ---------------------------------------------------------------------

        if (bluetoothAdapter == null) {
            tvEstadoBluetooth.setText("Bluetooth no soportado");
            tvEstadoBluetooth.setTextColor(0xFFD32F2F);
            Toast.makeText(
                    this,
                    "Este dispositivo no soporta Bluetooth",
                    Toast.LENGTH_LONG
            ).show();
            deshabilitarBotones();
            return;
        }

        // ---------------------------------------------------------------------
        // Solicitar permisos Bluetooth Android 12+
        // ---------------------------------------------------------------------

        solicitarPermisosBluetooth();

        // ---------------------------------------------------------------------
        // Actualizar estado inicial
        // ---------------------------------------------------------------------

        actualizarEstadoBluetooth();

        // ---------------------------------------------------------------------
        // Botón activar Bluetooth
        // ---------------------------------------------------------------------

        btnActivarBluetooth.setOnClickListener(v -> {
            if (!bluetoothAdapter.isEnabled()) {
                Intent enableBtIntent =
                        new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                activarBluetoothLauncher.launch(enableBtIntent);
            } else {
                Toast.makeText(
                        this,
                        "Bluetooth ya está activado",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // ---------------------------------------------------------------------
        // Botón hacer visible dispositivo
        // ---------------------------------------------------------------------

        btnVisibleBluetooth.setOnClickListener(v -> {
            if (!bluetoothAdapter.isEnabled()) {
                Toast.makeText(
                        this,
                        "Activa Bluetooth primero",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            // Android 12+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.BLUETOOTH_ADVERTISE
                ) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(
                            this,
                            "Permiso BLUETOOTH_ADVERTISE no concedido",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
            }
            Intent discoverableIntent =
                    new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
            discoverableIntent.putExtra(
                    BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,
                    300
            );
            startActivity(discoverableIntent);
        });

        // ---------------------------------------------------------------------
        // Botón buscar dispositivos
        // ---------------------------------------------------------------------

        btnBuscarDispositivos.setOnClickListener(v -> {
            if (!bluetoothAdapter.isEnabled()) {
                Toast.makeText(
                        this,
                        "Activa Bluetooth primero",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            // Android 12+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.BLUETOOTH_SCAN
                ) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(
                            this,
                            "Permiso BLUETOOTH_SCAN requerido",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
            }

            // limpiar lista anterior
            listaDispositivos.clear();
            adapterDispositivos.notifyDataSetChanged();
            Toast.makeText(
                    this,
                    "Buscando dispositivos cercanos...",
                    Toast.LENGTH_SHORT
            ).show();

            // cancelar búsqueda previa si existe
            if (bluetoothAdapter.isDiscovering()) {
                bluetoothAdapter.cancelDiscovery();
            }

            // iniciar búsqueda real
            bluetoothAdapter.startDiscovery();
        });

        // ---------------------------------------------------------------------
        // Botón esperar conexion
        // ---------------------------------------------------------------------

        btnEsperarConexion.setOnClickListener(v -> iniciarServidorBluetooth());

        // ---------------------------------------------------------------------
        // Botón conectar
        // ---------------------------------------------------------------------

        btnConectar.setOnClickListener(v -> conectarDispositivo());

        // ---------------------------------------------------------------------
        // Click sobre dispositivo de la lista
        // ---------------------------------------------------------------------

        listDispositivos.setOnItemClickListener((parent, view, position, id) -> {
            try {
                Set<BluetoothDevice> dispositivos = bluetoothAdapter.getBondedDevices();
                int index = 0;

                for (BluetoothDevice dispositivo : dispositivos) {
                    if (index == position) {
                        dispositivoSeleccionado = dispositivo;
                        tvEstadoConexion.setText("Seleccionado: " + dispositivo.getName());
                        agregarMensajeChat(
                                "Sistema",
                                "Dispositivo seleccionado"
                        );
                        break;
                    }
                    index++;
                }
            } catch (SecurityException e) {
                Toast.makeText(
                        this,
                        "Permisos Bluetooth requeridos",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // ---------------------------------------------------------------------
        // Botón enviar mensaje
        // ---------------------------------------------------------------------

        btnEnviar.setOnClickListener(v -> {
            String mensaje = etMensaje.getText().toString().trim();

            if (mensaje.isEmpty()) {
                Toast.makeText(
                        this,
                        "Escribe un mensaje",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }
            if (outputStream == null) {
                Toast.makeText(
                        this,
                        "No hay conexión Bluetooth",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            new Thread(() -> {
                try {
                    outputStream.write((mensaje + "\n").getBytes());
                    runOnUiThread(() -> {
                        agregarMensajeChat("Yo", mensaje);
                        etMensaje.setText("");
                    });
                } catch (IOException e) {
                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Error enviando mensaje",
                                    Toast.LENGTH_SHORT
                            ).show()
                    );
                }
            }).start();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filtroFound =
                new IntentFilter(BluetoothDevice.ACTION_FOUND);
        registerReceiver(bluetoothReceiver, filtroFound);
        IntentFilter filtroFinished =
                new IntentFilter(
                        BluetoothAdapter.ACTION_DISCOVERY_FINISHED
                );
        registerReceiver(bluetoothReceiver, filtroFinished);
    }

    @Override
    protected void onPause() {
        super.onPause();

        unregisterReceiver(bluetoothReceiver);
    }

    // -------------------------------------------------------------------------
    // Solicitar permisos Bluetooth
    // -------------------------------------------------------------------------

    private void solicitarPermisosBluetooth() {
        ArrayList<String> permisos = new ArrayList<>();

        // ---------------------------------------------------------
        // Android 12+
        // ---------------------------------------------------------

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED) {

                permisos.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_SCAN
            ) != PackageManager.PERMISSION_GRANTED) {
                permisos.add(Manifest.permission.BLUETOOTH_SCAN);
            }
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_ADVERTISE
            ) != PackageManager.PERMISSION_GRANTED) {
                permisos.add(Manifest.permission.BLUETOOTH_ADVERTISE);
            }
        }

        // ---------------------------------------------------------
        // Localización (MUY IMPORTANTE)
        // ---------------------------------------------------------

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {
            permisos.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        // ---------------------------------------------------------
        // Solicitar permisos
        // ---------------------------------------------------------

        if (!permisos.isEmpty()) {
            ActivityCompat.requestPermissions(
                    this,
                    permisos.toArray(new String[0]),
                    200
            );
        }
    }

    // -------------------------------------------------------------------------
    // Actualizar estado Bluetooth
    // -------------------------------------------------------------------------

    private void actualizarEstadoBluetooth() {
        if (bluetoothAdapter == null) return;
        if (bluetoothAdapter.isEnabled()) {
            tvEstadoBluetooth.setText("Bluetooth activado");
            tvEstadoBluetooth.setTextColor(0xFF388E3C);

            // Android 12+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED) {
                    tvNombreDispositivo.setText("Permiso requerido");
                    tvMacBluetooth.setText("Permiso requerido");
                    return;
                }
            }
            try {
                String nombre = bluetoothAdapter.getName();

                if (nombre == null || nombre.isEmpty()) {
                    nombre = "Nombre no disponible";
                }
                tvNombreDispositivo.setText(nombre);
                tvMacBluetooth.setText("Oculta por Android moderno");
            } catch (Exception e) {
                tvNombreDispositivo.setText("Error lectura Bluetooth");
                tvMacBluetooth.setText("—");
                e.printStackTrace();
            }

        } else {
            tvEstadoBluetooth.setText("Bluetooth desactivado");
            tvEstadoBluetooth.setTextColor(0xFFD32F2F);
            tvNombreDispositivo.setText("—");
            tvMacBluetooth.setText("—");
        }
    }

    // -------------------------------------------------------------------------
    // Agregar mensaje al chat
    // -------------------------------------------------------------------------

    private void agregarMensajeChat(String remitente, String mensaje) {
        String chatActual = tvChat.getText().toString();
        String nuevoMensaje =
                chatActual +
                        "\n" +
                        remitente +
                        ": " +
                        mensaje;

        tvChat.setText(nuevoMensaje);
    }

    // -------------------------------------------------------------------------
    // Deshabilitar botones
    // -------------------------------------------------------------------------

    private void deshabilitarBotones() {
        btnActivarBluetooth.setEnabled(false);
        btnVisibleBluetooth.setEnabled(false);
        btnBuscarDispositivos.setEnabled(false);
        btnEnviar.setEnabled(false);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        actualizarEstadoBluetooth();
    }

    private void iniciarServidorBluetooth() {
        new Thread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED) {
                        runOnUiThread(() ->
                                Toast.makeText(
                                        this,
                                        "Permiso BLUETOOTH_CONNECT requerido",
                                        Toast.LENGTH_SHORT
                                ).show()
                        );
                        return;
                    }
                }

                bluetoothServerSocket = bluetoothAdapter.listenUsingRfcommWithServiceRecord("ServidorBluetooth", UUID_BT);

                runOnUiThread(() -> {
                    tvEstadoConexion.setText("Esperando conexión...");
                    agregarMensajeChat(
                            "Sistema",
                            "Esperando cliente Bluetooth"
                    );
                });

                bluetoothSocket = bluetoothServerSocket.accept();

                inputStream = bluetoothSocket.getInputStream();
                outputStream = bluetoothSocket.getOutputStream();
                escucharMensajes();

                runOnUiThread(() -> {
                    tvEstadoConexion.setText("Cliente conectado");
                    agregarMensajeChat(
                            "Sistema",
                            "Cliente conectado correctamente"
                    );
                });
            } catch (IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Error servidor Bluetooth",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        }).start();
    }

    private void conectarDispositivo() {
        if (dispositivoSeleccionado == null) {
            Toast.makeText(
                    this,
                    "Selecciona un dispositivo",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }
        new Thread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED) {
                        runOnUiThread(() ->
                                Toast.makeText(
                                        this,
                                        "Permiso BLUETOOTH_CONNECT requerido",
                                        Toast.LENGTH_SHORT
                                ).show()
                        );
                        return;
                    }
                }

                bluetoothSocket = dispositivoSeleccionado.createRfcommSocketToServiceRecord(UUID_BT);

                bluetoothSocket.connect();

                inputStream = bluetoothSocket.getInputStream();
                outputStream = bluetoothSocket.getOutputStream();
                escucharMensajes();

                runOnUiThread(() -> {
                    tvEstadoConexion.setText("Conectado al servidor");
                    agregarMensajeChat(
                            "Sistema",
                            "Conexión Bluetooth establecida"
                    );
                });
            } catch (IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "No se pudo conectar",
                                Toast.LENGTH_SHORT
                        ).show()
                );
            }
        }).start();
    }

    private void escucharMensajes() {
        new Thread(() -> {
            try {
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(inputStream)
                        );
                String mensaje;
                while ((mensaje = reader.readLine()) != null) {
                    String mensajeFinal = mensaje;
                    runOnUiThread(() ->
                            agregarMensajeChat(
                                    "Remoto",
                                    mensajeFinal
                            )
                    );
                }
            } catch (IOException e) {
                runOnUiThread(() ->
                        agregarMensajeChat(
                                "Sistema",
                                "Conexión cerrada"
                        )
                );
            }
        }).start();
    }
}