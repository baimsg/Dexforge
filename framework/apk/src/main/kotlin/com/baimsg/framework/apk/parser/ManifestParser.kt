package com.baimsg.framework.apk.parser

import android.content.ComponentName
import com.baimsg.common.ktx.log.logI
import com.baimsg.common.zip.compat.ZipFileCompat
import com.reandroid.arsc.chunk.xml.ResXmlDocument
import com.reandroid.arsc.chunk.xml.ResXmlElement
import com.reandroid.arsc.io.BlockReader
import java.io.IOException
import java.nio.ByteBuffer

/**
 * Create by Baimsg on 2024/12/18
 *
 */
@Suppress("unused")
public class ManifestParser(private val manifestBytes: ByteBuffer) {

    public constructor(manifestBytes: ByteArray) : this(ByteBuffer.wrap(manifestBytes))

    public constructor(apkFile: String) : this(ByteBuffer.wrap(ZipFileCompat(apkFile).use { zip ->
        zip.getEntry("AndroidManifest.xml")?.let {
            zip.getInputStream(it).readBytes()
        } ?: byteArrayOf()
    }))

    public companion object {
        /**
         * manifest
         */
        private const val TAG_MANIFEST: String = "manifest"

        private const val ATTR_MANIFEST_PACKAGE: String = "package"

        private const val TAG_OVERLAY = "overlay"
        private const val TAG_USES_SDK = "uses-sdk"

        /**
         * manifest -> application
         */
        private const val TAG_APPLICATION: String = "application"

        /**
         * manifest -> application -> activity|activity-alias|service|receiver|provider
         */
        private const val TAG_ACTIVITY: String = "activity"
        private const val TAG_ACTIVITY_ALIAS: String = "activity-alias"
        private const val TAG_SERVICE: String = "service"
        private const val TAG_RECEIVER: String = "receiver"
        private const val TAG_PROVIDER: String = "provider"

        /**
         * android:name
         */
        private const val ATTR_NAME: String = "name"

        /**
         * manifest -> application -> (component) -> intent-filter
         */
        private const val TAG_INTENT_FILTER: String = "intent-filter"

        /**
         * android:priority
         */
        private const val ATTR_PRIORITY: String = "priority"

        /**
         * manifest -> application -> (component) -> intent-filter -> action|category|data
         */
        private const val TAG_ACTION: String = "action"
        private const val TAG_CATEGORY: String = "category"
        private const val TAG_DATA: String = "data"
    }

    private var mPackageName: String? = null

    public fun parseUsesSdk(): Map<String, Any> {
        runCatching {
            val reader = BlockReader(manifestBytes.array())
            val xmlBlock = ResXmlDocument()
            xmlBlock.readBytes(reader)
            xmlBlock.packageBlock = AndroidBinXmlDecoder.getFrameworkPackageBlock()
            val resManifestElement = xmlBlock.documentElement
            // manifest
            if (TAG_MANIFEST != resManifestElement.name) {
                throw IOException("\"manifest\" tag not found.")
            }
            return buildMap {
                val resXmlElementIt: Iterator<ResXmlElement> = resManifestElement.getElements(TAG_USES_SDK)
                // manifest -> uses-sdk
                val resOverlayElement = resXmlElementIt.next()
                resOverlayElement.attributes.forEach { attr ->
                    put(attr.name, attr.decodeValue())
                }
            }
        }
        return emptyMap()
    }

    public fun parseOverlay(): Map<String, Any> {
        runCatching {
            val reader = BlockReader(manifestBytes.array())
            val xmlBlock = ResXmlDocument()
            xmlBlock.readBytes(reader)
            xmlBlock.packageBlock = AndroidBinXmlDecoder.getFrameworkPackageBlock()
            val resManifestElement = xmlBlock.documentElement
            // manifest
            if (TAG_MANIFEST != resManifestElement.name) {
                throw IOException("\"manifest\" tag not found.")
            }
            return buildMap {
                val resXmlElementIt: Iterator<ResXmlElement> = resManifestElement.getElements(TAG_OVERLAY)
                // manifest -> overlay
                val resOverlayElement = resXmlElementIt.next()
                resOverlayElement.attributes.forEach { attr ->
                    put(attr.name, attr.decodeValue())
                }
            }
        }
        return emptyMap()
    }

