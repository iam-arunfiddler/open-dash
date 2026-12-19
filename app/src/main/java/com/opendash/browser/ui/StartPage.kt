package com.opendash.browser.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opendash.browser.R
import com.opendash.browser.data.db.QuickLinkEntity
import com.opendash.browser.model.UrlNormalizer
import com.opendash.browser.web.FaviconCache
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class BrandTileStyle(
    val logoRes: Int?,
    val glowColor: Color,
    val badgeBg: Color,
    val wordmark: String? = null
)

private fun brandStyleFor(url: String, accentHex: String): BrandTileStyle {
    val host = UrlNormalizer.extractHost(url) ?: ""
    val fallbackAccent = runCatching { Color(android.graphics.Color.parseColor(accentHex)) }
        .getOrDefault(Color(0xFF38BDF8))
    return when {
        host.endsWith("youtube.com") || host.endsWith("youtu.be") ->
            BrandTileStyle(R.drawable.logo_youtube, Color(0xFFFF0033), Color(0xFF2B0A10))
        host.endsWith("netflix.com") ->
            BrandTileStyle(R.drawable.logo_netflix, Color(0xFFE50914), Color(0xFF290709))
        host.endsWith("primevideo.com") || host.contains("amazon.") ->
            BrandTileStyle(R.drawable.logo_primevideo, Color(0xFF00A8E1), Color(0xFF072133), wordmark = "prime video")
        host.endsWith("twitch.tv") ->
            BrandTileStyle(R.drawable.logo_twitch, Color(0xFF9146FF), Color(0xFF1F1136))
        host.endsWith("plex.tv") ->
            BrandTileStyle(R.drawable.logo_plex, Color(0xFFE5A00D), Color(0xFF2B2009))
        host.contains("jellyfin") ->
            BrandTileStyle(R.drawable.logo_jellyfin, Color(0xFF00A4DC), Color(0xFF0B2236))
        else ->
            BrandTileStyle(null, fallbackAccent, fallbackAccent.copy(alpha = 0.16f))
    }
}

