import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    `kotlin-dsl`
}

group = "com.bamsg.buildlogic"

kotlin {
    jvmToolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get())
    }
}

tasks {
    validatePlugins {
        enableStricterValidation = true
        failOnWarning = true
    }
}

dependencies {
    compileOnly(libs.bundles.plugins)
    compileOnly(files(currentLibs.javaClass.superclass.protectionDomain.codeSource.location))
}

private val currentLibs: LibrariesForLibs get() = libs

private fun NamedDomainObjectContainer<PluginDeclaration>.register(
    provider: Provider<PluginDependency>,
    function: PluginDeclaration.() -> Unit,
) = register(provider.get().pluginId) {
    id = name
    function()
}
