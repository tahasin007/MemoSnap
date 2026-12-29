package com.android.memosnap.core.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.android.memosnap.core.image.ImageStore

/** Shows an image of the [ImageStore], decoded in the background at the size it is shown at. */
@Composable
fun NoteImage(
    fileName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val file = remember(fileName) { ImageStore.file(context, fileName) }

    AsyncImage(
        model = file,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}