@Composable
fun StartPage(
    quickLinks: List<QuickLinkEntity>,
    tabCount: Int,
    faviconRevision: Int,
    onOpenUrl: (String) -> Unit,
    onOpenLocalVideos: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddQuickLink: (title: String, url: String, accentHex: String) -> Unit,
    onUpdateQuickLink: (QuickLinkEntity) -> Unit,
    onDeleteQuickLink: (QuickLinkEntity) -> Unit,
    onMoveQuickLink: (from: Int, to: Int) -> Unit,
    onOpenSetupGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var editMode by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<QuickLinkEntity?>(null) }

    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs)) }

    // Put the 3 hero streaming apps first, then Phone Videos slot cleanly at index 3
    val gridLinks = remember(quickLinks) { quickLinks }
    val primaryRowLinks = remember(gridLinks) { gridLinks.take(3) }
    val secondaryRowLinks = remember(gridLinks) { gridLinks.drop(3) }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .background(
                Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(240f, 60f),
                    radius = 780f
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(1150f, 620f),
                    radius = 760f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Sleek single cockpit header (no redundant second search bar!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = timeText,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.5).sp
                    )
                    Image(
                        painter = painterResource(id = R.drawable.logo_opendash),
                        contentDescription = "OpenDash logo",
                        modifier = Modifier.size(30.dp)
                    )
                    Column {
                        Text(
                            text = "OpenDash",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    )
                    Text(
                        text = "Your drive. Your browser. Zero tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassActionPill(
                        icon = {
                            Icon(
                                imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (editMode) "Done editing" else "Edit tiles",
                                modifier = Modifier.size(18.dp),
                                tint = if (editMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        label = if (editMode) "Done" else "Edit",
                        highlighted = editMode,
                        onClick = { editMode = !editMode }
                    )
                    GlassIconPill(onClick = onOpenTabs) {
                        BadgedBox(
                            badge = {
                                if (tabCount > 1) {
                                    Badge { Text("$tabCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Tab, contentDescription = "Tabs", modifier = Modifier.size(20.dp))
                        }
                    }
                    GlassIconPill(onClick = onOpenLibrary) {
                        Icon(Icons.AutoMirrored.Rounded.LibraryBooks, contentDescription = "Bookmarks & History", modifier = Modifier.size(20.dp))
                    }
                    GlassIconPill(onClick = onOpenSetupGuide) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Android Auto Setup Guide", modifier = Modifier.size(20.dp))
                    }
                    GlassIconPill(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Single unified command/search bar
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        "Search web or type a URL (e.g. youtube.com)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        if (query.isNotBlank()) {
                            onOpenUrl(query)
                            query = ""
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            // Balanced widescreen 4x2 Bento Media Grid
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                val cardHeight = if (maxHeight >= 300.dp) 156.dp else 132.dp

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Row 1: Top 3 streaming services with real logos
                    itemsIndexed(primaryRowLinks, key = { _, item -> "p_${item.id}" }) { index, item ->
                        BrandQuickLinkCard(
                            item = item,
                            faviconRevision = faviconRevision,
                            editMode = editMode,
                            featured = true,
                            cardHeight = cardHeight,
                            canMoveLeft = index > 0,
                            canMoveRight = index < quickLinks.lastIndex,
                            onClick = { if (!editMode) onOpenUrl(item.url) else editingItem = item },
                            onMoveLeft = { onMoveQuickLink(index, index - 1) },
                            onMoveRight = { onMoveQuickLink(index, index + 1) },
                            onDelete = { onDeleteQuickLink(item) }
                        )
                    }

                    // Slot 4: Built-in Offline Phone Videos hero card
                    item(key = "phone_videos_hero") {
                        LocalVideosHeroCard(
                            cardHeight = cardHeight,
                            onClick = onOpenLocalVideos
                        )
                    }

                    // Row 2: Secondary media apps + user-pinned sites
                    itemsIndexed(secondaryRowLinks, key = { _, item -> "s_${item.id}" }) { offset, item ->
                        val actualIndex = offset + primaryRowLinks.size
                        BrandQuickLinkCard(
                            item = item,
                            faviconRevision = faviconRevision,
                            editMode = editMode,
                            featured = false,
                            cardHeight = cardHeight,
                            canMoveLeft = actualIndex > 0,
                            canMoveRight = actualIndex < quickLinks.lastIndex,
                            onClick = { if (!editMode) onOpenUrl(item.url) else editingItem = item },
                            onMoveLeft = { onMoveQuickLink(actualIndex, actualIndex - 1) },
                            onMoveRight = { onMoveQuickLink(actualIndex, actualIndex + 1) },
                            onDelete = { onDeleteQuickLink(item) }
                        )
                    }

                    // Add Site card
                    item(key = "add_site_card") {
                        AddSiteCard(
                            cardHeight = cardHeight,
                            onClick = { showAddDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        QuickLinkEditorDialog(
            dialogTitle = "Add Site",
            initialTitle = "",
            initialUrl = "https://",
            initialAccent = "#38BDF8",
            onDismiss = { showAddDialog = false },
            onConfirm = { title, url, accent ->
                onAddQuickLink(title, url, accent)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        QuickLinkEditorDialog(
            dialogTitle = "Edit Site",
            initialTitle = item.title,
            initialUrl = item.url,
            initialAccent = item.accentHex,
            onDismiss = { editingItem = null },
            onConfirm = { title, url, accent ->
                onUpdateQuickLink(item.copy(title = title, url = url, accentHex = accent))
                editingItem = null
            }
        )
    }
}

@Composable
private fun GlassActionPill(
    icon: @Composable () -> Unit,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
        },
        modifier = Modifier
            .height(44.dp)
            .border(
                1.dp,
                if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun GlassIconPill(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        modifier = Modifier
            .size(44.dp)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun BrandQuickLinkCard(
    item: QuickLinkEntity,
    faviconRevision: Int,
    editMode: Boolean,
    featured: Boolean,
    cardHeight: androidx.compose.ui.unit.Dp,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onClick: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val style = remember(item.url, item.accentHex) { brandStyleFor(item.url, item.accentHex) }
    val favicon = remember(item.url, faviconRevision, style.logoRes) {
        if (style.logoRes == null) FaviconCache.load(context, item.url)?.asImageBitmap() else null
    }
    val surfaceColor = MaterialTheme.colorScheme.surface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        style.glowColor.copy(alpha = if (featured) 0.28f else 0.16f),
                        surfaceColor.copy(alpha = 0.94f),
                        surfaceColor
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(420f, 380f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        style.glowColor.copy(alpha = if (featured) 0.55f else 0.35f),
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (style.logoRes != null) {
                Image(
                    painter = painterResource(id = style.logoRes),
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(if (featured) 58.dp else 48.dp)
                )
                if (style.wordmark != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = style.wordmark,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(style.badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (favicon != null) {
                        Image(
                            bitmap = favicon,
                            contentDescription = item.title,
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Text(
                            text = item.title.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = style.glowColor
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = UrlNormalizer.displayHost(item.url),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (editMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                IconButton(onClick = onMoveLeft, enabled = canMoveLeft, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Move left",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onMoveRight, enabled = canMoveRight, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Move right",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalVideosHeroCard(
    cardHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val accentA = Color(0xFF0EA5E9)
    val accentB = Color(0xFF6366F1)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentA.copy(alpha = 0.34f),
                        accentB.copy(alpha = 0.24f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accentA.copy(alpha = 0.65f), accentB.copy(alpha = 0.45f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accentA, accentB))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = "MX Player",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "MX Player",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Play offline videos",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddSiteCard(
    cardHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.48f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add site",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Add Site",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickLinkEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialUrl: String,
    initialAccent: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String, accentHex: String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var selectedAccent by remember { mutableStateOf(initialAccent) }
    val palette = listOf("#38BDF8", "#FF0033", "#E50914", "#00A8E1", "#9146FF", "#E5A00D", "#10B981")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedAccent == hex) 3.dp else 0.dp,
                                    color = if (selectedAccent == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedAccent = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title.trim(), url.trim(), selectedAccent) },
                enabled = url.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
