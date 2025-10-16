package com.jhr.acelerometromodel

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jhr.acelerometromodel.databinding.ActivityMainBinding
import com.jjoe64.graphview.series.DataPoint
import com.jjoe64.graphview.series.LineGraphSeries
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var index = 0

    private val windowSize = 50
    lateinit var vb : ActivityMainBinding

    // Declarar las ventanas y el índice como propiedades de la clase
    private val xBuffer = FloatArray(windowSize)
    private val yBuffer = FloatArray(windowSize)
    private val zBuffer = FloatArray(windowSize)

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

    private var bufferIndex = 0

    val xSeries = LineGraphSeries<DataPoint>()
    val ySeries = LineGraphSeries<DataPoint>()
    val zSeries = LineGraphSeries<DataPoint>()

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

        vb.graph.addSeries(xSeries)
        vb.graph.addSeries(ySeries)
        vb.graph.addSeries(zSeries)
        vb.graph.viewport.isYAxisBoundsManual = true
        vb.graph.viewport.isXAxisBoundsManual = true
        vb.graph.viewport.setMinY(-15.0)
        vb.graph.viewport.setMaxY(15.0)

        xSeries.color = Color.BLUE
        ySeries.color = Color.RED
        zSeries.color = Color.GREEN

        xSeries.title = "X"
        ySeries.title = "Y"
        zSeries.title = "Z"

        vb.graph.legendRenderer.isVisible = true
        vb.graph.legendRenderer.align = com.jjoe64.graphview.LegendRenderer.LegendAlign.TOP


        //radio group
        vb.radioGroup.setOnCheckedChangeListener { group, checkedId ->
            when(checkedId){
                R.id.opcionLevantandose -> {actividadActual = "levantandose" }
                R.id.opcionSentandose -> {actividadActual = "sentandose" }
                R.id.opcionCaminando -> {actividadActual = "caminando" }
                R.id.opcionCorriendo -> {actividadActual = "corriendo" }
                R.id.opcionGirandoDerecha -> {actividadActual = "girando_derecha" }
                R.id.opcionGirandoIzquierda -> {actividadActual = "girando_izquierda" }
                R.id.opcionQuieto -> {actividadActual = "quieto" }
            }
            Toast.makeText(this, "Actividad seleccionada: $actividadActual", Toast.LENGTH_SHORT).show()
        }


        //iniciamos las filas
        csv.append("rawAccX,rawAccY,rawAccZ,timestamp,time_real,actividad\n")

        val modelPytorch = ModelPytorch(this)


        val accelerometerHelper = AccelerometerHelper(this, 50f,
            onDataUpdate = { x, y, z ->
                if (isInit){
                    xBuffer[bufferIndex] = x
                    yBuffer[bufferIndex] = y
                    zBuffer[bufferIndex] = z
                    index++

                    bufferIndex = (bufferIndex + 1) % windowSize

                    if (bufferIndex == 0) {
                        // Buffer lleno: crear ventana y predecir
                        val window = FloatArray(windowSize * 3)
                        for (i in 0 until windowSize) {
                            window[i] = xBuffer[i]
                            window[i + windowSize] = yBuffer[i]
                            window[i + 2 * windowSize] = zBuffer[i]
                        }
                        modelPytorch.inferencia(window,windowSize) { scores ->
                            val maxIndex = scores.indices.maxByOrNull { scores[it] } ?: -1
                            val activities = arrayOf("caminando", "corriendo", "levantandose", "quieto", "sentandose")
                            Log.d("ResultNeuronal", "Scores: ${scores.joinToString(", ")}")
                            val activity = if (maxIndex != -1) activities[maxIndex] else "Desconocida"
                            runOnUiThread {
                                vb.sResultado.text = "Actividad: $activity indice: $maxIndex"
                            }
                        }
                        index = 0
                    }

                }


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
                        //graficamos los datos provenientes del acelerometro
                        graficar(x.toDouble(), y.toDouble(), z.toDouble(),tiempoIdeal.toDouble())
                    }

                    runOnUiThread {
                        vb.sx.text = "X: %.2f".format(x)
                        vb.sy.text = "Y: %.2f".format(y)
                        vb.sz.text = "Z: %.2f".format(z)
                    }

                    /*
                    if (index == windowSize){
                        val input = FloatArray(3 * windowSize) // 3 canales * 100 muestras
                        for (i in 0 until windowSize) {
                            input[i] = windowX[i]       // x[0..99]
                            input[i + windowSize] = windowY[i] // y[0..99]
                            input[i + 2 * windowSize] = windowZ[i] // z[0..99]
                        }
                        modelPytorch.inferencia(input) { scores ->
                            val maxIndex = scores.indices.maxByOrNull { scores[it] } ?: -1
                            val activities = arrayOf("caminando", "corriendo", "levantandose", "quieto", "sentandose")
                            Log.d("ResultNeuronal", "Scores: ${scores.joinToString(", ")}")
                            val activity = if (maxIndex != -1) activities[maxIndex] else "Desconocida"
                            runOnUiThread {
                                vb.sResultado.text = "Actividad: $activity indice: $maxIndex"
                            }
                        }
                        index = 0
                    }*/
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

            val uri = FileProvider.getUriForFile(this, "${applicationContext.packageName}.provider", file)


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

    private fun graficar(x: Double, y: Double, z: Double, time: Double) {
        xSeries.appendData(DataPoint(time, x), true, 200)
        ySeries.appendData(DataPoint(time, y), true, 200)
        zSeries.appendData(DataPoint(time, z), true, 200)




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