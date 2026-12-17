package com.example.eismoapplication.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

sealed interface UiText {
    data class StringResource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText

    data class DynamicString(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.StringResource -> {
        if (args.isEmpty()) {
            stringResource(resId)
        } else {
            stringResource(resId, *args.toTypedArray())
        }
    }
    is UiText.DynamicString -> value
}
