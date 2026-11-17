package com.baimsg.framework.apk.parser

import com.reandroid.apk.xmlencoder.XMLEncodeSource
import com.reandroid.xml.source.XMLFileParserSource
import com.reandroid.xml.source.XMLParserSource
import com.reandroid.xml.source.XMLStringParserSource
import java.io.File

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public object AndroidBinXmlEncoder {
    @JvmStatic
    public fun encodeFile(file: File): ByteArray {
        return encode(XMLFileParserSource(file.name, file))
    }

    @JvmStatic
    public fun encodeString(xml: String): ByteArray {
        return encode(XMLStringParserSource("String.xml", xml))
    }

    @JvmStatic
    private fun encode(xmlSource: XMLParserSource): ByteArray {
        val xmlEncodeSource = XMLEncodeSource(AndroidBinXmlDecoder.getFrameworkPackageBlock(), xmlSource)
        return xmlEncodeSource.bytes
    }
}
