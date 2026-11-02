package io.github.wunderwungiel.patches.xianyu

import io.github.wunderwungiel.patches.xianyu.runtime.TranslationTable
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

/** Translates interface text stored in decoded Android resources using the shared dictionary. */
internal object ResourceTextEdits {
    private const val androidNamespace = "http://schemas.android.com/apk/res/android"
    private val textAttributes = listOf(
        "text", "hint", "contentDescription", "title", "titleCondensed", "summary",
        "label", "dialogTitle", "prompt", "description", "tooltipText",
    )
    private val valueElements = setOf("string", "item")

    /** Translates `<string>` values and `<item>` entries of string arrays and plurals. Returns the edit count. */
    fun translateValues(document: Document, table: TranslationTable): Int {
        var edited = 0
        for (tag in valueElements) {
            val elements = document.getElementsByTagName(tag)
            for (index in 0 until elements.length) {
                val element = elements.item(index) as Element
                if (tag == "item" && element.parentNode?.nodeName !in setOf("string-array", "plurals", "array")) continue
                if (translateText(element, table)) edited++
            }
        }
        return edited
    }

    /** Translates literal text attributes in layouts, menus and preference screens. Resource references are kept. */
    fun translateAttributes(document: Document, table: TranslationTable): Int {
        var edited = 0
        val elements = document.getElementsByTagName("*")
        for (index in 0 until elements.length) {
            val element = elements.item(index) as Element
            for (name in textAttributes) {
                val attribute = element.getAttributeNodeNS(androidNamespace, name) ?: element.getAttributeNode("android:$name") ?: continue
                val value = attribute.value
                if (value.startsWith("@") || value.startsWith("?")) continue
                val translated = table.translate(value) ?: continue
                attribute.value = translated
                edited++
            }
        }
        return edited
    }

    private fun translateText(element: Element, table: TranslationTable): Boolean {
        val children = element.childNodes
        if ((0 until children.length).any { children.item(it).nodeType == Node.ELEMENT_NODE }) return false
        val text = element.textContent ?: return false
        val translated = table.translate(text) ?: return false
        element.textContent = translated
        return true
    }
}
