package io.github.wunderwungiel.patches.xianyu

import io.github.wunderwungiel.patches.xianyu.runtime.TranslationTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TranslationDictionaryTest {
    private val placeholder = Regex("""\{([#*~])(\d)\}""")
    private val cjk = Regex("[一-鿿]")

    private fun entries(): List<Pair<String, String>> {
        val stream = checkNotNull(javaClass.classLoader.getResourceAsStream("xianyu/translations/en.tsv")) {
            "Missing xianyu/translations/en.tsv"
        }
        return stream.bufferedReader().readLines()
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line ->
                val tab = line.indexOf('\t')
                assertTrue(tab > 0 && tab < line.length - 1, "Malformed dictionary line: $line")
                line.substring(0, tab) to line.substring(tab + 1)
            }
    }

    private val table get() = javaClass.classLoader.getResourceAsStream("xianyu/translations/en.tsv")!!
        .use { TranslationTable.parse(it) }

    @Test
    fun `keys are unique and every key contains Chinese text`() {
        val keys = entries().map { it.first }
        assertEquals(keys.size, keys.toSet().size, "Duplicate keys: " + keys.groupBy { it }.filter { it.value.size > 1 }.keys)
        keys.forEach { assertTrue(cjk.containsMatchIn(it), "Key without Chinese text: $it") }
    }

    @Test
    fun `English values contain no Chinese text`() {
        entries().forEach { (zh, en) -> assertTrue(!cjk.containsMatchIn(en), "Untranslated text in value for $zh: $en") }
    }

    @Test
    fun `English placeholders exist in the Chinese key and numbers are not reused for different captures`() {
        entries().forEach { (zh, en) ->
            val source = placeholder.findAll(zh).map { it.groupValues[2] }.toList()
            assertEquals(source.size, source.toSet().size, "Repeated placeholder number in $zh")
            placeholder.findAll(en).forEach {
                assertTrue(it.groupValues[2] in source, "Placeholder ${it.value} in '$en' is not captured by '$zh'")
            }
        }
    }

    @Test
    fun `strings captured from the guest crawl translate`() {
        val table = table
        assertEquals("Home", table.translate("首页"))
        assertEquals("196 want this", table.translate("196人想要"))
        assertEquals("Posted 7 hours ago|Within 1,000 km", table.translate("7小时前发布|0.1万公里以内"))
        assertEquals("2 haggled, 657 want this", table.translate("2人小刀价657人想要"))
        assertEquals("Selected, For you", table.translate("已选中，推荐"))
        assertEquals("Me, not selected", table.translate("我的，未选中状态"))
        assertEquals("Free shipping, ships within 48 hours", table.translate("包邮48小时发货"))
        assertEquals("You might be looking for", table.translate("猜​你​可​能​在​找​"))
    }

    @Test
    fun `product content is left alone`() {
        val table = table
        assertNull(table.translate("雅迪电动车，奶油白复古款，成色几乎全新"))
        assertNull(table.translate("用户_18742893"))
    }
}
