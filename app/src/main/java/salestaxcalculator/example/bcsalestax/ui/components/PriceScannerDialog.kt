package salestaxcalculator.example.bcsalestax.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import salestaxcalculator.example.bcsalestax.domain.PriceTagParser
import java.text.NumberFormat
import java.util.concurrent.Executors

private val ScannerBg = Color(0xFF0C0E12)
private val ScannerSurface = Color(0xFF151921)
private val ScannerBorder = Color(0xFF2A313E)
private val ScannerAccent = Color(0xFF60A5FA)
private val ScannerOnAccent = Color(0xFF091326)
private val ScannerTonalBg = Color(0xFF1C2942)
private val ScannerTonalText = Color(0xFFBFDBFE)
private val ScannerText = Color(0xFFF3F5F8)
private val ScannerSubtext = Color(0xFF98A2B3)

/**
 * Full-screen in-activity scanner overlay (avoids Android 15/16 Dialog inset clipping
 * and SurfaceView z-order issues on edge-to-edge devices such as Samsung S25 Ultra).
 */
@Composable
fun PriceScannerDialog(
    effectiveTaxRate: Double,
    regionLabel: String,
    onSelectPrice: (Double) -> Unit,
    onAddToCart: (Double) -> Unit = { onSelectPrice(it) },
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ScannerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScannerBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ScannerSurface,
                        border = BorderStroke(1.dp, ScannerBorder),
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
                            color = ScannerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$regionLabel · Live OCR",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScannerSubtext,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = if (torchEnabled) ScannerAccent else ScannerSurface,
                    border = if (!torchEnabled) BorderStroke(1.dp, ScannerBorder) else null,
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(onClick = { torchEnabled = !torchEnabled }) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = "Toggle Flashlight",
                            tint = if (torchEnabled) ScannerOnAccent else ScannerText
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (hasCameraPermission) {
                val activePrice = lockedPrice ?: 0.0
                val afterTax = activePrice * (1.0 + effectiveTaxRate / 100.0)
                val currency = NumberFormat.getCurrencyInstance()

                Surface(
                    color = ScannerSurface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, ScannerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = if (lockedPrice != null) "Locked Price (pre-tax)" else "Point at a price tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScannerSubtext
                                )
                                Text(
                                    text = currency.format(activePrice),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.Bold,
                                    color = ScannerText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Total with Tax",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScannerAccent
                                )
                                Text(
                                    text = currency.format(afterTax),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ScannerAccent,
                                    maxLines = 1,
                                    softWrap = false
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = ScannerTonalBg,
                                    contentColor = ScannerTonalText,
                                    disabledContainerColor = ScannerBg,
                                    disabledContentColor = ScannerSubtext.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Use Price",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScannerAccent,
                                    contentColor = ScannerOnAccent,
                                    disabledContainerColor = ScannerBorder,
                                    disabledContentColor = ScannerSubtext.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add to Cart",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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

                // Dark scrim + corner reticle + scrollable detected tags
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ScannerBg.copy(alpha = 0.36f))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ViewfinderReticle(modifier = Modifier.fillMaxSize())

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ScannerSurface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, ScannerBorder)
                        ) {
                            Text(
                                text = if (detectedPrices.isEmpty()) {
                                    "Point at any price tag or receipt..."
                                } else {
                                    "${detectedPrices.size} ${if (detectedPrices.size == 1) "price" else "prices"} detected · tap to lock"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = ScannerAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        val currency = NumberFormat.getCurrencyInstance()
                        detectedPrices.take(3).forEach { tagPrice ->
                            val isLocked = lockedPrice == tagPrice
                            val afterTax = tagPrice * (1.0 + effectiveTaxRate / 100.0)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ScannerSurface.copy(alpha = 0.94f),
                                border = BorderStroke(
                                    width = if (isLocked) 2.dp else 1.dp,
                                    color = if (isLocked) ScannerAccent else ScannerBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { lockedPrice = tagPrice }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isLocked) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Locked",
                                                    tint = ScannerAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isLocked) "Locked Shelf Price" else "Detected Price",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isLocked) ScannerAccent else ScannerSubtext
                                            )
                                        }
                                        Text(
                                            text = currency.format(tagPrice),
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.Bold,
                                            color = ScannerText,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "After ${formatCleanRate(effectiveTaxRate)}% Tax",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ScannerAccent
                                        )
                                        Text(
                                            text = currency.format(afterTax),
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ScannerAccent,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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
                        containerColor = ScannerAccent,
                        contentColor = ScannerOnAccent
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Allow Camera", fontWeight = FontWeight.Bold)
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
        drawLine(ScannerAccent, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
        drawLine(ScannerAccent, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
        // Top-right
        drawLine(ScannerAccent, Offset(w, 0f), Offset(w - len, 0f), stroke, StrokeCap.Round)
        drawLine(ScannerAccent, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(ScannerAccent, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
        drawLine(ScannerAccent, Offset(0f, h), Offset(0f, h - len), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(ScannerAccent, Offset(w, h), Offset(w - len, h), stroke, StrokeCap.Round)
        drawLine(ScannerAccent, Offset(w, h), Offset(w, h - len), stroke, StrokeCap.Round)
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
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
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
