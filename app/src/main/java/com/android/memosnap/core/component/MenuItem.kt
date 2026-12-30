package com.android.memosnap.core.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

@Composable
fun MenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified
) {
    DropdownMenuItem(
        text = { Text(text) },
        onClick = onClick,
        leadingIcon = icon?.let { { MenuIcon(it, iconTint) } }
    )
}

/** A menu item that is one of several choices. */
@Composable
fun MenuChoice(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified
) {
    DropdownMenuItem(
        text = { Text(text) },
        onClick = onClick,
        leadingIcon = icon?.let { { MenuIcon(it, iconTint) } },
        trailingIcon = if (isSelected) {
            { MenuIcon(Icons.Filled.Check) }
        } else {
            null
        },
        modifier = Modifier.semantics { selected = isSelected }
    )
}

@Composable
private fun MenuIcon(icon: ImageVector, tint: Color = Color.Unspecified) {
    if (tint == Color.Unspecified) {
        Icon(icon, contentDescription = null, tint = LocalContentColor.current)
    } else {
        Icon(icon, contentDescription = null, tint = tint)
    }
}
