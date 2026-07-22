package com.aesthetic.qrl

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.aesthetic.qrl.ui.theme.QRLTheme
import java.util.concurrent.Executors

// Palet Warna Moderen (Cyber Dark)
val DarkBg = Color(0xFF0A0E14)
val NeonCyan = Color(0xFF00E5FF)
val ElectricPurple = Color(0xFF7000FF)
val GlassWhite = Color(0x1AFFFFFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QRLTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var hasCallPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED)
    }
    var hasPhoneStatePermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED)
    }
    
    var rawText by remember { mutableStateOf("Hein hela kode...") }
    var isFlashOn by remember { mutableStateOf(false) }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            hasCameraPermission = permissions[Manifest.permission.CAMERA] ?: hasCameraPermission
            hasCallPermission = permissions[Manifest.permission.CALL_PHONE] ?: hasCallPermission
            hasPhoneStatePermission = permissions[Manifest.permission.READ_PHONE_STATE] ?: hasPhoneStatePermission
        }
    )

    LaunchedEffect(Unit) {
        launcher.launch(arrayOf(
            Manifest.permission.CAMERA, 
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE
        ))
    }

    Surface(color = DarkBg, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission && hasCallPermission && hasPhoneStatePermission) {
                CameraPreview(
                    onRawTextDetected = { rawText = it },
                    onVoucherDetected = { voucher ->
                        when (voucher.length) {
                            12 -> isiPulsaOtomatis(context, voucher, "100", "TIMOR TELEKOM")
                            13 -> isiPulsaOtomatis(context, voucher, "*120*", "TELEMOR")
                            15 -> isiPulsaOtomatis(context, voucher, "*122*", "TELKOMSEL")
                        }
                    },
                    isFlashOn = isFlashOn,
                    onCameraReady = { cameraControl = it }
                )
                
                ScannerOverlay()

                // BAR ATAS - Header Aplikasaun
                Box(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp)) {
                    Column(modifier = Modifier.align(Alignment.CenterStart)) {
                        Text(
                            text = "SCAN PULSA",
                            color = NeonCyan,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1).sp
                        )
                        Text(
                            text = "AUTOMATIKA",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }

                    IconButton(
                        onClick = { isFlashOn = !isFlashOn; cameraControl?.enableTorch(isFlashOn) },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(CircleShape)
                            .background(if (isFlashOn) NeonCyan else GlassWhite)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Flash",
                            tint = if (isFlashOn) DarkBg else Color.White
                        )
                    }
                }

                // PANEL OKOS - Feedback Deteksaun
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 70.dp)
                        .navigationBarsPadding()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Brush.verticalGradient(listOf(GlassWhite, Color(0x0AFFFFFF))))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(28.dp))
                            .padding(24.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CameraAlt, null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "DETEKSAUN REAL-TIME",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.5.sp
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (rawText.isBlank()) "Hein hela kode..." else rawText,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(0.3f).height(3.dp).clip(CircleShape),
                            color = NeonCyan,
                            trackColor = Color.White.copy(alpha = 0.1f)
                        )
                    }
                }

                // DEVELOPER CREDIT - Frenky Info23
                Text(
                    text = "develop by Frenky Info23",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .navigationBarsPadding()
                )

            } else {
                PermissionDeniedScreen {
                    launcher.launch(arrayOf(
                        Manifest.permission.CAMERA, 
                        Manifest.permission.CALL_PHONE, 
                        Manifest.permission.READ_PHONE_STATE
                    ))
                }
            }
        }
    }
}

