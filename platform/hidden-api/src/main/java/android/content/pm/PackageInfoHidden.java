package android.content.pm;

import dev.rikka.tools.refine.RefineAs;

/**
 * Create by Baimsg on 2024/5/14
 **/
@RefineAs(PackageInfo.class)
public class PackageInfoHidden {

    public String overlayTarget;

    public boolean isOverlayPackage() {
        throw new RuntimeException("Stub");
    }
}
