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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.PersonDetail
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import kotlinx.coroutines.CancellationException

private enum class CreditMediaFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    TV("TV Shows")
}

/**
 * Displays a person's complete filmography across Movies & TV Shows,
 * split into Cast (Acting) and Crew tabs with media-type filter chips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonCreditsScreen(
    personId: Int,
    repository: TmdbRepository,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit
) {
    var person by remember { mutableStateOf<PersonDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var mediaFilter by remember { mutableStateOf(CreditMediaFilter.ALL) }

    LaunchedEffect(personId, retryCounter) {
        isLoading = true
        errorMessage = null
        try {
            val loaded = repository.getPersonDetail(personId)
            person = loaded
            if (loaded == null) {
                errorMessage = "Person not found."
            } else {
                // Default to Crew tab for directors/writers/producers if they have crew credits
                val isPrimarilyCrew = !loaded.knownForDepartment.equals("Acting", ignoreCase = true)
                selectedTabIndex = if (isPrimarilyCrew && loaded.allCrewCredits.isNotEmpty()) 1 else 0
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to load filmography."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = person?.name ?: "All Credits",
                onHomeClick = onHomeClick,
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        val item = person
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

            errorMessage != null || item == null -> {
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
                val activeList = if (selectedTabIndex == 0) item.allCastCredits else item.allCrewCredits
                val filteredList = remember(activeList, mediaFilter) {
                    when (mediaFilter) {
                        CreditMediaFilter.ALL -> activeList
                        CreditMediaFilter.MOVIES -> activeList.filter { it.mediaType == MediaType.MOVIE }
                        CreditMediaFilter.TV -> activeList.filter { it.mediaType == MediaType.TV }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = { Text("Cast (${item.allCastCredits.size})") }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = { Text("Crew (${item.allCrewCredits.size})") }
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CreditMediaFilter.entries) { filter ->
                            FilterChip(
                                selected = mediaFilter == filter,
                                onClick = { mediaFilter = filter },
                                label = { Text(filter.label) }
                            )
                        }
                    }

                    if (filteredList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching credits.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                items = filteredList,
                                key = { idx, credit -> "$selectedTabIndex-$idx-${credit.mediaType.name}-${credit.id}" }
                            ) { _, credit ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onTitleClick(credit.id, credit.mediaType) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MediaThumbnail(
                                            imageUrl = credit.imageUrl,
                                            mediaType = credit.mediaType,
                                            contentDescription = credit.name,
                                            modifier = Modifier.size(width = 44.dp, height = 66.dp),
                                            shape = MaterialTheme.shapes.small
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = credit.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildList {
                                                credit.year?.let { add(it) } ?: add("TBA")
                                                add(credit.mediaType.label)
                                                add(credit.role)
                                                credit.episodeCount?.let { count ->
                                                    add("$count ${if (count == 1) "ep" else "eps"}")
                                                }
                                            }.joinToString(" • ")
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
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
}
