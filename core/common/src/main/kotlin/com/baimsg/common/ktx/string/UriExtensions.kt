package com.baimsg.common.ktx.string

import android.net.Uri
import java.io.File

/**
 * Create by Baimsg on 2024/11/14
 *
 */
public fun Uri.isMediaUri(): Boolean = authority.equals("media", true)
public fun Uri.isExternalStorageDocument(): Boolean = authority == "com.android.externalstorage.documents"
public fun Uri.isDownloadDocuments(): Boolean = authority == "com.android.providers.downloads.documents"
public fun Uri.isMediaDocument(): Boolean = authority == "com.android.providers.media.documents"
public fun File.getUri(): Uri = Uri.fromFile(this)
