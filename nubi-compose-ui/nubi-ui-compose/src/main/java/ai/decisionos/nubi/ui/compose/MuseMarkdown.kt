package ai.decisionos.nubi.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URI
import org.commonmark.ext.gfm.tables.*
import org.commonmark.node.*
import org.commonmark.node.Text as Literal
import org.commonmark.parser.Parser

// Same syntax as ChatMarkdownHtml. No HTML/WebView execution or automatic image fetch.
internal object MuseMarkdown {
    private val parser = Parser.builder().extensions(listOf(TablesExtension.create())).build()

    fun parse(source: String): Node = parser.parse(source)
    fun link(url: String): Boolean = url.length <= 3000 && runCatching {
        val uri = URI(url)
        uri.scheme?.lowercase() in setOf("http","https") && uri.host != null && uri.userInfo == null
    }.getOrDefault(false)

    fun inline(node: Node, colors: MusePalette): AnnotatedString = buildAnnotatedString {
        fun AnnotatedString.Builder.add(n: Node) {
            when (n) {
                is Literal -> append(n.literal)
                is Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = colors.Chip)) { append(n.literal) }
                is HardLineBreak, is SoftLineBreak -> append('\n')
                is StrongEmphasis -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { n.children().forEach { add(it) } }
                is Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { n.children().forEach { add(it) } }
                is Link -> if (link(n.destination)) {
                    val style = SpanStyle(color = colors.Link, textDecoration = TextDecoration.Underline)
                    withLink(LinkAnnotation.Url(n.destination, TextLinkStyles(style))) { n.children().forEach { add(it) } }
                } else n.children().forEach { add(it) }
                is HtmlInline -> append(n.literal)
                is HtmlBlock -> append(n.literal)
                else -> n.children().forEach { add(it) }
            }
        }
        add(node)
    }
}

internal fun Node.children() = generateSequence(firstChild) { it.next }.toList()

@Composable
internal fun MuseAssistantText(source: String) {
    val blocks = remember(source) { MuseMarkdown.parse(source).children() }
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            blocks.forEach { MarkdownBlock(it) }
        }
    }
}

@Composable
private fun MarkdownBlock(node: Node) {
    val colors = MuseColors
    when (node) {
        is ThematicBreak -> HorizontalDivider(color = colors.GlassBorder)
        is TableBlock -> MarkdownTable(node)
        // Nested tables use subcomposition. Draw the quote rule after measurement
        // so we never query intrinsic sizes from a BoxWithConstraints descendant.
        is BlockQuote -> Column(
            Modifier.drawBehind { drawRect(colors.Link, size = Size(3.dp.toPx(), size.height)) }
                .padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            node.children().forEach { MarkdownBlock(it) }
        }
        is ListBlock -> {
            val start = (node as? OrderedList)?.startNumber
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                node.children().forEachIndexed { i, item ->
                    Row {
                        Text(if (start == null) "•  " else "${start+i}. ",color = colors.TextSecondary, fontSize = 15.sp, lineHeight = 22.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            item.children().forEach { MarkdownBlock(it) }
                        }
                    }
                }
            }
        }
        is FencedCodeBlock, is IndentedCodeBlock -> {
            val literal = if (node is FencedCodeBlock) node.literal else (node as IndentedCodeBlock).literal
            Text(literal.trimEnd('\n'), Modifier.background(colors.Chip,RoundedCornerShape(10.dp))
                .horizontalScroll(rememberScrollState()).padding(10.dp), color = colors.TextPrimary,
                fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp, softWrap = false)
        }
        else -> {
            val size = when ((node as? Heading)?.level) { 1 -> 21f; 2 -> 19f; null -> 15.5f; else -> 17f }
            val content = remember(node, colors) { MuseMarkdown.inline(node, colors) }
            Text(content, color = colors.TextPrimary, fontSize = size.sp, lineHeight = (size + 7).sp,
                fontWeight = if (node is Heading) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
private fun MarkdownTable(table: TableBlock) {
    val colors = MuseColors
    val rows = remember(table) { table.children().flatMap { it.children() }.map { it.children().filterIsInstance<TableCell>() } }
    val columns = rows.maxOfOrNull { it.size } ?: return
    if (columns == 0) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val first = if (columns == 2) (maxWidth * .34f).coerceIn(76.dp, 116.dp) else 126.dp
        val rest = if (columns == 1) maxWidth else maxOf(130.dp, (maxWidth - first)/(columns - 1))
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            rows.forEachIndexed { i, cells ->
                Row(Modifier.height(IntrinsicSize.Min).background(if (i == 0) colors.Chip else colors.Surface)) {
                    repeat(columns) { col ->
                        val cell = cells.getOrNull(col)
                        val content = remember(cell, colors) { cell?.let { MuseMarkdown.inline(it, colors) } ?: AnnotatedString("") }
                        Text(content, Modifier.width(if (col == 0 && columns > 1) first else rest)
                            .fillMaxHeight().border(.5.dp, colors.GlassBorder).padding(8.dp),
                            color = colors.TextPrimary, fontSize = 13.5.sp, lineHeight = 20.sp,
                            fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                            textAlign = when (cell?.alignment) {
                                TableCell.Alignment.RIGHT -> TextAlign.End
                                TableCell.Alignment.CENTER -> TextAlign.Center
                                else -> TextAlign.Start
                            })
                    }
                }
            }
        }
    }
}
