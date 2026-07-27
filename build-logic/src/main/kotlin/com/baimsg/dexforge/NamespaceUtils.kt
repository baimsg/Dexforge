package com.baimsg.dexforge


internal fun getDefaultPackageName(moduleName: String): String {
    return "com.baimsg${moduleName.replace(":", ".").replace("-", "")}"
}
