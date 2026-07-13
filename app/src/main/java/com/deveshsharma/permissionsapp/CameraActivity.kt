package com.deveshsharma.permissionsapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrowseGallery
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deveshsharma.permissionsapp.ui.theme.PermissionsAppTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

class CameraActivity : ComponentActivity() {
    private var showRationale by mutableStateOf(false)
    private var showSettingsDialog by mutableStateOf(false)
    var cameraText by mutableStateOf("No camera data")
    private val cameraPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraPermissionGranted =
            permissions.getOrDefault(Manifest.permission.CAMERA, false)
        when {
            cameraPermissionGranted -> {
                // Camera permission granted
            }

            else -> {
                cameraText = "Permission denied"
                // Check if we should show settings dialog (if user denied permanently)
                if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                    showSettingsDialog = true
                }
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PermissionsAppTheme {
                CameraPreviewScreen(
                    onImageSaved = { uri ->
                        openImage(uri)
                    }
                )

                if (showRationale) {
                    PermissionRationaleDialog(
                        onConfirm = {
                            showRationale = false
                            launchPermissionRequest()
                        },
                        onDismiss = { showRationale = false }
                    )
                }

                if (showSettingsDialog) {
                    SettingsDialog(
                        onConfirm = {
                            showSettingsDialog = false
                            openAppSettings()
                        },
                        onDismiss = { showSettingsDialog = false }
                    )
                }
            }
        }
    }

    private fun handlePermissionButtonClick() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Camera permission granted

            }

            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ||
                    shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) -> {
                showRationale = true
            }

            else -> {
                launchPermissionRequest()
            }
        }
    }

    private fun launchPermissionRequest() {
        cameraPermissionRequest.launch(
            arrayOf(
                Manifest.permission.CAMERA,
            )
        )
    }

    private fun openImage(uri: Uri) {
        Toast.makeText(this, "Image saved to gallery", Toast.LENGTH_SHORT).show()
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No app found to open image", Toast.LENGTH_SHORT).show()
        }
    }


    fun createDocumentsTreeUri(folderPath: String): Uri {
        // Primary storage root identifier
        val rootId = "primary:"

        // Format the subfolder path (e.g., "Download/MyFolder")
        val documentId = rootId + folderPath

        // Build the structural Tree URI required by Android
        return DocumentsContract.buildTreeDocumentUri(
            "com.android.externalstorage.documents",
            documentId
        )
    }

    fun openFileManagerAtDirectory(context: Context, folderPath: String) {
        val targetUri = createDocumentsTreeUri(folderPath)

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            // Directs the system picker to start at your specified URI
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, targetUri)

            // Optional: Shows advanced folders like internal storage root splits
            putExtra("android.content.extra.SHOW_ADVANCED", true)
        }

        // Launch the file manager picker
        context.startActivity(intent)
    }

    private fun openAppSettings() {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            startActivity(this)
        }
    }
}


@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraPreviewScreen(
    onImageSaved: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)
    if (cameraPermissionState.status.isGranted) {
        CameraPreviewContent(onImageSaved = onImageSaved)
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .wrapContentSize()
                .widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val textToShow = if (cameraPermissionState.status.shouldShowRationale) {
                // If the user has denied the permission but the rationale can be shown,
                // then gently explain why the app requires this permission
                "Whoops! Looks like we need your camera to work our magic!" +
                        "Don't worry, we just wanna see your pretty face (and maybe some cats).  " +
                        "Grant us permission and let's get this party started!"
            } else {
                // If it's the first time the user lands on this feature, or the user
                // doesn't want to be asked again for this permission, explain that the
                // permission is required
                "Hi there! We need your camera to work our magic! ✨\n" +
                        "Grant us permission and let's get this party started! \uD83C\uDF89"
            }
            Text(textToShow, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                Text("Unleash the Camera!")
            }
        }
    }
}

@Composable
fun CameraPreviewContent(
    onImageSaved: (Uri) -> Unit,
    viewModel: CameraPreviewViewModel = viewModel(),
    modifier: Modifier = Modifier,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
) {
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(lifecycleOwner) {
        viewModel.bindToCamera(context.applicationContext, lifecycleOwner)
    }

    surfaceRequest?.let { request ->
        Box() {
            CameraXViewfinder(
                surfaceRequest = request,
                modifier = modifier
            )
            Button(
                onClick = {
                    viewModel.saveImage(context) { uri ->
                        onImageSaved(uri)
                    }
                },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(100))
                    .background(Color.White)
            ) {
                Icon(Icons.Filled.Camera, contentDescription = "Camera")
            }

            Button(
                onClick = {
                    val intent = Intent(context, GalleryActivity::class.java)
                    context.startActivity(intent)
                },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(100))
                    .background(Color.White)
            ) {
                Icon(Icons.Filled.BrowseGallery, contentDescription = "Gallery")
            }


        }

    }
}

