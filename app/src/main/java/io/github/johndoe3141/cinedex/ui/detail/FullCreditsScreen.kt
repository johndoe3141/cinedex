package io.github.johndoe3141.cinedex.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.johndoe3141.cinedex.model.CreditItem
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.TitleCredits
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import kotlinx.coroutines.CancellationException

/**
 * Displays the complete Cast and Crew for a Movie, TV Show, or individual TV Episode,
 * with Crew cleanly grouped by department (Directing, Writing, Production, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullCreditsScreen(
    creditsKey: Any,
    loadCredits: suspend () -> TitleCredits?,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onPersonClick: (Int) -> Unit
) {
    var credits by remember { mutableStateOf<TitleCredits?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(creditsKey, retryCounter) {
        isLoading = true
        errorMessage = null
        try {
            credits = loadCredits()
            if (credits == null) {
                errorMessage = "Credits not found."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to load cast & crew."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = credits?.title ?: "Cast & Crew",
                onHomeClick = onHomeClick,
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        val data = credits
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            errorMessage != null || data == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(errorMessage ?: "Credits unavailable.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { retryCounter++ }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = { Text("Cast (${data.cast.size})") }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = { Text("Crew (${data.crew.size})") }
                        )
                    }

                    if (selectedTabIndex == 0) {
                        if (data.cast.isEmpty()) {
                            EmptyCreditsState("No cast information available.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(
                                    items = data.cast,
                                    key = { index, item -> "cast-$index-${item.id}" }
                                ) { _, person ->
                                    FullCreditPersonRow(
                                        credit = person,
                                        onClick = { onPersonClick(person.id) }
                                    )
                                }
                            }
                        }
                    } else {
                        if (data.crew.isEmpty()) {
                            EmptyCreditsState("No crew information available.")
                        } else {
                            val groupedCrew = remember(data.crew) {
                                data.crew.groupBy { it.department?.ifBlank { "Crew" } ?: "Crew" }
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                groupedCrew.forEach { (department, members) ->
                                    item(key = "dept-$department") {
                                        Text(
                                            text = "$department (${members.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                        )
                                    }
                                    itemsIndexed(
                                        items = members,
                                        key = { index, item -> "crew-$department-$index-${item.id}" }
                                    ) { _, person ->
                                        FullCreditPersonRow(
                                            credit = person,
                                            onClick = { onPersonClick(person.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullCreditPersonRow(
    credit: CreditItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaThumbnail(
                imageUrl = credit.imageUrl,
                mediaType = MediaType.PERSON,
                contentDescription = credit.name,
                modifier = Modifier.size(48.dp),
                shape = CircleShape
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = credit.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val roleLine = buildString {
                    append(credit.role)
                    credit.episodeCount?.let { count ->
                        append(" • ")
                        append("$count ${if (count == 1) "episode" else "episodes"}")
                    }
                }
                Text(
                    text = roleLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyCreditsState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
