package com.jhr.acelerometromodel

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.renderscript.ScriptGroup.Input
import android.text.InputFilter
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.DialogCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jhr.acelerometromodel.databinding.ActivityMainBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var index = 0

    private val windowSize = 100
    lateinit var vb : ActivityMainBinding

    // Declarar las ventanas y el índice como propiedades de la clase
    private val windowX = FloatArray(windowSize)
    private val windowY = FloatArray(windowSize)
    private val windowZ = FloatArray(windowSize)

    private var statusCapture = false
    private var isInit = false

    //para csv archivo.
    val csv = StringBuilder()

    //tiempo
    var tiempoMuestreo = 0L
    var tiempoInicial = 0L

    //tiempo ideal
    var tiempoIdeal = 0f
    val tiempoCaptura = 0.02f // segundos

    //actividad actual
    var actividadActual = "Ninguna"


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vb = ActivityMainBinding.inflate(layoutInflater)
        setContentView(vb.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        //iniciamos las filas
        csv.append("rawAccX,rawAccY,rawAccZ,timestamp,time_real,actividad\n")

        val modelPytorch = ModelPytorch(this)


        val accelerometerHelper = AccelerometerHelper(this, 50f,
            onDataUpdate = { x, y, z ->
                //windowX[index] = x
                //windowY[index] = y
                //windowZ[index] = z
                index++

                if(!statusCapture){
                    if(isInit){
                        isInit = false
                    }
                }else{
                    isInit = true
                    tiempoIdeal  += tiempoCaptura
                    tiempoMuestreo = System.currentTimeMillis() - tiempoInicial
                    csv.append("$x,$y,$z,$tiempoIdeal,$tiempoMuestreo,$actividadActual,\n")
                    runOnUiThread {
                        vb.sIndex.text = "Index: $index"
                    }

                    runOnUiThread {
                        vb.sx.text = "X: %.2f".format(x)
                        vb.sy.text = "Y: %.2f".format(y)
                        vb.sz.text = "Z: %.2f".format(z)
                    }
                }


            }
        )


        vb.btnCapture.setOnClickListener {
            if(!statusCapture) {
                statusCapture = true
                tiempoInicial = System.currentTimeMillis()
                vb.btnCapture.text = "Capturarando"
            }else{
                statusCapture = false
                vb.btnCapture.text = "Capturar"
            }
        }


        vb.btnTerminar.setOnClickListener {
            statusCapture = false
            //guardamos el archivo
            val fecha = SimpleDateFormat("dd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "data_acelerometro_$fecha.csv"
            val download = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(download, fileName)
            file.writeText(csv.toString())
            Toast.makeText(this, "Archivo guardado en Descargas", Toast.LENGTH_LONG).show()

            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", file)


            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(intent, "Compartir CSV"))
        }


        vb.btnModal.setOnClickListener {
            modal({

            })
        }


        vb.btnReiniciar.setOnClickListener {
            //reiniciamos todo
            index = 0
            tiempoMuestreo = 0L
            tiempoInicial = 0L
            tiempoIdeal = 0f
            actividadActual = "Ninguna"
            isInit = false
            statusCapture = false
            csv.clear()
            csv.append("rawAccX,rawAccY,rawAccZ,timestamp,time_real,actividad\n")
            vb.sIndex.text = "Index: 0"
            vb.sx.text = "X: 0.00"
            vb.sy.text = "Y: 0.00"
            vb.sz.text = "Z: 0.00"
            vb.btnCapture.text = "Capturar"
        }


        /*
        val accelerometerHelper = AccelerometerHelper(this, 50f,
            onDataUpdate = { x, y, z ->
                windowX[index] = x
                windowY[index] = y
                windowZ[index] = z
                index++
                runOnUiThread {
                    vb.sIndex.text = "Index: $index"
                }
                if (index == 100) {
                    val input = FloatArray(300) // 3 canales * 100 muestras
                    for (i in 0 until 100) {
                        input[i] = windowX[i]       // x[0..99]
                        input[i + 100] = windowY[i] // y[0..99]
                        input[i + 200] = windowZ[i] // z[0..99]
                    }
                    modelPytorch.inferencia(input) { scores ->
                        val maxIndex = scores.indices.maxByOrNull { scores[it] } ?: -1
                        val activities = arrayOf("Bajando Escaleras", "Caminando", "Corriendo", "De Pie", "Sentado",  "Subiendo Escaleras")
                        val activity = if (maxIndex != -1) activities[maxIndex] else "Desconocida"
                        runOnUiThread {
                            vb.sResultado.text = "Actividad: $activity indice: $maxIndex"
                        }
                    }
                    index = 0
                }
                runOnUiThread {
                    vb.sx.text = "X: %.2f".format(x)
                    vb.sy.text = "Y: %.2f".format(y)
                    vb.sz.text = "Z: %.2f".format(z)
                }
            }
        )*/
        accelerometerHelper.start()


    }

    private fun modal(function: (String) -> Unit) {
        val input = EditText(this)


        AlertDialog.Builder(this)
            .setTitle("Ingrese texto")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val texto = input.text.toString()
                //lowercase
                actividadActual = texto.lowercase()
                Toast.makeText(this, "Ingresó: $texto", Toast.LENGTH_SHORT).show()
                function(texto)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }


}