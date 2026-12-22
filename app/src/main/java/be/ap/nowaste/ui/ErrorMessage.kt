package be.ap.nowaste.ui

import androidx.annotation.StringRes
import be.ap.nowaste.R
import be.ap.nowaste.data.isNoInternet

/** The message for a failed network request. */
@StringRes
fun Throwable.toMessageRes(): Int = if (isNoInternet()) R.string.error_no_internet else R.string.error_unknown
