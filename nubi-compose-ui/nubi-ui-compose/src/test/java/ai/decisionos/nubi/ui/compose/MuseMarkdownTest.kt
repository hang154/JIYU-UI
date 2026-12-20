package ai.decisionos.nubi.ui.compose

import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.node.Heading
import org.commonmark.node.FencedCodeBlock
import org.junit.Assert.*
import org.junit.Test

class MuseMarkdownTest {
    @Test fun replyPreservesOriginalAndStyles() {
        val raw = "**867 × 43 = 37,281**"
        val node = MuseMarkdown.parse(raw).firstChild
        for (dark in listOf(true,false)) {
            val parsed = MuseMarkdown.inline(node, MusePalette(dark))
            assertEquals("867 × 43 = 37,281", parsed.text)
            assertEquals(700,parsed.spanStyles.single().item.fontWeight?.weight)
        }
    }
    @Test fun tableAndCode() {
        val blocks = MuseMarkdown.parse("## 버스\n\n| 후보 | 예시 |\n|---|---|\n| **번호** | 8 |\n\n```\n**code**\n```").children()
        assertTrue(blocks[0] is Heading)
        assertTrue(blocks[1] is TableBlock)
        val rows=blocks[1].children().flatMap { it.children() }
        assertEquals(2,rows.size)
        assertEquals("번호",MuseMarkdown.inline(rows.last().firstChild,MusePalette(false)).text)
        assertEquals("**code**\n",(blocks[2] as FencedCodeBlock).literal)
    }
    @Test fun quoteWithNestedTable() {
        val quote = MuseMarkdown.parse("> **수량**\n>\n> | 이름 | 개수 |\n> |---|---|\n> | 파랑 | 27 |").firstChild
        assertTrue(quote is org.commonmark.node.BlockQuote)
        val table = quote.children().last()
        assertTrue(table is TableBlock)
        assertEquals("27", MuseMarkdown.inline(table.lastChild.firstChild.lastChild, MusePalette(true)).text)
    }

    @Test fun validateLinks() {
        assertTrue(MuseMarkdown.link("https://www.unist.ac.kr/"))
        listOf("javascript:alert(1)","intent:abc","http://name@example.com","file:///tmp/data","//example.com").forEach {
            assertFalse(MuseMarkdown.link(it))
        }
        val node=MuseMarkdown.parse("![이미지](https://example.com/test) [링크](javascript:bad)").firstChild
        val body=MuseMarkdown.inline(node,MusePalette(true))
        assertEquals("이미지 링크",body.text)
        assertTrue(body.getLinkAnnotations(0,body.length).isEmpty())
    }
}
