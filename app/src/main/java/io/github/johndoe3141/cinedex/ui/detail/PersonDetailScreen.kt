package io.github.johndoe3141.cinedex.ui.detail

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.CreditItem
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.PersonDetail
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import kotlinx.coroutines.CancellationException

private const val BIO_COLLAPSED_LINES = 4

@Composable
fun PersonDetailScreen(
    personId: Int,
    repository: TmdbRepository,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit,
    onAllCreditsClick: () -> Unit
) {
    var person by remember { mutableStateOf<PersonDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    var isBioExpanded by remember(personId) { mutableStateOf(false) }
    var bioCanExpand by remember(personId) { mutableStateOf(false) }

    LaunchedEffect(personId, retryCounter) {
        isLoading = true
        errorMessage = null
        try {
            person = repository.getPersonDetail(personId)
            if (person == null) {
                errorMessage = "Person not found."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to load person details."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = person?.name ?: "Person",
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
                    Text(
                        text = errorMessage ?: "Person unavailable.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { retryCounter++ }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                val totalCreditsCount = item.allCastCredits.size + item.allCrewCredits.size

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Profile header
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MediaThumbnail(
                                imageUrl = item.profileUrl,
                                mediaType = MediaType.PERSON,
                                contentDescription = item.name,
                                modifier = Modifier.size(96.dp),
                                shape = CircleShape
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = stringResource(R.string.label_known_for, item.knownForDepartment),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.label_born, item.birthday),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!item.deathday.isNullOrBlank()) {
                                    Text(
                                        text = stringResource(R.string.label_died, item.deathday),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.placeOfBirth,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Collapsible biography with "See more..." / "See less"
                    item {
                        Column(modifier = Modifier.animateContentSize()) {
                            Text(stringResource(R.string.section_biography), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.biography,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = if (isBioExpanded) Int.MAX_VALUE else BIO_COLLAPSED_LINES,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { textLayoutResult ->
                                    if (!isBioExpanded && textLayoutResult.hasVisualOverflow) {
                                        bioCanExpand = true
                                    }
                                }
                            )
                            if (bioCanExpand || isBioExpanded) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isBioExpanded) {
                                        stringResource(R.string.action_see_less)
                                    } else {
                                        stringResource(R.string.action_see_more)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable { isBioExpanded = !isBioExpanded }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Horizontal scrollable "Known For" poster carousel
                    if (item.knownForCredits.isNotEmpty()) {
                        item {
                            Column {
                                Text(stringResource(R.string.section_known_for), style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(
                                        items = item.knownForCredits,
                                        key = { idx, credit -> "known-$idx-${credit.mediaType.name}-${credit.id}" }
                                    ) { _, credit ->
                                        KnownForPosterCard(
                                            credit = credit,
                                            onClick = { onTitleClick(credit.id, credit.mediaType) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Button to open full filmography screen
                    if (totalCreditsCount > 0) {
                        item {
                            OutlinedButton(
                                onClick = onAllCreditsClick,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.action_see_all_credits, totalCreditsCount))
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KnownForPosterCard(
    credit: CreditItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(124.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            MediaThumbnail(
                imageUrl = credit.imageUrl,
                mediaType = credit.mediaType,
                contentDescription = credit.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                shape = MaterialTheme.shapes.small
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = credit.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = buildList {
                    credit.year?.let { add(it) }
                    add(credit.role)
                }.joinToString(" • ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
