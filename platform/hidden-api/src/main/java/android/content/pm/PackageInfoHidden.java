package android.content.pm;

import android.os.Build;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import dev.rikka.tools.refine.RefineAs;
import misc.utils.HiddenUtil;

/**
 * PackageInfo 系统隐藏字段与方法。
 */
@RefineAs(PackageInfo.class)
public class PackageInfoHidden {

    public boolean coreApp;

    @Nullable
    public String overlayTarget;

    @RequiresApi(Build.VERSION_CODES.Q)
    @Nullable
    public String targetOverlayableName;

    @RequiresApi(Build.VERSION_CODES.P)
    @Nullable
    public String overlayCategory;

    @RequiresApi(Build.VERSION_CODES.O)
    public int overlayPriority;

    @RequiresApi(Build.VERSION_CODES.O)
    @Deprecated
    public boolean isStaticOverlay;

    @RequiresApi(Build.VERSION_CODES.O)
    public static final int FLAG_OVERLAY_STATIC = 1 << 1;

    @RequiresApi(Build.VERSION_CODES.O)
    public static final int FLAG_OVERLAY_TRUSTED = 1 << 2;

    @RequiresApi(Build.VERSION_CODES.O)
    @Deprecated
    public int overlayFlags;

    @RequiresApi(Build.VERSION_CODES.R)
    public boolean mOverlayIsStatic;

    public boolean isOverlayPackage() {
        return HiddenUtil.throwUOE();
    }

    @RequiresApi(Build.VERSION_CODES.P)
    public boolean isStaticOverlayPackage() {
        return HiddenUtil.throwUOE();
    }
}
