package com.baimsg.framework.apk.parser

import androidx.collection.ArraySet

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public class ManifestIntentFilter {
    public val actions: ArraySet<String> = ArraySet()
    public val categories: ArraySet<String> = ArraySet()
    public val data: ArrayList<ManifestData> = ArrayList()
    public var priority: Int = 0

    public class ManifestData {
        public var scheme: String? = null
        public var host: String? = null
        public var port: String? = null
        public var path: String? = null
        public var pathPattern: String? = null
        public var pathPrefix: String? = null
        public var pathSuffix: String? = null
        public var pathAdvancedPattern: String? = null
        public var mimeType: String? = null
    }
}
