package com.jhr.acelerometromodel

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jhr.acelerometromodel.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private var index = 0

    private val windowSize = 50
    lateinit var vb : ActivityMainBinding

    // Declarar las ventanas y el índice como propiedades de la clase
    private val windowX = FloatArray(windowSize)
    private val windowY = FloatArray(windowSize)
    private val windowZ = FloatArray(windowSize)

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

        val modelPytorch = ModelPytorch(this)

        val accelerometerHelper = AccelerometerHelper(this, 20f,
            onDataUpdate = { x, y, z ->
                windowX[index] = x
                windowY[index] = y
                windowZ[index] = z
                index++
                runOnUiThread {
                    vb.sIndex.text = "Index: $index"
                }
                if (index == windowSize) {
                    val input = FloatArray(300) // 3 canales * 100 muestras
                    for (i in 0 until 100) {
                        input[i] = windowX[i]       // x[0..99]
                        input[i + 100] = windowY[i] // y[0..99]
                        input[i + 200] = windowZ[i] // z[0..99]
                    }
                    modelPytorch.inferencia(input) { scores ->
                        val maxIndex = scores.indices.maxByOrNull { scores[it] } ?: -1
                        val activities = arrayOf("caminando", "corriendo", "levantandose", "quito", "sentandose")
                        Log.d("ResultadoNeuronal","Actividad: ${if (maxIndex != -1) activities[maxIndex] else "Desconocida"} indice: $maxIndex")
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
        )
        accelerometerHelper.start()


    }


}