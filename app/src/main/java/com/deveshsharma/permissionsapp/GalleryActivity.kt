package com.deveshsharma.permissionsapp

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.deveshsharma.permissionsapp.ui.theme.PermissionsAppTheme

class GalleryActivity : ComponentActivity() {

    var images: List<ImageModel>? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)

        }

        images = getAllImages(this)
        setContent {
            PermissionsAppTheme {
                Box() {
                    LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        items(images!!) { image ->

                            Column(
                                modifier = Modifier
                                    .height(200.dp)
                                    .width(200.dp)
                                    .padding(20.dp)
                            ) {
                                Text(image.name, color = Color.White)
                                AsyncImage(
                                    model = image.uri,
                                    contentDescription = image.name,
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(20.dp))

                            }

                        }
                    }
                }
            }
        }
    }
}


data class ImageModel(val id: Long, val uri: Uri, val name: String, val size: Int)

fun getAllImages(context: Context): List<ImageModel> {
    val imageList = mutableListOf<ImageModel>()

    // Define the columns you want to retrieve
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.SIZE
    )

    // Target the external volume (handles internal storage allocation too)
    val collectionUri: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

    // Sort by date added, newest first
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

    context.contentResolver.query(
        collectionUri,
        projection,
        null, // Selection criteria (null returns all items)
        null, // Selection arguments
        sortOrder
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
        val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            val name = cursor.getString(nameColumn)
            val size = cursor.getInt(sizeColumn)

            // Build the specific, streamable Uri for the image file
            val contentUri: Uri = ContentUris.withAppendedId(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                id
            )

            imageList.add(ImageModel(id, contentUri, name, size))
        }
    }
    return imageList
}

