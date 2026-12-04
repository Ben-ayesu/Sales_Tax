package salestaxcalculator.example.bcsalestax.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import salestaxcalculator.example.bcsalestax.domain.PriceTagParser
import java.text.NumberFormat
import java.util.concurrent.Executors

private val ScannerBg = Color(0xFF051425)
private val ScannerSurface = Color(0xFF0D1C2E)
private val ScannerMint = Color(0xFF68DBA9)
private val ScannerOnMint = Color(0xFF003825)
private val ScannerText = Color(0xFFD5E3FC)
private val ScannerSubtext = Color(0xFF94A8BF)

@Composable
fun PriceScannerDialog(
    effectiveTaxRate: Double,
    regionLabel: String,
    onSelectPrice: (Double) -> Unit,
    onAddToCart: (Double) -> Unit = { onSelectPrice(it) },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var detectedPrices by remember { mutableStateOf<List<Double>>(emptyList()) }
    var lockedPrice by remember { mutableStateOf<Double?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(torchEnabled)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = ScannerBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with Close + Title + Torch Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ScannerSurface,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = ScannerText)
                            }
                        }
                        Column {
                            Text(
                                text = "Price Tag Scanner",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ScannerText
                            )
                            Text(
                                text = "$regionLabel • Live OCR",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerSubtext
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (torchEnabled) ScannerMint else ScannerSurface,
                        modifier = Modifier.size(40.dp)
                    ) {
                        IconButton(onClick = { torchEnabled = !torchEnabled }) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = "Toggle Flashlight",
                                tint = if (torchEnabled) ScannerOnMint else ScannerText
                            )
                        }
                    }
                }

                if (hasCameraPermission) {
                    // Live Camera Viewfinder with Stitch Corner Brackets & Detected Tags Overlay
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        CameraOcrPreview(
                            onCameraBound = { boundCamera = it },
                            onPricesDetected = { prices ->
                                if (prices.isNotEmpty()) {
                                    detectedPrices = prices
                                    if (lockedPrice == null) {
                                        lockedPrice = prices.first()
                                    }
                                }
                            }
                        )

                        // Semi-transparent dark scrim + Corner Reticle Frame + Detected Tags
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ScannerBg.copy(alpha = 0.42f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ViewfinderReticle(modifier = Modifier.fillMaxSize())

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ScannerSurface.copy(alpha = 0.92f)
                                ) {
                                    Text(
                                        text = if (detectedPrices.isEmpty()) {
                                            "Point at any price tag..."
                                        } else {
                                            "${detectedPrices.size} price ${if (detectedPrices.size == 1) "tag" else "tags"} detected"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ScannerMint,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }

                                val currency = NumberFormat.getCurrencyInstance()
                                detectedPrices.take(3).forEach { tagPrice ->
                                    val isLocked = lockedPrice == tagPrice
                                    val afterTax = tagPrice * (1.0 + effectiveTaxRate / 100.0)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = ScannerSurface.copy(alpha = 0.92f),
                                        border = BorderStroke(
                                            width = if (isLocked) 2.dp else 1.dp,
                                            color = if (isLocked) ScannerMint else ScannerSubtext.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { lockedPrice = tagPrice }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Detected Shelf Price",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ScannerSubtext
                                                )
                                                Text(
                                                    text = currency.format(tagPrice),
                                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                                                    fontWeight = FontWeight.Bold,
                                                    color = ScannerText
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "After ${formatCleanRate(effectiveTaxRate)}% Tax",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ScannerMint
                                                )
                                                Text(
                                                    text = currency.format(afterTax),
                                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = ScannerMint
                                                )
                                            }
                                        }
                                    }
                                }

                                if (detectedPrices.isNotEmpty()) {
                                    Text(
                                        text = "Tap a detected tag to lock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ScannerSubtext
                                    )
                                }
                            }
                        }
                    }

                    // Stitch Bottom Locked Price Dock with Dual CTAs
                    Surface(
                        color = ScannerSurface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        val activePrice = lockedPrice ?: 0.0
                        val afterTax = activePrice * (1.0 + effectiveTaxRate / 100.0)
                        val currency = NumberFormat.getCurrencyInstance()

                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "Locked Price (pre-tax)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ScannerSubtext
                                    )
                                    Text(
                                        text = currency.format(activePrice),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.Bold,
                                        color = ScannerText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total with Tax",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ScannerMint
                                    )
                                    Text(
                                        text = currency.format(afterTax),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ScannerMint
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        if (activePrice > 0.0) {
                                            onSelectPrice(activePrice)
                                            onDismiss()
                                        }
                                    },
                                    enabled = activePrice > 0.0,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color(0xFF1F4636),
                                        contentColor = ScannerMint
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Use in Calculator", fontWeight = FontWeight.SemiBold)
                                }

                                Button(
                                    onClick = {
                                        if (activePrice > 0.0) {
                                            onAddToCart(activePrice)
                                            onDismiss()
                                        }
                                    },
                                    enabled = activePrice > 0.0,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ScannerMint,
                                        contentColor = ScannerOnMint
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add to Cart", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Camera Permission Needed",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ScannerText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Allow camera access to scan store price tags and see live after-tax totals.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = ScannerSubtext
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { launcher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScannerMint,
                                contentColor = ScannerOnMint
                            ),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Allow Camera", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewfinderReticle(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val len = 28.dp.toPx()
        val stroke = 3.dp.toPx()
        val w = size.width
        val h = size.height
        // Top-left
        drawLine(ScannerMint, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
        drawLine(ScannerMint, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
        // Top-right
        drawLine(ScannerMint, Offset(w, 0f), Offset(w - len, 0f), stroke, StrokeCap.Round)
        drawLine(ScannerMint, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(ScannerMint, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
        drawLine(ScannerMint, Offset(0f, h), Offset(0f, h - len), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(ScannerMint, Offset(w, h), Offset(w - len, h), stroke, StrokeCap.Round)
        drawLine(ScannerMint, Offset(w, h), Offset(w, h - len), stroke, StrokeCap.Round)
    }
}

private fun formatCleanRate(rate: Double): String {
    return if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.2f".format(rate).trimEnd('0').trimEnd('.')
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraOcrPreview(
    onCameraBound: (Camera) -> Unit,
    onPricesDetected: (List<Double>) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            recognizer.close()
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage != null) {
                                    val inputImage = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )
                                    recognizer.process(inputImage)
                                        .addOnSuccessListener { visionText ->
                                            val prices = PriceTagParser.extractCandidatePrices(visionText.text)
                                            onPricesDetected(prices)
                                        }
                                        .addOnCompleteListener {
                                            imageProxy.close()
                                        }
                                } else {
                                    imageProxy.close()
                                }
                            }
                        }

                    cameraProvider.unbindAll()
                    val cam = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraBound(cam)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
