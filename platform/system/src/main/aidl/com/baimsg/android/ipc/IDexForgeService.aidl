// SPDX-License-Identifier: GPL-3.0-or-later

package com.baimsg.android.ipc;

import android.os.IBinder;

/**
 * DexForge 特权守护进程核心服务接口 (DexForge Root Service)。
 *
 * 在后台 Root 进程中常驻运行，提供以下特权能力：
 * 1. 查询特权进程的实际 UID (通常为 0)；
 * 2. 以 Root 身份获取系统级隐藏服务 IBinder；
 * 3. 获取特权文件系统服务 (FileSystemManager) IBinder；
 * 4. 配合 PROXY_BINDER_TRANSACTION 代理所有系统服务的底层调用。
 */
interface IDexForgeService {
    /** 获取服务所在进程的 UID (Root 为 0) */
    int getUid() = 12;

    /** 以 Root 权限向 ServiceManager 请求系统服务 IBinder */
    IBinder getService(in String serviceName) = 14;

    /** 获取特权文件系统服务 IBinder */
    IBinder getFileSystemService() = 15;
}
