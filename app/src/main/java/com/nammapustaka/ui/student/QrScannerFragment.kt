package com.nammapustaka.ui.student

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.TranslateAnimation
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.nammapustaka.R
import com.nammapustaka.databinding.FragmentQrScannerBinding
import com.nammapustaka.databinding.DialogIssueBookBinding
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class QrScannerFragment : Fragment() {
    private var _binding: FragmentQrScannerBinding? = null
    private val binding get() = _binding!!
    private lateinit var cameraExecutor: ExecutorService
    
    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModelFactory(requireActivity().application)
    }
    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }
    
    private var isScanning = true

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQrScannerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        
        startScanAnimation()
    }

    private fun startScanAnimation() {
        val animation = TranslateAnimation(
            Animation.RELATIVE_TO_PARENT, 0f,
            Animation.RELATIVE_TO_PARENT, 0f,
            Animation.RELATIVE_TO_PARENT, 0f,
            Animation.RELATIVE_TO_PARENT, 0.9f
        )
        animation.duration = 2000
        animation.repeatCount = Animation.INFINITE
        animation.repeatMode = Animation.REVERSE
        binding.scanLine.startAnimation(animation)
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        requireContext(), Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetRotation(binding.viewFinder.display?.rotation ?: Surface.ROTATION_0)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        if (isScanning) {
                            processImageProxy(imageProxy)
                        } else {
                            imageProxy.close()
                        }
                    }
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(viewLifecycleOwner, cameraSelector, preview, imageAnalyzer)
            } catch (e: Exception) {
                showError("Camera initialization failed")
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: androidx.camera.core.ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val scanner = BarcodeScanning.getClient()

            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty() && isScanning) {
                        barcodes[0].rawValue?.let { qrCode ->
                            isScanning = false
                            handleScannedBook(qrCode)
                            scanner.close()
                        }
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun handleScannedBook(qrCode: String) {
        setLoading(true, "Searching for book...")
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val book = viewModel.getBookByQrCode(qrCode)
                if (book != null) {
                    val user = authViewModel.userData.value
                    val activeTransaction = viewModel.activeTransactions.value?.find { 
                        it.bookId == book.id && it.studentId == user?.uid 
                    }

                    if (activeTransaction != null) {
                        setLoading(true, "Returning '${book.title}'...")
                        viewModel.returnBook(activeTransaction, 0) {
                            showSuccess("Successfully returned '${book.title}'!")
                            findNavController().popBackStack()
                        }
                    } else if (book.isAvailable) {
                        setLoading(false)
                        showStudentDetailsForm(book)
                    } else {
                        showError("Book '${book.title}' is currently borrowed by ${book.borrowedBy}")
                    }
                } else {
                    showError("Unknown QR Code: $qrCode")
                }
            } catch (e: Exception) {
                showError("Error processing QR: ${e.message}")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun showStudentDetailsForm(book: com.nammapustaka.data.model.Book) {
        val user = authViewModel.userData.value
        val dialogBinding = DialogIssueBookBinding.inflate(layoutInflater)
        dialogBinding.tvBookTitle.text = "Borrowing: ${book.title}"

        // Pre-fill
        dialogBinding.etStudentName.setText(user?.name ?: "")
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        dialogBinding.etBorrowDate.setText(dateFormat.format(Date()))

        // Setup Dropdowns
        val classes = (1..12).map { "$it th" }
        val classAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, classes)
        dialogBinding.actClass.setAdapter(classAdapter)

        val sections = listOf("A", "B", "C", "D")
        val sectionAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, sections)
        dialogBinding.actSection.setAdapter(sectionAdapter)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Student Details")
            .setView(dialogBinding.root)
            .setPositiveButton("Confirm", null)
            .setNegativeButton("Cancel") { _, _ -> isScanning = true }
            .setCancelable(false)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = dialogBinding.etStudentName.text.toString().trim()
            val studentClass = dialogBinding.actClass.text.toString().trim()
            val section = dialogBinding.actSection.text.toString().trim()
            val rollNo = dialogBinding.etRollNumber.text.toString().trim()

            var isValid = true
            if (name.isEmpty()) {
                dialogBinding.tilStudentName.error = "Name is required"
                isValid = false
            } else dialogBinding.tilStudentName.error = null

            if (studentClass.isEmpty()) {
                dialogBinding.tilClass.error = "Required"
                isValid = false
            } else dialogBinding.tilClass.error = null

            if (section.isEmpty()) {
                dialogBinding.tilSection.error = "Required"
                isValid = false
            } else dialogBinding.tilSection.error = null

            if (isValid) {
                setLoading(true, "Issuing '${book.title}'...")
                viewModel.issueBook(book, name, user?.uid ?: "", studentClass, section, rollNo) { success ->
                    setLoading(false)
                    if (success) {
                        showSuccess("Successfully issued '${book.title}'!")
                        dialog.dismiss()
                        findNavController().popBackStack()
                    } else {
                        showError("Could not issue book.")
                        dialog.dismiss()
                    }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean, message: String = "") {
        activity?.runOnUiThread {
            binding.loadingOverlay.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.tvLoadingMessage.text = message
        }
    }

    private fun showSuccess(message: String) {
        activity?.runOnUiThread {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun showError(message: String) {
        activity?.runOnUiThread {
            setLoading(false)
            Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
                .setAction("Retry") { isScanning = true }
                .show()
            
            viewLifecycleOwner.lifecycleScope.launch {
                delay(3000)
                if (!isScanning) isScanning = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cameraExecutor.shutdown()
        _binding = null
    }
}
