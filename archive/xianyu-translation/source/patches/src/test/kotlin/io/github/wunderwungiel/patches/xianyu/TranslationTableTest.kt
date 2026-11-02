package io.github.wunderwungiel.patches.xianyu

import io.github.wunderwungiel.patches.xianyu.runtime.TranslationTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TranslationTableTest {
    private fun table(vararg lines: String) =
        TranslationTable.parse(lines.joinToString("\n").byteInputStream())

    @Test
    fun `exact entries translate and unknown text passes through as null`() {
        val table = table("# comment", "", "搜索\tSearch", "首页\tHome")
        assertEquals("Search", table.translate("搜索"))
        assertEquals("Home", table.translate("首页"))
        assertNull(table.translate("搜索栏"))
    }

    @Test
    fun `text without ideographs is never looked up`() {
        val table = table("abc\tshould not match")
        assertNull(table.translate("abc"))
        assertNull(table.translate(null))
    }

    @Test
    fun `numeric templates keep the captured number`() {
        val table = table("{#1}人想要\t{#1} want this")
        assertEquals("196 want this", table.translate("196人想要"))
        assertEquals("1,200 want this", table.translate("1,200人想要"))
        assertNull(table.translate("很多人想要"))
    }

    @Test
    fun `free-text placeholders copy user content through unchanged`() {
        val table = table("{*1}小时前来过\tVisited {*1} hours ago", "卖家：{*1}\tSeller: {*1}")
        assertEquals("Seller: 用户_18742893", table.translate("卖家：用户_18742893"))
        assertEquals("Visited 2 hours ago", table.translate("2小时前来过"))
    }

    @Test
    fun `English side may reorder placeholders`() {
        val table = table("{#1}天{#2}小时\t{#2}h {#1}d")
        assertEquals("5h 3d", table.translate("3天5小时"))
    }

    @Test
    fun `the template with more fixed text wins`() {
        val table = table("{*1}\t{*1}!", "包邮{*1}\tFree shipping {*1}")
        assertEquals("Free shipping 48小时发货", table.translate("包邮48小时发货"))
    }

    @Test
    fun `tag lists are translated piece by piece and unknown pieces are kept`() {
        val table = table("明显使用痕迹\tObvious signs of use", "全新\tBrand new")
        assertEquals("ione|Obvious signs of use", table.translate("ione|明显使用痕迹"))
        assertEquals("Brand new | 小牛电动", table.translate("全新 | 小牛电动"))
        assertNull(table.translate("小牛电动|未知"))
    }

    @Test
    fun `zero-width spaces between characters are ignored when matching`() {
        val table = table("猜你可能在找\tYou might be looking for")
        assertEquals("You might be looking for", table.translate("猜​你​可​能​在​找"))
    }

    @Test
    fun `escapes and malformed lines are handled`() {
        val table = table("多行\tline1\\nline2", "没有译文\t", "\t无原文", "无制表符")
        assertEquals("line1\nline2", table.translate("多行"))
        assertNull(table.translate("没有译文"))
    }

    @Test
    fun `repeated lookups return the same cached result`() {
        val table = table("搜索\tSearch")
        repeat(3) { assertEquals("Search", table.translate("搜索")) }
        repeat(3) { assertNull(table.translate("未知文字")) }
    }

    @Test
    fun `translated placeholders look up their capture and keep unknown text`() {
        val table = table("已选中，{~1}\tSelected, {~1}", "推荐\tFor you")
        assertEquals("Selected, For you", table.translate("已选中，推荐"))
        assertEquals("Selected, 未知", table.translate("已选中，未知"))
    }

    @Test
    fun `multi-line labels are translated line by line`() {
        val table = table("品牌\tBrand", "{#1}人想要\t{#1} want this")
        assertEquals("Brand\nYadea/雅迪", table.translate("品牌\nYadea/雅迪"))
        assertEquals("Brand\n5 want this", table.translate("品牌\n5人想要"))
    }

    @Test
    fun `runs between span boundaries are translated and boundaries are remapped`() {
        val table = table("您已阅读并同意\tI agree to the", "《隐私权政策》\t“Privacy Policy”")
        val text = "您已阅读并同意《隐私权政策》"
        val runs = table.translateRuns(text, intArrayOf(0, 7, 14))!!
        assertEquals("I agree to the“Privacy Policy”", runs.text)
        assertEquals(listOf(0, 14, 30), runs.mapped.toList())
    }

    @Test
    fun `runs keep surrounding whitespace and report no change when nothing matches`() {
        val table = table("包邮\tFree shipping", "24小时发货\tShips in 24h")
        val runs = table.translateRuns("包邮 描述 24小时发货", intArrayOf(0, 2, 6, 12))!!
        assertEquals("Free shipping 描述 Ships in 24h", runs.text)
        assertNull(table.translateRuns("没有匹配", intArrayOf(0, 4)))
    }

    @Test
    fun `leading and trailing blanks are ignored for matching and kept in the result`() {
        val table = table("请输入手机号码\tEnter phone number")
        assertEquals(" Enter phone number", table.translate(" 请输入手机号码"))
        assertEquals("Enter phone number  ", table.translate("请输入手机号码  "))
        assertEquals("\tEnter phone number\n", table.translate("\t请输入手机号码\n"))
        assertNull(table.translate("   "))
    }
}
