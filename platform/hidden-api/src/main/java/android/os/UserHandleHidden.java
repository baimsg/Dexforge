package android.os;

import android.annotation.AppIdInt;
import android.annotation.UserIdInt;

import dev.rikka.tools.refine.RefineAs;
import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/5/7
 **/
@RefineAs(UserHandle.class)
public class UserHandleHidden {
    /**
     * 指示设备上所有用户的用户 ID
     */
    @UserIdInt
    public static final int USER_ALL = -1;

    /**
     * 未定义的用户 ID
     */
    @UserIdInt
    public static final int USER_NULL = -10000;

    /**
     * 检查两个 uid 的用户 id 是否相同，即它们属于同一用户.
     */
    public static boolean isSameUser(int uid1, int uid2) {
        return HiddenUtil.throwUOE(uid1, uid2);
    }

    /**
     * 检查两个 uid 是否引用同一个应用程序 id，忽略 uid 的用户 id 部分.
     *
     * @param uid1 要比较的uid
     * @param uid2 其他要比较的 uid
     * @return 两个 uid 的 appId 是否相同
     */
    public static boolean isSameApp(int uid1, int uid2) {
        return HiddenUtil.throwUOE(uid1, uid2);
    }

    /**
     * UID 是否是“隔离”UID.
     */
    public static boolean isIsolated(int uid) {
        return HiddenUtil.throwUOE(uid);
    }

    /**
     * UID是否属于常规应用程序 *注意* 由于独立的 UID，“不是常规应用程序”并不意味着“它是系统”
     * 使用 {@code #isCore} 来实现.
     */
    public static boolean isApp(int uid) {
        return HiddenUtil.throwUOE(uid);
    }

    /**
     * 返回给定 uid 的用户 id.
     */
    @UserIdInt
    public static int getUserId(int uid) {
        return HiddenUtil.throwUOE(uid);
    }

    /**
     * 返回由 userId 和 appId 组成的 uid
     */
    public static int getUid(@UserIdInt int userId, @AppIdInt int appId) {
        return HiddenUtil.throwUOE(userId, appId);
    }

    /**
     * 返回给定 uid 的应用程序 id（或基本 uid），从中删除用户 id
     */
    @AppIdInt
    public static int getAppId(int uid) {
        return HiddenUtil.throwUOE(uid);
    }

    /**
     * 返回当前进程的用户id
     *
     * @return 当前进程的用户id
     */
    @UserIdInt
    public static int myUserId() {
        return HiddenUtil.throwUOE();
    }

    /**
     * 生成 uid 的文本表示形式，分解其各个组件——用户、应用程序、隔离等.
     */
    public static void formatUid(StringBuilder sb, int uid) {
        HiddenUtil.throwUOE(sb, uid);
    }

    public int getIdentifier() {
        return HiddenUtil.throwUOE();
    }
}