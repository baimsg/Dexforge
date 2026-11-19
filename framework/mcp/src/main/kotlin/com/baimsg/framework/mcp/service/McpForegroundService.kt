package com.baimsg.framework.mcp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.baimsg.common.ktx.log.logI
import com.baimsg.framework.mcp.server.McpServerController
import dev.zacsweers.metro.Inject

/**
 * 守护端侧 MCP SSE 服务端持续后台运行的前台服务（MCP Foreground Service）。
 *
 * ## 职责与定位
 * 当 PC 端 AI 宿主通过 USB ADB 端口转发或局域网连接手机时，目标设备经常需要切换至后台、
 * 冷启动其他被分析应用或息屏运行。
 * 本前台服务挂载系统常驻通知，向 Android 系统声明前台执行优先级，避免系统 OOM Killer 误杀 MCP 服务进程。
 */
public class McpForegroundService : Service() {

    public companion object {
        public const val CHANNEL_ID: String = "dexforge_mcp_service"
        public const val NOTIFICATION_ID: Int = 1001

        public const val ACTION_START: String = "com.baimsg.framework.mcp.ACTION_START"
        public const val ACTION_STOP: String = "com.baimsg.framework.mcp.ACTION_STOP"
        public const val EXTRA_PORT: String = "extra_port"

        /**
         * 静态引用注入，便于服务启动时获取控制器
         */
        public var serverController: McpServerController? = null

        /**
         * 便捷启动前台服务。
         *
         * @param context 上下文
         * @param port 服务监听端口
         */
        public fun start(context: Context, port: Int = McpServerController.DEFAULT_PORT) {
            val intent = Intent(context, McpForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /**
         * 便捷停止前台服务。
         *
         * @param context 上下文
         */
        public fun stop(context: Context) {
            val intent = Intent(context, McpForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                logI("McpForegroundService: Received stop action")
                serverController?.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            else -> {
                val port = intent?.getIntExtra(EXTRA_PORT, McpServerController.DEFAULT_PORT)
                    ?: McpServerController.DEFAULT_PORT
                logI("McpForegroundService: Starting foreground service on port $port")

                val notification = buildNotification(port)
                startForeground(NOTIFICATION_ID, notification)

                serverController?.start(serverPort = port)
            }
        }

        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DexForge MCP Server",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "DexForge Model Context Protocol embedded server background daemon"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(port: Int): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DexForge MCP Server 已启动")
            .setContentText("正在监听端口 $port (支持 ADB: adb forward tcp:$port tcp:$port)")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
