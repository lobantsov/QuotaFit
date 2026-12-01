package com.quotafit.app.data.backup

import android.net.Uri
import com.quotafit.app.domain.repository.FileRef

fun Uri.toFileRef(): FileRef = FileRef(toString())

fun FileRef.toUri(): Uri = Uri.parse(location)
