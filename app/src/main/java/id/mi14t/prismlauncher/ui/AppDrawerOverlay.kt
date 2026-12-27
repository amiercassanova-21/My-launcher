package id.mi14t.prismlauncher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.mi14t.prismlauncher.data.AppEntry
import id.mi14t.prismlauncher.data.AppFolder
import id.mi14t.prismlauncher.data.IconShapeOption
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.themedSurface
import java.text.DecimalFormat

/**
 * Swipe-up App Drawer inspired by Xiaomi HyperOS + modern one-hand launchers:
 * - Custom folders displayed right at the top (long-press folder to manage/pin to Home)
 * - Floating bottom Search pill ("Pencarian") with instant calculator in the thumb zone
 * - "+ Folder" button right beside search for fast folder creation
 * - Translucent overlay tint honoring user's custom photo wallpaper
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    theme: LauncherThemeSpec,
    apps: List<AppEntry>,
    appMap: Map<String, AppEntry>,
    folders: List<AppFolder>,
    customLabels: Map<String, String>,
    hiddenPackages: Set<String>,
    showHiddenApps: Boolean,
    badgeCounts: Map<String, Int>,
    showNotifDots: Boolean,
    iconShape: IconShapeOption,
    drawerDimPercent: Int,
    gridColumns: Int,
    wrapIcons: Boolean,
    showLabels: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onLongPressFolder: (AppFolder) -> Unit,
    onCreateFolderClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val calcResult = remember(query) { evaluateMathExpression(query.trim()) }
    val drawerFolders = remember(folders, query, appMap) {
        val base = folders.filter { it.showInDrawer }
        val q = query.trim()
        if (q.isEmpty()) base else base.filter { it.name.contains(q, ignoreCase = true) }
    }
    val visibleApps = remember(apps, hiddenPackages, showHiddenApps) {
        if (showHiddenApps) apps else apps.filterNot { hiddenPackages.contains(it.packageName) }
    }
    val filteredApps = remember(visibleApps, customLabels, query) {
        val q = query.trim()
        if (q.isEmpty()) visibleApps
        else visibleApps.filter { app ->
            val label = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            label.contains(q, ignoreCase = true) || app.label.contains(q, ignoreCase = true)
        }
    }

    val dimAlpha = (drawerDimPercent / 100f).coerceIn(0.10f, 0.92f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backgroundColor.copy(alpha = dimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            // Subtle drag-down handle pill at top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .padding(top = 10.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(theme.textPrimary.copy(alpha = 0.35f))
                )
            }

            // Scrollable Folders + Apps grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (drawerFolders.isNotEmpty()) {
                    items(drawerFolders, key = { "dfolder_${it.id}" }) { folder ->
                        val preview = folder.packages.mapNotNull { appMap[it] }
                        val totalBadge = if (showNotifDots) {
                            folder.packages.sumOf { badgeCounts[it] ?: 0 }
                        } else 0
                        Box(
                            modifier = Modifier.combinedClickable(
                                onClick = { onOpenFolder(folder) },
                                onLongClick = { onLongPressFolder(folder) }
                            )
                        ) {
                            FolderIconTile(
                                theme = theme,
                                folder = folder,
                                previewApps = preview,
                                iconShape = iconShape,
                                showLabel = showLabels,
                                badgeCount = totalBadge,
                                tileSize = if (gridColumns == 5) 52.dp else 60.dp,
                                onClick = { onOpenFolder(folder) },
                                onLongClick = { onLongPressFolder(folder) }
                            )
                        }
                    }

                    // Thin divider between custom folders & individual apps
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .height(1.dp)
                                .background(theme.textPrimary.copy(alpha = 0.14f))
                        )
                    }
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    val label = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
                    val badge = if (showNotifDots) (badgeCounts[app.packageName] ?: 0) else 0
                    AppIconTile(
                        theme = theme,
                        app = app,
                        displayLabel = label,
                        wrapIcon = wrapIcons,
                        showLabel = showLabels,
                        iconShape = iconShape,
                        badgeCount = badge,
                        tileSize = if (gridColumns == 5) 52.dp else 60.dp,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) }
                    )
                }

                if (filteredApps.isEmpty() && drawerFolders.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "Tidak ada aplikasi ditemukan",
                            color = theme.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }

            // Instant calculator pill floats right above bottom search bar!
            if (calcResult != null) {
                val formatted = remember(calcResult) { DecimalFormat("#,###.####").format(calcResult) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .themedSurface(
                            theme = theme,
                            cornerRadius = 16.dp,
                            inset = true,
                            highlighted = true,
                            shadowScale = 0.5f
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Hasil", formatted))
                            Toast.makeText(context, "Hasil disalin: $formatted", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${query.trim()} =", color = theme.textSecondary, fontSize = 13.sp)
                    Text(formatted, color = theme.accentColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Bottom floating search bar ("Pencarian") + "+ Folder" + Close (1-hand thumb zone!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .themedSurface(
                            theme = theme,
                            cornerRadius = 23.dp,
                            elevated = true,
                            shadowScale = 0.65f
                        )
                        .padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = theme.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Pencarian (${filteredApps.size})",
                                color = theme.textSecondary.copy(alpha = 0.8f),
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = theme.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(theme.accentColor),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hapus",
                            tint = theme.textSecondary,
                            modifier = Modifier
                                .size(17.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { query = "" }
                        )
                    }
                }

                ThemedIconPill(
                    theme = theme,
                    size = 46.dp,
                    onClick = onCreateFolderClick
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Buat Folder",
                        tint = theme.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                ThemedIconPill(
                    theme = theme,
                    size = 46.dp,
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = theme.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

/**
 * Safe recursive-descent arithmetic evaluator supporting +, -, *, /, (, ), decimals.
 */
private fun evaluateMathExpression(raw: String): Double? {
    if (raw.isEmpty() || !raw.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null
    val expr = raw.replace(" ", "").replace('x', '*').replace('×', '*').replace('÷', '/')
    if (!expr.all { it.isDigit() || it in "+-*/()." }) return null

    class Parser {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < expr.length) expr[pos].code else -1
        }

        private fun eat(target: Int): Boolean {
            if (ch == target) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val v = parseExpr()
            if (pos < expr.length) throw IllegalArgumentException("Unexpected trailing char")
            return v
        }

        private fun parseExpr(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Div by zero")
                        x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val start = pos
            return if (eat('('.code)) {
                val inner = parseExpr()
                if (!eat(')'.code)) throw IllegalArgumentException("Unclosed paren")
                inner
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                expr.substring(start, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected char")
            }
        }
    }

    return try {
        val result = Parser().parse()
        if (result.isNaN() || result.isInfinite()) null else result
    } catch (_: Exception) {
        null
    }
}
