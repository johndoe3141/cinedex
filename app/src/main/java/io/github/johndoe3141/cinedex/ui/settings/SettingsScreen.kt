package io.github.johndoe3141.cinedex.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.SingletonImageLoader
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.AppSettings
import io.github.johndoe3141.cinedex.data.FakeTmdbRepository
import io.github.johndoe3141.cinedex.data.LocaleOption
import io.github.johndoe3141.cinedex.data.ThemeMode
import io.github.johndoe3141.cinedex.data.TmdbConfig
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.data.auth.AuthUiState
import io.github.johndoe3141.cinedex.model.AuthState
import io.github.johndoe3141.cinedex.ui.components.CineDexBrandBadge
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.theme.DeepNavy
import io.github.johndoe3141.cinedex.ui.theme.CineDexTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Combined Settings & About screen for CineDex:
 * - Appearance (System / Light / Dark)
 * - Content & Discovery (auto-detected Language & Region with overrides, Include Adult Content)
 * - Storage (Clear Coil image cache)
 * - About CineDex & mandatory TMDB Attribution
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    repository: TmdbRepository = FakeTmdbRepository(),
    authUiState: AuthUiState = AuthUiState(),
    onSignInClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onIncludeAdultChange: (Boolean) -> Unit,
    onHomeClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showLanguagePicker by remember { mutableStateOf(false) }
    var showRegionPicker by remember { mutableStateOf(false) }
    var languageOptions by remember { mutableStateOf(AppSettings.SupportedLanguages) }
    var regionOptions by remember { mutableStateOf(AppSettings.SupportedRegions) }
    var isLoadingOptions by remember { mutableStateOf(false) }
    var cacheStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showLanguagePicker) {
        if (showLanguagePicker) {
            isLoadingOptions = true
            languageOptions = repository.getSupportedLanguages()
            isLoadingOptions = false
        }
    }

    LaunchedEffect(showRegionPicker) {
        if (showRegionPicker) {
            isLoadingOptions = true
            regionOptions = repository.getSupportedRegions()
            isLoadingOptions = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CineDexTopAppBar(
            title = stringResource(R.string.settings_title),
            onHomeClick = onHomeClick
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // --- 0. TMDB Account ---
            item {
                SectionHeader(stringResource(R.string.settings_section_account))
                Spacer(modifier = Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        when (val state = authUiState.authState) {
                            is AuthState.SignedIn -> {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "@${state.username}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_signed_in_v4),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onSignOutClick,
                                    enabled = !authUiState.isLoading
                                ) {
                                    Text(stringResource(R.string.action_sign_out))
                                }
                            }

                            is AuthState.SignedOut -> {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_not_signed_in),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_connect_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onSignInClick,
                                    enabled = !authUiState.isLoading
                                ) {
                                    Text(stringResource(R.string.action_sign_in))
                                }
                            }
                        }
                    }
                }
            }

            // --- 1. Appearance ---
            item {
                SectionHeader(stringResource(R.string.settings_section_appearance))
                Spacer(modifier = Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            val (label, desc) = when (mode) {
                                ThemeMode.SYSTEM -> stringResource(R.string.theme_system) to stringResource(R.string.theme_system_desc)
                                ThemeMode.LIGHT -> stringResource(R.string.theme_light) to stringResource(R.string.theme_light_desc)
                                ThemeMode.DARK -> stringResource(R.string.theme_dark) to stringResource(R.string.theme_dark_desc)
                            }
                            ThemeOptionRow(
                                label = label,
                                description = desc,
                                icon = when (mode) {
                                    ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                    ThemeMode.LIGHT -> Icons.Default.LightMode
                                    ThemeMode.DARK -> Icons.Default.DarkMode
                                },
                                selected = settings.themeMode == mode,
                                onSelect = { onThemeModeChange(mode) }
                            )
                            if (index < ThemeMode.entries.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }

            // --- 2. Content & Discovery ---
            item {
                val detectedLang = AppSettings.detectSystemTmdbLanguage(context)
                val detectedRegion = AppSettings.detectSystemRegionCode(context)
                val languageSubtitle = if (settings.languageOverride.isBlank()) {
                    "${stringResource(R.string.theme_system)} ($detectedLang)"
                } else {
                    settings.languageDisplayLabel
                }
                val regionSubtitle = if (settings.regionOverride.isBlank()) {
                    "${stringResource(R.string.theme_system)} ($detectedRegion)"
                } else {
                    settings.regionDisplayLabel
                }

                SectionHeader(stringResource(R.string.settings_section_content))
                Spacer(modifier = Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ClickablePreferenceRow(
                            icon = Icons.Default.Translate,
                            title = stringResource(R.string.settings_language),
                            subtitle = languageSubtitle,
                            onClick = { showLanguagePicker = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ClickablePreferenceRow(
                            icon = Icons.Default.Public,
                            title = stringResource(R.string.settings_region),
                            subtitle = regionSubtitle,
                            onClick = { showRegionPicker = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SwitchPreferenceRow(
                            icon = Icons.Default.Visibility,
                            title = stringResource(R.string.settings_include_adult),
                            subtitle = stringResource(R.string.settings_include_adult_subtitle),
                            checked = settings.includeAdult,
                            onCheckedChange = onIncludeAdultChange
                        )
                    }
                }
            }

            // --- 3. Storage ---
            item {
                SectionHeader(stringResource(R.string.settings_section_storage))
                Spacer(modifier = Modifier.height(8.dp))
                val clearedMessage = stringResource(R.string.settings_cache_cleared)
                Card(modifier = Modifier.fillMaxWidth()) {
                    ClickablePreferenceRow(
                        icon = Icons.Default.DeleteSweep,
                        title = stringResource(R.string.settings_clear_cache),
                        subtitle = cacheStatusMessage ?: stringResource(R.string.settings_clear_cache_subtitle),
                        onClick = {
                            coroutineScope.launch {
                                val imageLoader = SingletonImageLoader.get(context)
                                imageLoader.memoryCache?.clear()
                                withContext(Dispatchers.IO) {
                                    imageLoader.diskCache?.clear()
                                }
                                cacheStatusMessage = clearedMessage
                            }
                        }
                    )
                }
            }

            // --- 4. About & TMDB Licensing Attribution ---
            item {
                SectionHeader(stringResource(R.string.settings_section_about))
                Spacer(modifier = Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            CineDexBrandBadge(
                                iconSize = 28.dp,
                                fontSize = 22.sp,
                                horizontalPadding = 14.dp,
                                verticalPadding = 8.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.cinedex_about_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider()

                        // Official unmodified TMDB logo + mandatory disclaimer notice
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = DeepNavy
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_tmdb_logo),
                                    contentDescription = "The Movie Database (TMDB) logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .height(44.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Text(
                                text = stringResource(R.string.tmdb_attribution_notice),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider()

                        // Official JustWatch logo attribution for streaming watch providers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = DeepNavy
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_justwatch_logo),
                                    contentDescription = "JustWatch logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .height(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = stringResource(R.string.justwatch_attribution_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider()

                        // Concise compliance & developer status notes
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "• Non-commercial TMDB API tier • Max local cache retention: ${TmdbConfig.MAX_CACHE_AGE_DAYS} days.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val tokenStatus = when {
                                TmdbConfig.isUsingProxy -> "• API status: Connected via Cloudflare proxy."
                                TmdbConfig.hasApiTokenConfigured -> "• API status: Live TMDB Read Access Token active."
                                else -> "• API status: Offline sample mode (configure local.properties)."
                            }
                            Text(
                                text = tokenStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguagePicker) {
        val detectedLang = AppSettings.detectSystemTmdbLanguage(context)
        LocalePickerDialog(
            title = stringResource(R.string.settings_select_language),
            searchPlaceholder = stringResource(R.string.settings_search_languages),
            options = languageOptions.map { option ->
                if (option.code.isEmpty()) {
                    option.copy(label = "${stringResource(R.string.theme_system)} ($detectedLang)")
                } else {
                    option
                }
            },
            selectedCode = settings.languageOverride,
            isLoading = isLoadingOptions,
            onSelect = { code ->
                onLanguageChange(code)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showRegionPicker) {
        val detectedRegion = AppSettings.detectSystemRegionCode(context)
        LocalePickerDialog(
            title = stringResource(R.string.settings_select_region),
            searchPlaceholder = stringResource(R.string.settings_search_countries),
            options = regionOptions.map { option ->
                if (option.code.isEmpty()) {
                    option.copy(label = "${stringResource(R.string.theme_system)} ($detectedRegion)")
                } else {
                    option
                }
            },
            selectedCode = settings.regionOverride,
            isLoading = isLoadingOptions,
            onSelect = { code ->
                onRegionChange(code)
                showRegionPicker = false
            },
            onDismiss = { showRegionPicker = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ThemeOptionRow(
    label: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun ClickablePreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SwitchPreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun LocalePickerDialog(
    title: String,
    searchPlaceholder: String,
    options: List<LocaleOption>,
    selectedCode: String,
    isLoading: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredOptions = remember(options, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            options
        } else {
            options.filter { option ->
                val englishFallback = if (option.code.isNotBlank()) {
                    if (option.code.length == 2) {
                        Locale.Builder().setRegion(option.code).build().getDisplayCountry(Locale.ENGLISH)
                    } else {
                        Locale.forLanguageTag(option.code).getDisplayName(Locale.ENGLISH)
                    }
                } else {
                    "System Default"
                }
                option.label.contains(q, ignoreCase = true) ||
                    option.code.contains(q, ignoreCase = true) ||
                    englishFallback.contains(q, ignoreCase = true)
            }
        }
    }

    // Use a full Material 3 Dialog + Surface rather than AlertDialog so LazyColumn
    // receives clean height constraints and scrolls smoothly alongside the search bar.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.75f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()

                if (isLoading && options.size <= 15) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(filteredOptions, key = { it.code }) { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.RadioButton) { onSelect(option.code) }
                                    .padding(horizontal = 4.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = option.code == selectedCode,
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredOptions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    CineDexTheme {
        SettingsScreen(
            settings = AppSettings(),
            onThemeModeChange = {},
            onLanguageChange = {},
            onRegionChange = {},
            onIncludeAdultChange = {}
        )
    }
}
