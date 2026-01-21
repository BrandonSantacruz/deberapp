package com.example.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val permisoUbicacion = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
        val permisoCamara = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

        var fotoBitmap by mutableStateOf<ImageBitmap?>(null)

        val tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
            if (bmp != null) fotoBitmap = bmp.asImageBitmap()
        }

        setContent {
            MaterialTheme {
                RegistroAccidente(
                    pedirUbicacion = { permisoUbicacion.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                    obtenerUbicacion = { onResult ->
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                            == PackageManager.PERMISSION_GRANTED) {

                            // Ubi
                            CoroutineScope(Dispatchers.IO).launch {
                                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                    val text = if (loc != null) "Lat: ${loc.latitude} | Lon: ${loc.longitude}"
                                    else "No se obtuvo ubicación"
                                    onResult(text)
                                }
                            }

                        } else onResult("Permiso no concedido")
                    },
                    pedirCamara = {
                        permisoCamara.launch(Manifest.permission.CAMERA)
                        tomarFoto.launch(null)
                    },
                    foto = fotoBitmap,
                    guardar = {
                        CoroutineScope(Dispatchers.Main).launch {
                            try {
                                val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
                                } else {
                                    @Suppress("DEPRECATION")
                                    vibrator.vibrate(300)
                                }
                                Toast.makeText(this@MainActivity, "Guardado con éxito 😎", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                e.printStackTrace()
                                Toast.makeText(this@MainActivity, "Error al guardar", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun RegistroAccidente(
    pedirUbicacion: () -> Unit,
    obtenerUbicacion: ((String) -> Unit) -> Unit,
    pedirCamara: () -> Unit,
    foto: ImageBitmap?,
    guardar: () -> Unit
) {
    var tipo by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf("") }
    var matricula by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var cedula by remember { mutableStateOf("") }
    var obs by remember { mutableStateOf("") }
    var ubicacion by remember { mutableStateOf("Ubicación no obtenida") }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text("Formulario accidente", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(tipo, { tipo = it }, label = { Text("Tipo de accidente") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(fecha, { fecha = it }, label = { Text("Fecha del siniestro") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(matricula, { matricula = it }, label = { Text("Matrícula") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre conductor") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            cedula, { cedula = it },
            label = { Text("Cédula") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(obs, { obs = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth().height(100.dp))
        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = pedirUbicacion, modifier = Modifier.fillMaxWidth()) { Text("Pedir permiso") }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { obtenerUbicacion { ubicacion = it } }, modifier = Modifier.fillMaxWidth()) { Text("Obtener ubicación") }
        Spacer(modifier = Modifier.height(8.dp))
        Text(ubicacion)

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = pedirCamara, modifier = Modifier.fillMaxWidth()) { Text("Tomar foto") }
        Spacer(modifier = Modifier.height(8.dp))
        foto?.let {
            Image(bitmap = it, contentDescription = "Foto accidente", modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), contentScale = ContentScale.Crop)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = guardar,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C), contentColor = Color.White)
        ) { Text("Guardar") }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
