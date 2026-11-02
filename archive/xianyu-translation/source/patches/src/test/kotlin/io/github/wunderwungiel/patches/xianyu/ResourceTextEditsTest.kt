package io.github.wunderwungiel.patches.xianyu

import io.github.wunderwungiel.patches.xianyu.runtime.TranslationTable
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import org.w3c.dom.Document
import org.w3c.dom.Element

class ResourceTextEditsTest {
    private val table = TranslationTable.parse(
        "登录\tLog in\n返回\tBack\n{#1}人想要\t{#1} want this\n获取验证码\tGet code".byteInputStream(),
    )

    private fun parse(xml: String): Document = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(xml.byteInputStream())

    @Test
    fun `string values arrays and plurals are translated and other entries are kept`() {
        val document = parse("""<resources>
            <string name="a">登录</string><string name="b">Settings</string><string name="c">用户协议</string>
            <string-array name="d"><item>返回</item><item>5人想要</item></string-array>
            <style name="s"><item name="android:text">登录</item></style></resources>""")
        assertEquals(3, ResourceTextEdits.translateValues(document, table))
        val texts = document.getElementsByTagName("*").let { nodes ->
            (0 until nodes.length).map { (nodes.item(it) as Element).textContent.trim() }
        }
        assertEquals(listOf("Log in", "Settings", "用户协议"), texts.subList(1, 4))
        assertEquals(listOf("Back", "5 want this"), texts.subList(5, 7))
        assertEquals("登录", document.getElementsByTagName("style").item(0).textContent.trim())
    }

    @Test
    fun `strings with markup children are not touched`() {
        val document = parse("""<resources><string name="a">登录<b>返回</b></string></resources>""")
        assertEquals(0, ResourceTextEdits.translateValues(document, table))
    }

    @Test
    fun `layout text hint and description attributes are translated but references are kept`() {
        val document = parse("""<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android">
            <TextView android:text="登录" android:hint="获取验证码" android:contentDescription="返回"/>
            <TextView android:text="@string/login" android:id="@+id/x" android:tag="登录"/>
            <TextView android:text="欢迎"/></LinearLayout>""")
        assertEquals(3, ResourceTextEdits.translateAttributes(document, table))
        val views = document.getElementsByTagName("TextView")
        val first = views.item(0) as Element
        assertEquals("Log in", first.getAttributeNS("http://schemas.android.com/apk/res/android", "text"))
        assertEquals("Get code", first.getAttributeNS("http://schemas.android.com/apk/res/android", "hint"))
        assertEquals("Back", first.getAttributeNS("http://schemas.android.com/apk/res/android", "contentDescription"))
        val second = views.item(1) as Element
        assertEquals("@string/login", second.getAttributeNS("http://schemas.android.com/apk/res/android", "text"))
        assertEquals("登录", second.getAttribute("android:tag"))
        assertEquals("欢迎", (views.item(2) as Element).getAttributeNS("http://schemas.android.com/apk/res/android", "text"))
    }
}
