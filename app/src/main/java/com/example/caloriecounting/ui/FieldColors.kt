package com.example.caloriecounting.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Composable
fun calorieFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = fieldFocusColor(),
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = fieldFocusColor(),
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = fieldFocusColor(),
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedSuffixColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedSuffixColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun fieldFocusColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onBackground
    }
