package com.baimsg.framework.apk

import android.os.Parcelable

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public abstract class ApkSource : Parcelable {
    public  abstract fun resolve(): ApkFile

    public    abstract fun toCachedSource(): ApkSource

    public   companion object {
//        fun getApkSource(uri: Uri, mimeType: String?): ApkSource {
//            return UriApkSource(uri, mimeType)
//        }
//
//        fun getCachedApkSource(uri: Uri, mimeType: String?): ApkSource {
//            return CachedApkSource(uri, mimeType)
//        }
//
//        fun getApkSource(applicationInfo: ApplicationInfo): ApkSource {
//            return ApplicationInfoApkSource(applicationInfo)
//        }
    }
}