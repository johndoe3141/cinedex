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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.CollectionDetail
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import kotlinx.coroutines.CancellationException
import java.util.Locale

/**
 * Displays a TMDB Movie Collection / Franchise with all films in chronological release order.
 */
@Composable
fun CollectionDetailScreen(
    collectionId: Int,
    repository: TmdbRepository,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit
) {
    var detail by remember { mutableStateOf<CollectionDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(collectionId, retryCounter) {
        isLoading = true
        errorMessage = null
        try {
            detail = repository.getCollectionDetail(collectionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Couldn't load collection."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = detail?.name ?: stringResource(R.string.collection_screen_title),
                onBackClick = onBackClick,
                onHomeClick = onHomeClick
            )
        }
    ) { innerPadding ->
        val item = detail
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
                        text = errorMessage ?: "Collection unavailable.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { retryCounter++ }) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!item.backdropUrl.isNullOrBlank()) {
                        item {
                            AsyncImage(
                                model = item.backdropUrl,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }
                    }

                    item {
                        Column {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            if (item.overview.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.collection_movies_header, item.parts.size),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    itemsIndexed(
                        items = item.parts,
                        key = { idx, movie -> "col-part-$idx-${movie.id}" }
                    ) { _, movie ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTitleClick(movie.id, MediaType.MOVIE) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MediaThumbnail(
                                    imageUrl = movie.imageUrl,
                                    mediaType = MediaType.MOVIE,
                                    contentDescription = movie.title,
                                    modifier = Modifier.size(width = 56.dp, height = 84.dp),
                                    shape = MaterialTheme.shapes.small
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = movie.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = movie.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (movie.rating != null) {
                                            Text(
                                                text = " • ",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = String.format(Locale.US, "%.1f", movie.rating),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    if (movie.overview.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = movie.overview,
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
