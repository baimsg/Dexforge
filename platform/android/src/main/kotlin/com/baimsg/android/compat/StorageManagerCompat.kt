package com.baimsg.android.compat

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.storage.StorageManager
import android.os.storage.StorageManagerHidden
import android.os.storage.StorageVolume
import android.system.ErrnoException
import android.system.OsConstants
import androidx.annotation.IntDef
import com.baimsg.common.ktx.log.logE
import com.baimsg.android.self.SelfPermissions
import dev.rikka.tools.refine.Refine
import java.io.IOException
import java.util.Locale

/**
 * Create by Baimsg on 2024/12/24
 *
 */
public object StorageManagerCompat {

    /**
     * Flag indicating that a disk space allocation request should be allowed to
     * clear up to all reserved disk space.
     */
    public const val FLAG_ALLOCATE_DEFY_ALL_RESERVED: Int = 1 shl 1

    /**
     * Flag indicating that a disk space allocation request should be allowed to
     * clear up to half of all reserved disk space.
     */
    public const val FLAG_ALLOCATE_DEFY_HALF_RESERVED: Int = 1 shl 2

    @JvmStatic
    public fun from(context: Context): StorageManager {
        return context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
    }

    @Throws(SecurityException::class)
    public fun getVolumeList(context: Context, userId: Int, flags: Int): Array<StorageVolume?> {
        if (!SelfPermissions.checkCrossUserPermission(userId, false, Process.myUid())) {
            return arrayOfNulls(0)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return StorageManagerHidden.getVolumeList(userId, flags)
        } else {
            val volumes = Refine.unsafeCast<StorageManagerHidden>(from(context)).volumeList
            if (volumes != null) {
                return volumes
            }
        }
        return arrayOfNulls(0)
    }

    @Throws(IOException::class, UnsupportedOperationException::class)
    public fun openProxyFileDescriptor(mode: Int, callback: ProxyFileDescriptorCallbackCompat): ParcelFileDescriptor {
        // We cannot use StorageManager#openProxyFileDescriptor directly due to its limitation on how callbacks are handled
        val pipe = ParcelFileDescriptor.createReliablePipe()
        if ((mode and ParcelFileDescriptor.MODE_READ_ONLY) != 0) {
            // Reading requested i.e. we have to read from our side and write it to the target
            callback.mHandler.post {
                try {
                    ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { os ->
                        val totalSize = callback.onGetSize()
                        var currOffset: Long = 0
                        val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                        var size: Int
                        while ((callback.onRead(currOffset, DEFAULT_BUFFER_SIZE, buf).also { size = it }) > 0) {
                            os.write(buf, 0, size)
                            currOffset += size.toLong()
                        }
                        if (totalSize > 0 && currOffset != totalSize) {
                            throw IOException(
                                String.format(
                                    Locale.ROOT,
                                    "Could not read the whole resource (total = %d, read = %d)",
                                    totalSize,
                                    currOffset
                                )
                            )
                        }
                    }
                } catch (e: IOException) {
                    logE("Failed to read file.", e)
                    try {
                        pipe[1].closeWithError(e.message)
                    } catch (exc: IOException) {
                        logE("Can't even close PFD with error.", exc)
                    }
                } catch (e: ErrnoException) {
                    logE("Failed to read file.", e)
                    try {
                        pipe[1].closeWithError(e.message)
                    } catch (exc: IOException) {
                        logE("Can't even close PFD with error.", exc)
                    }
                } finally {
                    callback.onRelease()
                }
            }
            return pipe[0]
        } else if ((mode and ParcelFileDescriptor.MODE_WRITE_ONLY) != 0) {
            // Writing requested i.e. we have to read from the target and write it to our side
            callback.mHandler.post {
                try {
                    ParcelFileDescriptor.AutoCloseInputStream(pipe[0]).use { `is` ->
                        var currOffset: Long = 0
                        val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                        var size: Int
                        while ((`is`.read(buf).also { size = it }) != -1) {
                            callback.onWrite(currOffset, size, buf)
                            currOffset += size.toLong()
                        }
                        val totalSize = callback.onGetSize()
                        if (totalSize > 0 && currOffset != totalSize) {
                            throw IOException(
                                String.format(
                                    Locale.ROOT,
                                    "Could not write the whole resource (total = %d, read = %d)",
                                    totalSize,
                                    currOffset
                                )
                            )
                        }
                    }
                } catch (e: IOException) {
                    logE("Failed to write file.", e)
                    try {
                        pipe[0].closeWithError(e.message)
                    } catch (exc: IOException) {
                        logE("Can't even close PFD with error.", exc)
                    }
                } catch (e: ErrnoException) {
                    logE("Failed to write file.", e)
                    try {
                        pipe[0].closeWithError(e.message)
                    } catch (exc: IOException) {
                        logE("Can't even close PFD with error.", exc)
                    }
                } finally {
                    callback.onRelease()
                }
            }
            return pipe[1]
        } else {
            // Should never happen.
            pipe[0].close()
            pipe[1].close()
            logE("Mode $mode is not supported.")
            throw UnsupportedOperationException("Mode $mode is not supported.")
        }
    }

    @IntDef(
        flag = true, value = [FLAG_ALLOCATE_DEFY_ALL_RESERVED, FLAG_ALLOCATE_DEFY_HALF_RESERVED
        ]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class AllocateFlags

    public abstract class ProxyFileDescriptorCallbackCompat(public val mHandler: Handler) {
        /**
         * Returns size of bytes provided by the file descriptor.
         *
         * @return Size of bytes.
         * @throws ErrnoException Containing E constants in OsConstants.
         */
        @Throws(ErrnoException::class)
        public fun onGetSize(): Long {
            throw ErrnoException("onGetSize", OsConstants.EBADF)
        }

        /**
         * Provides bytes read from file descriptor.
         * It needs to return exact requested size of bytes unless it reaches file end.
         *
         * @param offset Offset in bytes from the file head specifying where to read bytes. If a seek
         * operation is conducted on the file descriptor, then a read operation is requested, the
         * offset refrects the proper position of requested bytes.
         * @param size   Size for read bytes.
         * @param data   Byte array to store read bytes.
         * @return Size of bytes returned by the function.
         * @throws ErrnoException Containing E constants in OsConstants.
         */
        @Throws(ErrnoException::class)
        public fun onRead(offset: Long, size: Int, data: ByteArray?): Int {
            throw ErrnoException("onRead", OsConstants.EBADF)
        }

        /**
         * Handles bytes written to file descriptor.
         *
         * @param offset Offset in bytes from the file head specifying where to write bytes. If a seek
         * operation is conducted on the file descriptor, then a write operation is requested, the
         * offset refrects the proper position of requested bytes.
         * @param size   Size for write bytes.
         * @param data   Byte array to be written to somewhere.
         * @return Size of bytes processed by the function.
         * @throws ErrnoException Containing E constants in OsConstants.
         */
        @Throws(ErrnoException::class)
        public fun onWrite(offset: Long, size: Int, data: ByteArray?): Int {
            throw ErrnoException("onWrite", OsConstants.EBADF)
        }

        /**
         * 确保所有写入的数据都存储在永久存储设备中.
         * 例如，如果数据存储在内存缓存中，则需要将数据刷新到存储设备.
         *
         * @throws ErrnoException OsConstants 中包含 E 常量.
         */
        @Throws(ErrnoException::class)
        public fun onFsync() {
            throw ErrnoException("onFsync", OsConstants.EINVAL)
        }

        /**
         * 文件关闭后调用
         */
        public fun onRelease() {
        }
    }
}