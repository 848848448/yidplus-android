package com.yidplus.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Composer extras: WhatsApp-style formatting buttons and @-mention
 * autocomplete. The message text itself still uses the site's *bold*
 * _italic_ ~strike~ `code` markers (see parseRichText); these tools only
 * wrap the selection in those markers or insert an @-mention, so nothing
 * about the message format changes on the server.
 */

/**
 * The chat message field, with the same look as before. It reports the
 * text selection, and while text is selected it shows a small Format row
 * above the field (Bold, Italic, Strikethrough, Monospace), like WhatsApp
 * shows when text is selected. With no selection the row is hidden.
 */
@Composable
fun CsComposerField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: @Composable () -> Unit,
    maxLines: Int,
    textStyle: TextStyle,
    shape: Shape,
    colors: TextFieldColors,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    onSelectionChange: (TextRange) -> Unit
) {
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    LaunchedEffect(value) {
        if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
    }
    Column(modifier) {
        if (!field.selection.collapsed) {
            CsFormatRow { marker ->
                val (newText, newSel) = wrapSelection(field.text, field.selection, marker)
                field = TextFieldValue(newText, newSel)
                onValueChange(newText)
                onSelectionChange(newSel)
            }
        }
        TextField(
            value = field,
            onValueChange = { next ->
                field = next
                onSelectionChange(next.selection)
                if (next.text != value) onValueChange(next.text)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = placeholder,
            maxLines = maxLines,
            textStyle = textStyle,
            shape = shape,
            colors = colors,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions
        )
    }
}

@Composable
private fun CsFormatRow(onFormat: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Format",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 2.dp)
        )
        IconButton(onClick = { onFormat("*") }) { Icon(Sym.FormatBold, contentDescription = "Bold") }
        IconButton(onClick = { onFormat("_") }) { Icon(Sym.FormatItalic, contentDescription = "Italic") }
        IconButton(onClick = { onFormat("~") }) { Icon(Sym.StrikethroughS, contentDescription = "Strikethrough") }
        IconButton(onClick = { onFormat("`") }) { Icon(Sym.Code, contentDescription = "Monospace") }
    }
}

/**
 * Wrap the selected text in [marker] (or take it off again if the
 * selection is already wrapped). With no selection, insert an empty pair
 * and put the cursor between the markers so the next typed word is
 * formatted.
 */
fun wrapSelection(text: String, sel: TextRange, marker: String): Pair<String, TextRange> {
    if (sel.collapsed) {
        val at = sel.start.coerceIn(0, text.length)
        val newText = text.substring(0, at) + marker + marker + text.substring(at)
        return newText to TextRange(at + marker.length)
    }
    val start = minOf(sel.start, sel.end).coerceIn(0, text.length)
    val end = maxOf(sel.start, sel.end).coerceIn(0, text.length)
    val selected = text.substring(start, end)
    if (selected.length >= marker.length * 2 && selected.startsWith(marker) && selected.endsWith(marker)) {
        val inner = selected.substring(marker.length, selected.length - marker.length)
        val unwrapped = text.substring(0, start) + inner + text.substring(end)
        return unwrapped to TextRange(start, start + inner.length)
    }
    val wrapped = text.substring(0, start) + marker + selected + marker + text.substring(end)
    return wrapped to TextRange(start, start + marker.length + selected.length + marker.length)
}

/**
 * The @-mention being typed at [cursor], if any: the start of the "@word"
 * and the word after the @. The @ must start a word, so an email address
 * never opens the list. Works with Yiddish/Hebrew names too.
 */
fun mentionQuery(text: String, cursor: Int): Pair<Int, String>? {
    if (cursor <= 0 || cursor > text.length) return null
    var i = cursor - 1
    while (i >= 0 && (text[i].isLetterOrDigit() || text[i] == '_')) i--
    if (i < 0 || text[i] != '@') return null
    if (i > 0 && !text[i - 1].isWhitespace()) return null
    return i to text.substring(i + 1, cursor)
}

/** Replace the "@word" at [at]..[cursor] with "@nick " and return the new text and cursor. */
fun insertMention(text: String, at: Int, cursor: Int, nick: String): Pair<String, Int> {
    val replacement = "@$nick "
    val newText = text.substring(0, at) + replacement + text.substring(cursor)
    return newText to (at + replacement.length)
}

/** The @-mention list above the composer: group members matching [query] (all of them when it is empty). */
@Composable
fun CsMentionPopup(members: List<ChMember>, query: String, onPick: (ChMember) -> Unit) {
    val shown = remember(members, query) {
        val q = query.trim().lowercase()
        members.filter { q.isEmpty() || it.nick.lowercase().contains(q) }.take(5)
    }
    if (shown.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            shown.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onPick(m) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChAvatar(m.photo, m.nick, m.id, 36.dp)
                    Text(
                        text = m.nick,
                        modifier = Modifier.padding(start = 12.dp),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
