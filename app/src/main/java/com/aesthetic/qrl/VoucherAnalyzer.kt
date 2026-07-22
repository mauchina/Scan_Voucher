package com.aesthetic.qrl

import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class VoucherAnalyzer(
    private val onRawTextDetected: (String) -> Unit,
    private val onVoucherDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val allLines = visionText.textBlocks.flatMap { it.lines }
                    
                    // Feedback Vizuál: Buka liña ne'ebé iha númeru barak liu hodi hatudu iha UI
                    val bestLine = allLines.maxByOrNull { line -> line.text.count { it.isDigit() } }?.text ?: ""
                    onRawTextDetected(bestLine)

                    for (line in allLines) {
                        // Hamoos testu no korreje erro OCR ba númeru sira
                        val cleaned = line.text.uppercase()
                            .replace(" ", "").replace("-", "")
                            .replace("O", "0")
                            .replace("I", "1").replace("L", "1")
                            .replace("A", "4")
                            .replace("S", "5")
                            .replace("G", "6")
                            .replace("B", "8")
                        
                        // Foti de'it númeru sira
                        val digitOnly = cleaned.replace(Regex("[^0-9]"), "")
                        
                        // Lójika deteksaun: 12 (TIMOR TELEKOM), 13 (TELEMOR) ka 15 (TELKOMSEL)
                        if (digitOnly.length == 12 || digitOnly.length == 13 || digitOnly.length == 15) {
                            onVoucherDetected(digitOnly)
                            return@addOnSuccessListener
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("VoucherAnalyzer", "Erro OCR: ${e.message}")
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}
