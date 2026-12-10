package io.github.mossener.dailyhexagram.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.ui.components.MiniHexagram
import io.github.mossener.dailyhexagram.ui.components.YiIcons
import io.github.mossener.dailyhexagram.ui.components.chineseOrdinal
import io.github.mossener.dailyhexagram.ui.theme.TabularNumeralStyle
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    query: String,
    results: List<Hexagram>,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectHexagram: (Int) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    var searchFocused by remember { mutableStateOf(false) }
    var lastScrollQuery by rememberSaveable { mutableStateOf(query) }
    val largeFont = LocalDensity.current.fontScale >= 1.4f
    val columnCount = if (largeFont) 1 else 2

    LaunchedEffect(query) {
        if (query != lastScrollQuery) {
            lastScrollQuery = query
            gridState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
    ) {
        Column(
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "易经卦库",
                color = XuanPaperPalette.Seal,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = "六十四卦",
                color = XuanPaperPalette.Ink,
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "按卦名查找，或依文王卦序浏览。",
                color = XuanPaperPalette.Slate,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        val searchBox: @Composable (Modifier) -> Unit = { boxModifier ->
            val searchShape = RoundedCornerShape(6.dp)
            Row(
                modifier = boxModifier
                    .heightIn(min = 48.dp)
                    .clip(searchShape)
                    .background(XuanPaperPalette.Surface)
                    .border(
                        width = 1.dp,
                        color = if (searchFocused) XuanPaperPalette.Seal else XuanPaperPalette.SearchBorder,
                        shape = searchShape,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = YiIcons.Search,
                    contentDescription = null,
                    tint = XuanPaperPalette.Muted,
                    modifier = Modifier.size(18.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索卦名、全称或卦序，如「同人」",
                            color = XuanPaperPalette.Muted,
                            fontSize = 14.sp,
                            maxLines = if (largeFont) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = XuanPaperPalette.Ink,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(XuanPaperPalette.Seal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { searchFocused = it.isFocused }
                            .semantics { contentDescription = "搜索卦名、全称或卦序" }
                            .testTag("library_search_input"),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = onClearQuery,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("library_search_clear"),
                    ) {
                        Icon(
                            imageVector = YiIcons.Close,
                            contentDescription = "清空搜索",
                            tint = XuanPaperPalette.Muted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        if (largeFont) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                searchBox(Modifier.fillMaxWidth())
                Text(
                    text = "${results.size} / 64 卦",
                    color = XuanPaperPalette.Muted,
                    style = TabularNumeralStyle.copy(fontSize = 12.sp),
                    modifier = Modifier.testTag("library_count"),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                searchBox(Modifier.weight(1f))
                Text(
                    text = "${results.size} / 64 卦",
                    color = XuanPaperPalette.Muted,
                    style = TabularNumeralStyle.copy(fontSize = 12.sp),
                    maxLines = 1,
                    modifier = Modifier.testTag("library_count"),
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("library_grid"),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (results.isEmpty()) {
                item(span = { GridItemSpan(columnCount) }) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_empty_state"),
                        shape = RoundedCornerShape(6.dp),
                        color = XuanPaperPalette.Surface,
                        border = BorderStroke(1.dp, XuanPaperPalette.Line),
                    ) {
                        Text(
                            text = "没有找到“$query”。可以试试卦名、全称或卦序。",
                            color = XuanPaperPalette.Slate,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 28.dp),
                        )
                    }
                }
            } else {
                items(
                    items = results,
                    key = { it.id },
                ) { hex ->
                    LibraryHexagramCard(
                        hexagram = hex,
                        onClick = { onSelectHexagram(hex.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHexagramCard(
    hexagram: Hexagram,
    onClick: () -> Unit,
) {
    val cardShape = RoundedCornerShape(6.dp)
    val paddedId = hexagram.id.toString().padStart(2, '0')
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clip(cardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "查阅第${chineseOrdinal(hexagram.id)}卦${hexagram.title}"
            }
            .testTag("library_item_${hexagram.id}"),
        shape = cardShape,
        color = XuanPaperPalette.Surface,
        border = BorderStroke(1.dp, XuanPaperPalette.Line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MiniHexagram(bits = hexagram.bits)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "第 $paddedId 卦",
                    color = XuanPaperPalette.Muted,
                    style = TabularNumeralStyle.copy(fontSize = 11.sp),
                )
                Text(
                    text = hexagram.title,
                    color = XuanPaperPalette.Ink,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
