package com.example.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

@Composable
fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    delayMillis: Long = 16,
    onComplete: () -> Unit = {},
    onCharacterAppended: () -> Unit = {}
) {
    var revealedText by remember(text) { mutableStateOf("") }

    LaunchedEffect(text) {
        revealedText = ""
        for (i in 1..text.length) {
            revealedText = text.substring(0, i)
            onCharacterAppended()
            kotlinx.coroutines.delay(delayMillis)
        }
        onComplete()
    }

    Text(
        text = revealedText,
        style = style,
        modifier = modifier
    )
}
