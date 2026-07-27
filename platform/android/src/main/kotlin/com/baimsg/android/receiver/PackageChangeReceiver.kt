package com.baimsg.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Message
import android.os.Process
import androidx.annotation.UiThread
import androidx.annotation.WorkerThread
import androidx.core.os.BundleCompat

/**
 * Create by Baimsg on 2024/12/24
 *
 */
public abstract class PackageChangeReceiver : BroadcastReceiver() {
    public companion object {
        private const val APPLICATION_ID = "com.baimsg.debugging"

        /**
         * 指定某些包已被更改.这可能是由于批处理操作、数据库更新等原因造成的.
         * 它有一个额外内容，即 [Intent.EXTRA_CHANGED_PACKAGE_LIST].
         */
        @JvmStatic
        public val ACTION_PACKAGE_ALTERED: String = "$APPLICATION_ID.action.PACKAGE_ALTERED"

        /**
         * 指定某些包已被更改.这可能是由于批处理操作、数据库更新等原因造成的.
         * 它有一个额外内容，即 [Intent.EXTRA_CHANGED_PACKAGE_LIST].
         */
        @JvmStatic
        public val ACTION_PACKAGE_ADDED: String = "$APPLICATION_ID.action.PACKAGE_ADDED"

        /**
         * 指定某些包已被删除.这可能是由于批量操作、数据库更新等原因.
         * 它有一个额外信息，即 [Intent.EXTRA_CHANGED_PACKAGE_LIST].
         */
        @JvmStatic
        public val ACTION_PACKAGE_REMOVED: String = "$APPLICATION_ID.action.PACKAGE_REMOVED"

        /**
         * 指定某些包已被更改.这可能是由于批处理操作、数据库更新等原因造成的.
         * 它有一个额外内容，即 [Intent.EXTRA_CHANGED_PACKAGE_LIST].
         */
        @JvmStatic
        public val ACTION_DB_PACKAGE_ALTERED: String = "$APPLICATION_ID.action.DB_PACKAGE_ALTERED"

        /**
         * 指定已添加某些包.这可能是由于批量操作、数据库更新等原因.
         * 它有一个额外内容，即 [Intent.EXTRA_CHANGED_PACKAGE_LIST].
         */
        @JvmStatic
        public val ACTION_DB_PACKAGE_ADDED: String = "$APPLICATION_ID.action.DB_PACKAGE_ADDED"

        /**
         * 指定某些包已被删除.这可能是由于批量操作、数据库更新等原因.
         * 它有一个额外信息，即 [Intent.EXTRA_CHANGED_PACKAGE_LIST].
         */
        @JvmStatic
        public val ACTION_DB_PACKAGE_REMOVED: String = "$APPLICATION_ID.action.DB_PACKAGE_REMOVED"
    }

    @WorkerThread
    protected abstract fun onPackageChanged(intent: Intent, uid: Int?, packages: Array<String>?)

    @UiThread
    override fun onReceive(context: Context?, intent: Intent) {
        val thread = HandlerThread("PackageChangeReceiver", Process.THREAD_PRIORITY_BACKGROUND)
        thread.start()
        val receiverHandler = ReceiverHandler(thread.looper)
        val msg = receiverHandler.obtainMessage()
        val args = Bundle()
        args.putParcelable("intent", intent)
        msg.data = args
        receiverHandler.sendMessage(msg)
        thread.quitSafely()
    }

    // 从线程接收消息的处理程序
    private inner class ReceiverHandler(looper: Looper) : Handler(looper) {
        override fun handleMessage(msg: Message) {
            val intent = BundleCompat.getParcelable(msg.data, "intent", Intent::class.java) ?: return

            when (intent.action) {
                Intent.ACTION_PACKAGE_REMOVED -> {
                    if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                        // 该包正在更新，而不是被删除
                        return
                    }
                    val uid = intent.getIntExtra(Intent.EXTRA_UID, -1)
                    if (uid != -1) {
                        onPackageChanged(intent, uid, null)
                    }
                }

                Intent.ACTION_PACKAGE_ADDED, Intent.ACTION_PACKAGE_CHANGED, Intent.ACTION_PACKAGE_RESTARTED -> {
                    val uid = intent.getIntExtra(Intent.EXTRA_UID, -1)
                    if (uid != -1) {
                        onPackageChanged(intent, uid, null)
                    }
                }

                ACTION_PACKAGE_ADDED,
                ACTION_PACKAGE_ALTERED,
                ACTION_PACKAGE_REMOVED,
                ACTION_DB_PACKAGE_ADDED,
                ACTION_DB_PACKAGE_ALTERED,
                ACTION_DB_PACKAGE_REMOVED,
                Intent.ACTION_PACKAGES_SUSPENDED,
                Intent.ACTION_PACKAGES_UNSUSPENDED,
                Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE,
                Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE -> {
                    val packages = intent.getStringArrayExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST)
                    onPackageChanged(intent, null, packages)
                }
            }
        }
    }

}