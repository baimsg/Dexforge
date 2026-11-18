package com.baimsg.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Message
import android.os.Process
import androidx.annotation.UiThread
import androidx.annotation.WorkerThread
import androidx.core.os.BundleCompat

/**
 * 监听系统以及内部应用包变更广播的基础抽象类。
 */
public abstract class PackageChangeReceiver : BroadcastReceiver() {
    public companion object {
        private const val APPLICATION_ID = "com.baimsg.dexforge"

        /**
         * 指定某些包已被更改。它包含 [Intent.EXTRA_CHANGED_PACKAGE_LIST]。
         */
        @JvmStatic
        public val ACTION_PACKAGE_ALTERED: String = "$APPLICATION_ID.action.PACKAGE_ALTERED"

        /**
         * 指定某些包已被添加。它包含 [Intent.EXTRA_CHANGED_PACKAGE_LIST]。
         */
        @JvmStatic
        public val ACTION_PACKAGE_ADDED: String = "$APPLICATION_ID.action.PACKAGE_ADDED"

        /**
         * 指定某些包已被删除。它包含 [Intent.EXTRA_CHANGED_PACKAGE_LIST]。
         */
        @JvmStatic
        public val ACTION_PACKAGE_REMOVED: String = "$APPLICATION_ID.action.PACKAGE_REMOVED"

        /**
         * 数据库中包信息变更通知。包含 [Intent.EXTRA_CHANGED_PACKAGE_LIST]。
         */
        @JvmStatic
        public val ACTION_DB_PACKAGE_ALTERED: String = "$APPLICATION_ID.action.DB_PACKAGE_ALTERED"

        /**
         * 数据库中新增包通知。包含 [Intent.EXTRA_CHANGED_PACKAGE_LIST]。
         */
        @JvmStatic
        public val ACTION_DB_PACKAGE_ADDED: String = "$APPLICATION_ID.action.DB_PACKAGE_ADDED"

        /**
         * 数据库中删除包通知。包含 [Intent.EXTRA_CHANGED_PACKAGE_LIST]。
         */
        @JvmStatic
        public val ACTION_DB_PACKAGE_REMOVED: String = "$APPLICATION_ID.action.DB_PACKAGE_REMOVED"
    }

    @WorkerThread
    protected abstract fun onPackageChanged(intent: Intent, uid: Int?, packages: Array<String>?)

    @UiThread
    override fun onReceive(context: Context?, intent: Intent) {
        val pendingResult = goAsync()
        val thread = HandlerThread("PackageChangeReceiver", Process.THREAD_PRIORITY_BACKGROUND)
        thread.start()
        val receiverHandler = object : Handler(thread.looper) {
            override fun handleMessage(msg: Message) {
                try {
                    val receivedIntent = BundleCompat.getParcelable(msg.data, "intent", Intent::class.java)
                    if (receivedIntent != null) {
                        dispatchIntent(receivedIntent)
                    }
                } finally {
                    try {
                        pendingResult.finish()
                    } catch (ignored: Throwable) {
                    }
                    thread.quitSafely()
                }
            }
        }
        val msg = receiverHandler.obtainMessage()
        val args = Bundle()
        args.putParcelable("intent", intent)
        msg.data = args
        receiverHandler.sendMessage(msg)
    }

    private fun dispatchIntent(intent: Intent) {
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

            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_CHANGED,
            Intent.ACTION_PACKAGE_RESTARTED -> {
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