    public fun parseComponents(): List<ManifestComponent> {
        runCatching {
            val reader = BlockReader(manifestBytes.array())
            val xmlBlock = ResXmlDocument()
            xmlBlock.readBytes(reader)
            xmlBlock.packageBlock = AndroidBinXmlDecoder.getFrameworkPackageBlock()
            val resManifestElement = xmlBlock.documentElement
            // manifest
            if (TAG_MANIFEST != resManifestElement.name) {
                throw IOException("\"manifest\" tag not found.")
            }
            val packageName = getAttributeValue(resManifestElement, ATTR_MANIFEST_PACKAGE)
                ?: throw IOException("\"manifest\" does not have required attribute \"package\".")
            mPackageName = packageName

            // manifest -> application
            var resApplicationElement: ResXmlElement? = null
            var resXmlElementIt: Iterator<ResXmlElement> = resManifestElement.getElements(TAG_APPLICATION)
            if (resXmlElementIt.hasNext()) {
                resApplicationElement = resXmlElementIt.next()
            }
            if (resXmlElementIt.hasNext()) {
                throw IOException("\"manifest\" has duplicate \"application\" tags.")
            }
            if (resApplicationElement == null) {
                logI("package $mPackageName does not have \"application\" tag.")
                return emptyList()
            }

            // manifest -> application -> component
            val componentIfList: MutableList<ManifestComponent> = ArrayList(resApplicationElement.elementsCount)
            resXmlElementIt = resApplicationElement.elements
            while (resXmlElementIt.hasNext()) {
                val elem = resXmlElementIt.next()
                val tagName = elem.name
                when (tagName) {
                    TAG_ACTIVITY, TAG_ACTIVITY_ALIAS, TAG_SERVICE, TAG_RECEIVER, TAG_PROVIDER -> componentIfList.add(
                        parseComponentInfo(elem)
                    )
                }
            }
            return componentIfList
        }
        return emptyList()
    }

    @Throws(IOException::class)
    private fun parseComponentInfo(componentElement: ResXmlElement): ManifestComponent {
        val componentName = getAttributeValue(componentElement, ATTR_NAME)
            ?: throw IOException("\"" + componentElement.name + "\" does not have  required attribute \"android:name\".")
        val componentIf = ManifestComponent(ComponentName(mPackageName!!, componentName))
        // manifest -> application -> component -> intent-filter
        val resXmlElementIt: Iterator<ResXmlElement> =
            componentElement.getElements(TAG_INTENT_FILTER)
        while (resXmlElementIt.hasNext()) {
            val elem = resXmlElementIt.next()
            componentIf.intentFilters.add(parseIntentFilter(elem))
        }
        return componentIf
    }

    private fun parseIntentFilter(intentFilterElement: ResXmlElement): ManifestIntentFilter {
        val intentFilter = ManifestIntentFilter()
        val priorityString = getAttributeValue(intentFilterElement, ATTR_PRIORITY)
        if (priorityString != null) {
            intentFilter.priority = priorityString.toInt()
        }
        // manifest -> application -> component -> intent-filter -> action|category|data
        val resXmlElementIt = intentFilterElement.elements
        while (resXmlElementIt.hasNext()) {
            val elem = resXmlElementIt.next()
            when (elem.name) {
                TAG_ACTION -> getAttributeValue(elem, ATTR_NAME)?.let {
                    intentFilter.actions.add(it)
                }

                TAG_CATEGORY -> getAttributeValue(elem, ATTR_NAME)?.let {
                    intentFilter.categories.add(it)
                }

                TAG_DATA -> intentFilter.data.add(parseData(elem))
            }
        }
        return intentFilter
    }

    private fun parseData(dataElement: ResXmlElement): ManifestIntentFilter.ManifestData {
        val data: ManifestIntentFilter.ManifestData = ManifestIntentFilter.ManifestData()
        for (i in 0 until dataElement.attributeCount) {
            val attribute = dataElement.getAttributeAt(i)
            if (attribute.equalsName("scheme")) {
                data.scheme = attribute.valueAsString
            } else if (attribute.equalsName("host")) {
                data.host = attribute.valueAsString
            } else if (attribute.equalsName("port")) {
                data.port = attribute.valueAsString
            } else if (attribute.equalsName("path")) {
                data.path = attribute.valueAsString
            } else if (attribute.equalsName("pathPrefix")) {
                data.pathPrefix = attribute.valueAsString
            } else if (attribute.equalsName("pathSuffix")) {
                data.pathSuffix = attribute.valueAsString
            } else if (attribute.equalsName("pathPattern")) {
                data.pathPattern = attribute.valueAsString
            } else if (attribute.equalsName("pathAdvancedPattern")) {
                data.pathAdvancedPattern = attribute.valueAsString
            } else if (attribute.equalsName("mimeType")) {
                data.mimeType = attribute.valueAsString
            } else {
                logI("Unknown intent-filter > data attribute ${attribute.name}")
            }
        }
        return data
    }

    private fun getAttributeValue(element: ResXmlElement, attrName: String): String? {
        for (i in 0 until element.attributeCount) {
            val attribute = element.getAttributeAt(i)
            if (attribute.equalsName(attrName)) {
                return attribute.valueAsString
            }
        }
        return null
    }
}