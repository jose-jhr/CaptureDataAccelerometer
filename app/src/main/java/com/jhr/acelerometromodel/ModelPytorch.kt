package com.jhr.acelerometromodel

import android.content.Context
import org.pytorch.IValue
import org.pytorch.Module
import org.pytorch.Tensor
import java.io.File
import java.io.FileOutputStream

class ModelPytorch(val context: Context) {

        var module: Module

        init {
            module = Module.load(assetFilePath(context, "model_android.pt"))
        }

    // Función auxiliar para cargar desde assets
    fun assetFilePath(context: Context, assetName: String): String {
        val file = File(context.filesDir, assetName)
        if (!file.exists()) {
            context.assets.open(assetName).use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
        }
        return file.absolutePath
    }

    fun inferencia(input: FloatArray, windowSize: Int, callback: (scores: FloatArray) -> Unit) {
        // Para hacer inferencia:
        val inputTensor = Tensor.fromBlob(input, longArrayOf(1, 3, windowSize.toLong()))
        val outputTensor = module.forward(IValue.from(inputTensor)).toTensor()
        val scores = outputTensor.dataAsFloatArray
        callback(scores)
    }

}