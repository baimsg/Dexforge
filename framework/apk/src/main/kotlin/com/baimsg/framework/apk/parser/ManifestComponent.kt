package com.baimsg.framework.apk.parser

import android.content.ComponentName

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public class ManifestComponent(public val cn: ComponentName) {
    public val intentFilters: ArrayList<ManifestIntentFilter> = ArrayList()
}