@Composable
fun ScannerOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val laserY by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "laser"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val rectWidth = size.width * 0.85f
        val rectHeight = 160.dp.toPx()
        val left = (size.width - rectWidth) / 2
        val top = (size.height - rectHeight) / 2
        val rect = Rect(Offset(left, top), Size(rectWidth, rectHeight))

        val path = Path().apply { addRoundRect(RoundRect(rect, CornerRadius(24.dp.toPx()))) }
        drawContext.canvas.save()
        drawContext.canvas.clipPath(path, ClipOp.Difference)
        drawRect(DarkBg.copy(alpha = 0.75f))
        drawContext.canvas.restore()

        drawRoundRect(
            brush = Brush.sweepGradient(listOf(NeonCyan, ElectricPurple, NeonCyan)),
            topLeft = Offset(left, top),
            size = Size(rectWidth, rectHeight),
            cornerRadius = CornerRadius(24.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )

        val laserPos = top + (rectHeight * laserY)
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, NeonCyan, Color.Transparent)),
            start = Offset(left + 25.dp.toPx(), laserPos),
            end = Offset(left + rectWidth - 25.dp.toPx(), laserPos),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CameraPreview(
    onRawTextDetected: (String) -> Unit,
    onVoucherDetected: (String) -> Unit,
    isFlashOn: Boolean,
    onCameraReady: (CameraControl) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val previewView = remember { 
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE } 
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    var isDialing by remember { mutableStateOf(false) }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize()) { view ->
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(executor, VoucherAnalyzer(onRawTextDetected, { voucher ->
                        if (!isDialing && (voucher.length == 12 || voucher.length == 13 || voucher.length == 15)) {
                            isDialing = true
                            onVoucherDetected(voucher)
                            view.postDelayed({ isDialing = false }, 10000)
                        }
                    }))
                }
            try {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis)
                onCameraReady(camera.cameraControl)
                camera.cameraControl.enableTorch(isFlashOn)
            } catch (e: Exception) { e.printStackTrace() }
        }, ContextCompat.getMainExecutor(context))
    }
}

@Composable
fun PermissionDeniedScreen(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(80.dp).clip(CircleShape).background(GlassWhite),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Bolt, null, tint = NeonCyan, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Lisensa Presiza", color = NeonCyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "Aplikasaun ne'e presiza kâmera, telfone, no hatene SIM hodi ense pulsa automatikamente.",
            color = Color.White.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(40.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(56.dp).fillMaxWidth()
        ) {
            Text("FÓ LISENSA AGORA", color = DarkBg, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@SuppressLint("MissingPermission")
fun isiPulsaOtomatis(context: Context, nomorVoucher: String, kodeOperator: String, operatorName: String) {
    // TIMOR TELEKOM lójika espesiál: 100 + númeru (la uza * no #)
    val ussdCode = if (operatorName == "TIMOR TELEKOM") {
        "$kodeOperator$nomorVoucher"
    } else {
        "$kodeOperator$nomorVoucher#"
    }
    
    val encodedUssd = Uri.encode(ussdCode)
    val intent = Intent(Intent.ACTION_CALL).apply {
        data = Uri.parse("tel:$encodedUssd")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
    val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager

    if (context.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            val subs = subscriptionManager.activeSubscriptionInfoList
            val accounts = telecomManager.callCapablePhoneAccounts
            
            if (subs != null && accounts != null) {
                for (info in subs) {
                    val label = info.displayName.toString().lowercase()
                    val carrier = info.carrierName.toString().lowercase()
                    
                    val isMatch = when (operatorName) {
                        "TIMOR TELEKOM" -> label.contains("timor") || label.contains("tt") || carrier.contains("timor") || label.contains("telekom")
                        "TELEMOR" -> label.contains("telemor") || label.contains("tmor") || carrier.contains("telemor")
                        "TELKOMSEL" -> label.contains("telkomsel") || label.contains("tsel") || carrier.contains("telkomsel")
                        else -> false
                    }
                    
                    if (isMatch) {
                        for (handle in accounts) {
                            if (handle.id.contains(info.subscriptionId.toString()) || handle.id.contains(info.iccId)) {
                                intent.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
                                intent.putExtra("com.android.phone.extra.slot", info.simSlotIndex)
                                break
                            }
                        }
                    }
                }
            }
        }
        Toast.makeText(context, "Ense pulsa $operatorName automatikamente...", Toast.LENGTH_SHORT).show()
        context.startActivity(intent)
    } else {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encodedUssd")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(dialIntent)
    }
}
