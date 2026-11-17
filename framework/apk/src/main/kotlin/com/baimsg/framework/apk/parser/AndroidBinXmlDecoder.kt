package com.baimsg.framework.apk.parser

import com.baimsg.common.ktx.log.logE
import com.baimsg.framework.apk.util.IntegerUtils
import com.reandroid.apk.AndroidFrameworks
import com.reandroid.arsc.chunk.PackageBlock
import com.reandroid.arsc.chunk.xml.ResXmlDocument
import com.reandroid.arsc.chunk.xml.ResXmlPullParser
import com.reandroid.arsc.io.BlockReader
import org.xmlpull.v1.XmlPullParser.END_DOCUMENT
import org.xmlpull.v1.XmlPullParser.END_TAG
import org.xmlpull.v1.XmlPullParser.START_DOCUMENT
import org.xmlpull.v1.XmlPullParser.START_TAG
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.PrintStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public object AndroidBinXmlDecoder {
    @JvmStatic
    public fun isBinaryXml(buffer: ByteBuffer): Boolean {
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        buffer.mark()
        val version: Int = IntegerUtils.getUInt16(buffer)
        val header: Int = IntegerUtils.getUInt16(buffer)
        buffer.reset()
        // 0x0000 为 NULL 标头使用 NULL 标头的应用程序的唯一示例是 NP Manager
        return (version == 0x0003 || version == 0x0000) && header == 0x0008
    }

    @JvmStatic
    public fun decode(inputStream: InputStream): String {
        val buffer = ByteArrayOutputStream()
        val buf = ByteArray(1024 * 50)
        var n: Int
        while (-1 != (inputStream.read(buf).also { n = it })) {
            buffer.write(buf, 0, n)
        }
        return decode(buffer.toByteArray())
    }

    @JvmStatic
    public fun decode(data: ByteArray): String {
        return decode(ByteBuffer.wrap(data))
    }

    @JvmStatic
    public fun decode(byteBuffer: ByteBuffer): String {
        ByteArrayOutputStream().use { bos ->
            decode(byteBuffer, bos)
            val bs = bos.toByteArray()
            return String(bs, StandardCharsets.UTF_8)
        }
    }

    @JvmStatic
    public fun decode(byteBuffer: ByteBuffer, os: OutputStream) {
        runCatching {
            val reader = BlockReader(byteBuffer.array())
            val out = PrintStream(os)
            val resXmlDocument = ResXmlDocument()
            resXmlDocument.readBytes(reader)
            resXmlDocument.packageBlock = getFrameworkPackageBlock()
            val parser = ResXmlPullParser(resXmlDocument)
            val indent = StringBuilder(10)
            val indentStep = "  "
            out.println("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
            while (true) {
                when (parser.next()) {
                    START_TAG -> {
                        out.printf(
                            "%s<%s%s",
                            indent,
                            getNamespacePrefix(parser.prefix),
                            parser.name
                        )
                        indent.append(indentStep)
                        val nsStart = parser.getNamespaceCount(parser.depth - 1)
                        val nsEnd = parser.getNamespaceCount(parser.depth)
                        for (i in nsStart until nsEnd) {
                            out.printf(
                                "\n%sxmlns:%s=\"%s\"", indent,
                                parser.getNamespacePrefix(i),
                                parser.getNamespaceUri(i)
                            )
                        }
                        for (i in 0 until parser.attributeCount) {
                            out.printf(
                                "\n%s%s%s=\"%s\"",
                                indent,
                                getNamespacePrefix(parser.getAttributePrefix(i)),
                                parser.getAttributeName(i),
                                parser.getAttributeValue(i)
                            )
                        }
                        out.println(">")
                    }

                    END_TAG -> {
                        indent.setLength(indent.length - indentStep.length)
                        out.printf(
                            "%s</%s%s>%n",
                            indent,
                            getNamespacePrefix(parser.prefix),
                            parser.name
                        )
                    }

                    END_DOCUMENT -> return
                    START_DOCUMENT -> Unit
                }
            }
        }.onFailure {
            logE("AndroidBinXmlDecoder decode Fail ${it.message}")
        }
    }

    @JvmStatic
    private fun getNamespacePrefix(prefix: String): String {
        if (prefix.isEmpty()) {
            return ""
        }
        return "$prefix:"
    }

    private var sFrameworkPackageBlock: PackageBlock? = null

    @JvmStatic
    public fun getFrameworkPackageBlock(): PackageBlock {
        return sFrameworkPackageBlock ?: AndroidFrameworks.getLatest().tableBlock.allPackages.next()
            .also {
                sFrameworkPackageBlock = it
            }
    }

}