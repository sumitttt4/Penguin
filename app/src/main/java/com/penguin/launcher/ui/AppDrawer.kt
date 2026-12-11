package com.penguin.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penguin.launcher.data.AppEntry
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.ui.components.AppMenuActions
import com.penguin.launcher.ui.components.AppTile
import com.penguin.launcher.ui.theme.LocalStyleSpec
import kotlinx.coroutines.launch

@Composable
fun AppDrawer(
    apps: List<AppEntry>,
    badged: Set<String>,
    settings: LauncherSettings,
    launchCounts: Map<String, Int>,
    drawer: DrawerState,
    focusSearch: Int,
    onLaunch: (AppEntry, Rect?) -> Unit,
    menuFor: (AppEntry) -> AppMenuActions,
    onWebSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalStyleSpec.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    val gridState = rememberLazyGridState()

    // Reset when the drawer closes.
    val closed = drawer.progress == 0f
    LaunchedEffect(closed) {
        if (closed) {
            query = ""
            focus.clearFocus()
            gridState.scrollToItem(0)
        }
    }
    // Opened from the search pill → jump straight into typing.
    LaunchedEffect(focusSearch) {
        if (focusSearch > 0) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    val results = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
            .sortedByDescending { it.label.startsWith(q, ignoreCase = true) }
    }
    val suggestions = remember(apps, launchCounts) {
        apps.filter { (launchCounts[it.key] ?: 0) > 0 }
            .sortedByDescending { launchCounts[it.key] ?: 0 }
            .take(settings.columns)
    }

    // Pull down at the top of the list → drawer closes, following the finger.
    val nested = remember(drawer) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0 && drawer.progress < 1f) {
                    drawer.dragBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0 && source == NestedScrollSource.UserInput) {
                    drawer.dragBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drawer.progress < 1f) {
                    drawer.settle(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    val headerDrag = rememberDraggableState { drawer.dragBy(it) }

    val iconSize = 52.dp * settings.iconScale
    val labelStyle = TextStyle(color = scheme.onSurface)
    val navPad = WindowInsets.navigationBars.asPaddingValues()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = scheme.surface.copy(alpha = spec.drawerAlpha),
        shape = RoundedCornerShape(topStart = spec.drawerCorner, topEnd = spec.drawerCorner),
    ) {
        Column(Modifier.statusBarsPadding().imePadding()) {
            Column(
                Modifier.draggable(
                    headerDrag, Orientation.Vertical,
                    onDragStopped = { v -> scope.launch { drawer.settle(v) } },
                ),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 36.dp, height = 4.dp).background(scheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(50)))
                }
                SearchField(
                    query = query,
                    onQuery = { query = it },
                    onSubmit = {
                        val first = results.firstOrNull()
                        when {
                            query.isBlank() -> Unit
                            first != null -> onLaunch(first, null)
                            else -> onWebSearch(query.trim())
                        }
                    },
                    focusRequester = focusRequester,
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.columns),
                state = gridState,
                modifier = Modifier.fillMaxSize().nestedScroll(nested),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = navPad.calculateBottomPadding() + 16.dp),
            ) {
                if (query.isBlank() && suggestions.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Suggested") }
                    items(suggestions, key = { "s_" + it.key }) { app ->
                        AppTile(app, iconSize, settings.iconShape, settings.themedIcons, true, labelStyle,
                            onLaunch = { onLaunch(app, it) }, menu = menuFor(app), badged = app.packageName in badged)
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = scheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
                items(results, key = { it.key }) { app ->
                    AppTile(app, iconSize, settings.iconShape, settings.themedIcons, true, labelStyle,
                        onLaunch = { onLaunch(app, it) }, menu = menuFor(app), badged = app.packageName in badged)
                }
                if (query.isNotBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier
                                .padding(16.dp)
                                .fillMaxWidth()
                                .background(scheme.secondaryContainer, RoundedCornerShape(50))
                                .clickable { onWebSearch(query.trim()) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Search, null, tint = scheme.onSecondaryContainer)
                            Spacer(Modifier.width(12.dp))
                            Text("Search the web for “${query.trim()}”", color = scheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(52.dp)
            .background(scheme.surfaceContainerHighest, RoundedCornerShape(50))
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon(Icons.Default.Search, null, tint = scheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text("Search apps", color = scheme.onSurfaceVariant, fontSize = 16.sp)
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = scheme.onSurface, fontSize = 16.sp),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Default.Close, "Clear",
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.clickable { onQuery("") },
            )
        }
    }
}
