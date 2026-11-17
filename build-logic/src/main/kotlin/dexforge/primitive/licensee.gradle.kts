package dexforge.primitive

import app.cash.licensee.UnusedAction

plugins {
    app.cash.licensee
}

licensee {
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    allowUrl("https://developer.android.com/studio/terms.html")
    allowUrl("https://opensource.org/licenses/MIT") // MIT
    allowUrl("https://github.com/icerockdev/moko-permissions/blob/master/LICENSE.md") // Apache-2.0
    allowUrl("https://github.com/jordond/materialkolor/blob/master/LICENSE") // MIT
    allowUrl("http://www.opensource.org/licenses/BSD-2-Clause") // BSD-2-Clause
    allowUrl("http://www.opensource.org/licenses/BSD-3-Clause") // BSD-3-Clause
    allowUrl("http://www.spdx.org/licenses/BSD-4-Clause") // BSD-4-Clause
    allowUrl("https://jsoup.org/license")
    allowUrl("http://www.antlr.org/license.html")
    allowUrl("https://github.com/DATL4G/jcef/blob/dev/LICENSE.txt")
    allowUrl("https://developer.amazon.com/support/legal/pml")
    allowUrl("https://raw.githubusercontent.com/apollographql/apollo-kotlin/main/LICENSE")
    allowUrl("https://opensource.org/license/mit")
    allowUrl("https://github.com/RikkaApps/HiddenApiRefinePlugin/blob/main/LICENSE")
    allowUrl("http://antlr.org/license.html")
    allowUrl("https://www.bouncycastle.org/licence.html")
    allowUrl("https://raw.githubusercontent.com/google/flatbuffers/master/LICENSE")
    allowUrl("https://github.com/HighCapable/KavaRef/blob/main/LICENSE")
    allowUrl("https://github.com/topjohnwu/libcxx/blob/master/LICENSE.TXT")

    ignoreDependencies("com.github.topjohnwu.libsu", "core") {
        because("issues with JitPack")
    }
    ignoreDependencies("com.github.topjohnwu.libsu", "service") {
        because("issues with JitPack")
    }
    ignoreDependencies("com.github.topjohnwu.libsu", "nio") {
        because("issues with JitPack")
    }

    unusedAction(UnusedAction.IGNORE)
}
