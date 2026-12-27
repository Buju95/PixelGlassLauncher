package com.pixelglass.launcher.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.QuickContact
import com.pixelglass.launcher.system.SystemIntents
import com.pixelglass.launcher.ui.components.AppIconTile
import com.pixelglass.launcher.ui.theme.geminiIridescentBorder
import com.pixelglass.launcher.ui.theme.liquidGlass

/**
 * Pure ranking helper for universal local app search.
 * Scores exact > prefix > word-prefix > substring > package-name matches.
 */
fun rankAppSearch(apps: List<AppEntry>, rawQuery: String): List<AppEntry> {
    val query = rawQuery.trim().lowercase()
    if (query.isEmpty()) return apps.take(15)
    return apps
        .mapNotNull { entry ->
            val label = entry.label.lowercase()
            val pkg = entry.packageName.lowercase()
            val score = when {
                label == query -> 0
                label.startsWith(query) -> 1
                label.split(' ', '-', '_').any { it.startsWith(query) } -> 2
                label.contains(query) -> 3
                pkg.contains(query) -> 4
                else -> return@mapNotNull null
            }
            score to entry
        }
        .sortedWith(compareBy<Pair<Int, AppEntry>> { it.first }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.label })
        .map { it.second }
}

/**
 * Pure filter for Android 17 Contacts Picker shared Quick Contacts.
 */
fun filterQuickContacts(contacts: List<QuickContact>, rawQuery: String): List<QuickContact> {
    val query = rawQuery.trim().lowercase()
    if (query.isEmpty()) return contacts.take(6)
    return contacts.filter {
        it.displayName.lowercase().contains(query) ||
            it.phoneNumber?.lowercase()?.contains(query) == true ||
            it.email?.lowercase()?.contains(query) == true
    }
}

/**
 * Frosted Liquid Glass universal search sheet migrated to Compose 1.13 state-based BasicTextField.
 * Integrates apps, Android 17 session-only Contacts Picker quick contacts, and Google/Gemini handoff.
 */
@Composable
fun UniversalSearchOverlay(
    apps: List<AppEntry>,
    quickContacts: List<QuickContact>,
    iconCache: BoundedIconCache,
    iconPackPackage: String?,
    forceMonochromeIcons: Boolean,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onPickContactsClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val searchState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val query = searchState.text.toString()
    val rankedApps = remember(apps, query) { rankAppSearch(apps, query) }
    val matchedContacts = remember(quickContacts, query) { filterQuickContacts(quickContacts, query) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .clickable(enabled = false) {},
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .liquidGlass(cornerRadius = 28.dp, shape = CircleShape, elevation = 16.dp)
                    .geminiIridescentBorder(
                        cornerRadius = 28.dp,
                        isFocused = true,
                        animate = true,
                        strokeWidth = 1.8.dp,
                    )
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                BasicTextField(
                    state = searchState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorator = { innerTextField ->
                        if (searchState.text.isEmpty()) {
                            Text(
                                text = "Search apps, contacts & web…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.55f),
                            )
                        }
                        innerTextField()
                    },
                )
                if (searchState.text.isNotEmpty()) {
                    IconButton(onClick = { searchState.clearText() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = Color.White.copy(alpha = 0.85f),
                        )
                    }
                } else {
                    IconButton(onClick = onPickContactsClick) {
                        Icon(
                            imageVector = Icons.Rounded.PersonSearch,
                            contentDescription = "Add contact via Android 17 Picker",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (query.isNotBlank()) {
                    item(key = "web_handoff") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .liquidGlass(cornerRadius = 20.dp, elevation = 6.dp)
                                    .clickable {
                                        SystemIntents.openGoogleWebSearch(context, query)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Search Google", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .liquidGlass(cornerRadius = 20.dp, elevation = 6.dp)
                                    .clickable {
                                        SystemIntents.openGemini(context)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFB6A4FF), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Ask Gemini", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }

                if (matchedContacts.isNotEmpty() || query.isBlank()) {
                    item(key = "contacts_card") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = 26.dp, shape = RoundedCornerShape(26.dp), elevation = 10.dp)
                                .padding(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Contacts · Session Picker",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.78f),
                                )
                                Text(
                                    text = "+ Pick",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onPickContactsClick)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            if (matchedContacts.isEmpty()) {
                                Text(
                                    text = "Share specific contacts via Android 17's permission-free picker",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.58f),
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            } else {
                                Spacer(Modifier.height(8.dp))
                                matchedContacts.forEach { contact ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(contact.displayName, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                            Text(
                                                contact.phoneNumber ?: contact.email ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.65f),
                                            )
                                        }
                                        contact.phoneNumber?.let { phone ->
                                            IconButton(onClick = { SystemIntents.openDialer(context, phone) }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color(0xFF81C995), modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { SystemIntents.openSms(context, phone) }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = "Message", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        contact.email?.let { email ->
                                            IconButton(onClick = { SystemIntents.openEmail(context, email) }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.Rounded.Email, contentDescription = "Email", tint = Color(0xFFB6A4FF), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }

                item(key = "apps_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 28.dp, shape = RoundedCornerShape(28.dp), elevation = 10.dp)
                            .padding(14.dp),
                    ) {
                        Text(
                            text = if (query.isBlank()) "Quick Apps" else "Apps (${rankedApps.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        val rows = (rankedApps.take(20).size + 4) / 5
                        val gridHeight = (rows.coerceAtLeast(1) * 86).dp
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            userScrollEnabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(gridHeight),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = rankedApps.take(20),
                                key = { it.stableKey },
                            ) { entry ->
                                AppIconTile(
                                    entry = entry,
                                    iconCache = iconCache,
                                    loadDrawable = loadDrawable,
                                    baseIconSize = 48.dp,
                                    showLabel = true,
                                    iconPackPackage = iconPackPackage,
                                    forcedMonochrome = forceMonochromeIcons,
                                    onClick = {
                                        onLaunchApp(entry)
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
