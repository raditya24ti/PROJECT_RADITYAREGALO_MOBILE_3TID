package com.example.rrf_lays.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.rrf_lays.data.api.ApiErrorHelper
import com.example.rrf_lays.data.api.OutletApiService
import com.example.rrf_lays.data.api.ProdukApiService
import com.example.rrf_lays.data.api.SupabaseClient
import com.example.rrf_lays.databinding.ActivityScanQrBinding
import com.example.rrf_lays.util.QrUtils
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanQrActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanQrBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var scanner: BarcodeScanner

    private val produkApi by lazy { SupabaseClient.create<ProdukApiService>() }
    private val outletApi by lazy { SupabaseClient.create<OutletApiService>() }

    private var camera: Camera? = null
    private var isTorchOn = false
    private var isProcessing = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Izin kamera ditolak — kamu tetap bisa memilih QR dari Galeri", Toast.LENGTH_LONG).show()
            binding.tvHint.text = "Izin kamera ditolak — kamu tetap bisa memilih QR dari Galeri"
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scanFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanQrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()
        scanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )

        binding.btnBack.setOnClickListener { finish() }

        binding.btnTorch.setOnClickListener {
            camera?.let {
                isTorchOn = !isTorchOn
                it.cameraControl.enableTorch(isTorchOn)
            }
        }

        binding.btnGallery.setOnClickListener {
            pickImageLauncher.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        checkCameraPermission()
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage != null && !isProcessing) {
                    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                    scanner.process(image)
                        .addOnSuccessListener { barcodes ->
                            for (barcode in barcodes) {
                                val rawValue = barcode.rawValue
                                if (!rawValue.isNullOrBlank() && !isProcessing) {
                                    isProcessing = true
                                    vibrate()
                                    runOnUiThread {
                                        handleResult(rawValue)
                                    }
                                    break
                                }
                            }
                        }
                        .addOnFailureListener {
                            // ignore frame failure
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun scanFromUri(uri: Uri) {
        isProcessing = true
        try {
            val image = InputImage.fromFilePath(this, uri)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty() && barcodes[0].rawValue != null) {
                        handleResult(barcodes[0].rawValue!!)
                    } else {
                        Toast.makeText(this, "QR tidak ditemukan di gambar ini", Toast.LENGTH_SHORT).show()
                        isProcessing = false
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Gagal membaca gambar", Toast.LENGTH_SHORT).show()
                    isProcessing = false
                }
        } catch (e: IOException) {
            Toast.makeText(this, "Gagal memuat file gambar: ${e.message}", Toast.LENGTH_SHORT).show()
            isProcessing = false
        }
    }

    private fun vibrate() {
        try {
            val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(80)
            }
        } catch (_: Exception) {
        }
    }

    private fun handleResult(raw: String) {
        val parsed = QrUtils.parsePayload(raw)
        if (parsed != null) {
            val (type, id) = parsed
            if (type == "produk") {
                fetchProduk(id)
            } else if (type == "outlet") {
                fetchOutlet(id)
            } else {
                showUnknownDialog(raw)
            }
        } else if (raw.startsWith("http", ignoreCase = true)) {
            AlertDialog.Builder(this)
                .setTitle("Buka Tautan?")
                .setMessage(raw)
                .setPositiveButton("Buka") { dialog, _ ->
                    dialog.dismiss()
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw)))
                    isProcessing = false
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.dismiss()
                    isProcessing = false
                }
                .setOnCancelListener {
                    isProcessing = false
                }
                .show()
        } else {
            showUnknownDialog(raw)
        }
    }

    private fun fetchProduk(id: Long) {
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    produkApi.getById("eq.$id")
                }
                if (response.isSuccessful) {
                    val list = response.body()
                    if (!list.isNullOrEmpty()) {
                        val produk = list[0]
                        val sheet = ProdukResultBottomSheet(produk) {
                            isProcessing = false
                        }
                        sheet.show(supportFragmentManager, "ProdukResultBottomSheet")
                    } else {
                        AlertDialog.Builder(this@ScanQrActivity)
                            .setTitle("Tidak Ditemukan")
                            .setMessage("Produk tidak ditemukan / sudah tidak tersedia.")
                            .setPositiveButton("OK") { dialog, _ ->
                                dialog.dismiss()
                                isProcessing = false
                            }
                            .setOnCancelListener { isProcessing = false }
                            .show()
                    }
                } else {
                    val err = ApiErrorHelper.parseError(response)
                    Toast.makeText(this@ScanQrActivity, err, Toast.LENGTH_LONG).show()
                    isProcessing = false
                }
            } catch (e: Exception) {
                Toast.makeText(this@ScanQrActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                isProcessing = false
            }
        }
    }

    private fun fetchOutlet(id: Long) {
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    outletApi.getById("eq.$id")
                }
                if (response.isSuccessful) {
                    val list = response.body()
                    if (!list.isNullOrEmpty()) {
                        val outlet = list[0]
                        val sheet = OutletResultBottomSheet(outlet) {
                            isProcessing = false
                        }
                        sheet.show(supportFragmentManager, "OutletResultBottomSheet")
                    } else {
                        AlertDialog.Builder(this@ScanQrActivity)
                            .setTitle("Tidak Ditemukan")
                            .setMessage("Outlet tidak ditemukan / sudah tidak tersedia.")
                            .setPositiveButton("OK") { dialog, _ ->
                                dialog.dismiss()
                                isProcessing = false
                            }
                            .setOnCancelListener { isProcessing = false }
                            .show()
                    }
                } else {
                    val err = ApiErrorHelper.parseError(response)
                    Toast.makeText(this@ScanQrActivity, err, Toast.LENGTH_LONG).show()
                    isProcessing = false
                }
            } catch (e: Exception) {
                Toast.makeText(this@ScanQrActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                isProcessing = false
            }
        }
    }

    private fun showUnknownDialog(raw: String) {
        AlertDialog.Builder(this)
            .setTitle("QR Tidak Dikenali")
            .setMessage(raw)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                isProcessing = false
            }
            .setOnCancelListener { isProcessing = false }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        scanner.close()
        cameraExecutor.shutdown()
    }
}
