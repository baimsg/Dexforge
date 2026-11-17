package com.baimsg.framework.apk

import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.SparseIntArray
import androidx.annotation.AnyThread
import androidx.annotation.GuardedBy
import androidx.annotation.IntDef
import androidx.collection.SparseArrayCompat
import java.io.File
import java.util.concurrent.ThreadLocalRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public class ApkFile(apkUri: Uri, mimeType: String? = null, private val sparseArrayKey: Int) : AutoCloseable {

    public companion object {
        private const val ATTR_IS_FEATURE_SPLIT: String = "android:isFeatureSplit"

        private const val ATTR_IS_SPLIT_REQUIRED: String = "android:isSplitRequired"

        private const val ATTR_ISOLATED_SPLIT: String = "android:isolatedSplits"

        private const val ATTR_CONFIG_FOR_SPLIT: String = "configForSplit"

        private const val ATTR_SPLIT: String = "split"

        private const val ATTR_PACKAGE: String = "package"

        private const val CONFIG_PREFIX: String = "config."

        private const val UN_APKM_PKG: String = "io.github.muntashirakon.unapkm"

        // 几乎没有机会使用 ApkFile 的多个实例，但为了方便起见，仍然保留
        private val sApkFiles: SparseArrayCompat<ApkFile> = SparseArrayCompat(3)
        private val sInstanceCount: SparseIntArray = SparseIntArray(3)

        public const val APK_BASE: Int = 0
        public const val APK_SPLIT_FEATURE: Int = 1
        public const val APK_SPLIT_ABI: Int = 2
        public const val APK_SPLIT_DENSITY: Int = 3
        public const val APK_SPLIT_LOCALE: Int = 4
        public const val APK_SPLIT_UNKNOWN: Int = 5

        /**
         * 通用分割类型仅供内部使用，永远不会由 [Entry.type] 返回
         */
        public const val APK_SPLIT: Int = 6

        /**
         * 支持的扩展名
         */
        public var SUPPORTED_EXTENSIONS: List<String> = listOf(
            "apk",
            "apkm",
            "apks",
            "xapk"
        )

        /**
         * 支持媒体类型
         */
        public var SUPPORTED_MIMES: List<String> = listOf(
            "application/x-apks",
            "application/vnd.android.package-archive",
            "application/vnd.apkm",
            "application/xapk-package-archive",
        )


        public fun getInstance(sparseArrayKey: Int): ApkFile? {
            synchronized(sApkFiles) {
                val apkFile: ApkFile = sApkFiles[sparseArrayKey] ?: return null
                synchronized(sInstanceCount) {
                    // 增加活动实例的数量
                    sInstanceCount.put(
                        sparseArrayKey, sInstanceCount.get(sparseArrayKey) + 1
                    )
                }
                return apkFile
            }
        }

        public fun createInstance(apkUri: Uri?, mimeType: String?): Int {
            synchronized(sApkFiles) {
                val key: Int = getUniqueKey()
//                val apkFile = ApkFile(apkUri, mimeType, key)
//                sApkFiles.put(key, apkFile)
                return key
            }
        }

        @AnyThread
        public fun createInstance(info: ApplicationInfo?): Int {
            synchronized(sApkFiles) {
                val key: Int = getUniqueKey()
//                val apkFile = ApkFile(info, key)
//                sApkFiles.put(key, apkFile)
                return key
            }
        }

        @GuardedBy("sApkFiles")
        private fun getUniqueKey(): Int {
            var key: Int
            do {
                key = ThreadLocalRandom.current().nextInt()
            } while (sApkFiles.containsKey(key))
            return key
        }
    }

    @IntDef(
        value = [APK_BASE, APK_SPLIT_FEATURE, APK_SPLIT_ABI, APK_SPLIT_DENSITY, APK_SPLIT_LOCALE, APK_SPLIT_UNKNOWN, APK_SPLIT]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class ApkType


    //    private val mEntries: List<Entry> = listOf<Entry>()
//    private val mBaseEntry: Entry? = null
    private val mIdsigFile: File? = null

    //    private val mApksMetadata: ApksMetadata? = null
    private val mPackageName: String? = null
    private val mObbFiles: List<ZipEntry> = java.util.ArrayList()

    //    private val mFileCache: FileCache = FileCache()
    private val mCacheFilePath: File? = null
    private val mFd: ParcelFileDescriptor? = null
    private val mZipFile: ZipFile? = null
    private val mClosed = false

    init {
//        val context: Context = ContextUtils.getContext()
//        val apkSource: Path = Paths.get(apkUri)

    }

    override fun close() {

    }

//    inner class Entry : AutoCloseable {
//        /**
//         * 能够在新实例中持久保留的唯一标识符这通常是文件路径（相对或绝对）.
//         */
//        var id: String
//
//        /**
//         * 文件的名称，对于拆分 apk，则改为拆分的名称
//         */
//        var name: String
//
//        /**
//         * APK 类型（base or split）.
//         * [APK_BASE]
//         * [APK_SPLIT_FEATURE]
//         * [APK_SPLIT_ABI]
//         * [APK_SPLIT_DENSITY]
//         * [APK_SPLIT_LOCALE]
//         * [APK_SPLIT_UNKNOWN]
//         */
//        @ApkType
//        var type: Int = 0
//
//        /**
//         * 整个 manifest 文件为 [ByteBuffer]
//         * */
//        var manifest: ByteBuffer
//
//        private var mSplitSuffix: String? = null
//        private var mForFeature: String? = null
//        private val mCachedFile: File? = null
//        private var mZipEntry: ZipEntry? = null
//        private var mSource: File? = null
//        private val mSignedFile: File? = null
//        private val mIdsigFile: File? = null
//        private var mRequired = false
//        private var mIsolated = false
//
//        /**
//         * 对某个 [type] 进行排名，以创建优先级列表.
//         * 这适用于
//         * [APK_SPLIT_ABI]
//         * [APK_SPLIT_DENSITY] 和 [APK_SPLIT_LOCALE].
//         * 最小排名数字表示最高排名.
//         */
//        var rank: Int = Int.MAX_VALUE
//
//        constructor(source: File, manifest: ByteBuffer, manifestAttrs: Map<String, String>) : this(
//            "base-apk",
//            "Base.apk",
//            APK_BASE,
//            manifest,
//            manifestAttrs
//        ) {
//            mSource = source
//        }
//
//        constructor(
//            name: String,
//            zipEntry: ZipEntry,
//            @ApkType type: Int,
//            manifest: ByteBuffer,
//            manifestAttrs: Map<String, String>
//        ) : this(zipEntry.name, name, type, manifest, manifestAttrs) {
//            mZipEntry = zipEntry
//        }
//
//        constructor(
//            name: String,
//            source: File,
//            @ApkType type: Int,
//            manifest: ByteBuffer,
//            manifestAttrs: Map<String, String>
//        ) : this(source.absolutePath, name, type, manifest, manifestAttrs) {
//            mSource = source
//        }
//
//        /**
//         * @param id
//         * @param name
//         * @param type
//         * @param manifest
//         * @param manifestAttrs
//         */
//        constructor(
//            id: String, name: String, @ApkType type: Int, manifest: ByteBuffer, manifestAttrs: Map<String, String> = mapOf()
//        ) {
//            this.id = id
//            this.manifest = manifest
//            this.name = name
//
//            when (type) {
//                APK_BASE -> {
//                    mRequired = true
//                    mIsolated = false
//                    this.type = APK_BASE
//                }
//
//                APK_SPLIT -> {
//                    this.name = manifestAttrs[ATTR_SPLIT] ?: throw RuntimeException("Split name is empty.")
//                    // Check if required
//                    mRequired = manifestAttrs[ATTR_IS_SPLIT_REQUIRED]?.toBoolean() == true
//                    // Check if isolated
//                    mIsolated = manifestAttrs[ATTR_ISOLATED_SPLIT]?.toBoolean() == true
//                    // Infer types
//                    if (manifestAttrs.containsKey(ATTR_IS_FEATURE_SPLIT)) {
//                        this.type = APK_SPLIT_FEATURE
//                    } else {
//                        mForFeature = manifestAttrs[ATTR_CONFIG_FOR_SPLIT]
//                        val configPartIndex: Int = this.name.lastIndexOf(CONFIG_PREFIX)
//                        if (configPartIndex == -1 || (configPartIndex != 0 && this.name[configPartIndex - 1] != '.')) {
//                            this.type = APK_SPLIT_UNKNOWN
//                            return
//                        }
//                        mSplitSuffix =
//                            this.name.substring(configPartIndex + (CONFIG_PREFIX.length))
//                        mSplitSuffix =
//                            this.name.substring(configPartIndex + (CONFIG_PREFIX.length))
//                        if (Constants.ALL_ABIS.containsKey(mSplitSuffix)) {
//                            // This split is an ABI
//                            this.type = APK_SPLIT_ABI
//                            val abi = Constants.ALL_ABIS[mSplitSuffix] ?: ""
//                            val index = Build.SUPPORTED_ABIS.indexOf(abi)
//                            if (index != -1) {
//                                this.rank = index
//                                if (mForFeature == null) {
//                                    // Increment rank for base APK
//                                    this.rank -= 1000
//                                }
//                            }
//                        } else if (Constants.DENSITY_NAME_TO_DENSITY.containsKey(mSplitSuffix)) {
//                            // This split is for Screen Density
//                            this.type = APK_SPLIT_DENSITY
//                            this.rank = Math.abs(Constants.DEVICE_DENSITY - getDensityFromName(mSplitSuffix))
//                            if (mForFeature == null) {
//                                // Increment rank for base APK
//                                this.rank -= 1000
//                            }
//                        } else if (LangUtils.isValidLocale(mSplitSuffix)) {
//                            // This split is for Locale
//                            this.type = APK_SPLIT_LOCALE
//                            val rank: Int = StaticDataset.LOCALE_RANKING.get(mSplitSuffix)
//                            if (rank != null) {
//                                this.rank = rank
//                                if (mForFeature == null) {
//                                    // Increment rank for base APK
//                                    this.rank -= 1000
//                                }
//                            }
//                        } else this.type = APK_SPLIT_UNKNOWN
//                    }
//
//                }
//
//                else -> {
//                    this.name = name
//                    this.type = APK_SPLIT_UNKNOWN
//                    mRequired = false
//                    mIsolated = false
//                }
//            }
//        }
//
//        /**
//         * 获取条目的文件名.这不一定是真实存在的文件
//         */
//        fun getFileName(): String {
//            if (mCachedFile.exists()) return mCachedFile!!.name
//            if (mZipEntry != null) return FileUtils.getFilenameFromZipEntry(mZipEntry)
//            if (mSource.exists()) return mSource!!.name
//            else throw RuntimeException("Neither zipEntry nor source is defined.")
//        }
//
//        /**
//         * Get size of the entry.
//         */
//        fun getFileSize(): Long {
//            if (mCachedFile.exists()) return mCachedFile!!.length()
//            if (mZipEntry != null) return mZipEntry!!.size
//            if (mSource.exists()) return mSource!!.length()
//            else throw RuntimeException("Neither zipEntry nor source is defined.")
//        }
//
//        /**
//         * Get size of the entry or `-1` if unavailable
//         */
//        @WorkerThread
//        fun getFileSize(signed: Boolean): Long {
//            return try {
//                (if (signed) getSignedFile() else getRealCachedFile()).length()
//            } catch (e: IOException) {
//                -1
//            }
//        }
//
//        override fun close() {
//
//        }
//
//    }
}