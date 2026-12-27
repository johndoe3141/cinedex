package io.github.johndoe3141.cinedex.ui.lists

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.model.UserListDetail
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Displays all Movies & TV Shows inside a custom TMDB v4 list,
 * with controls to edit/delete the list and remove individual titles.
 */
@Composable
fun ListDetailScreen(
    listId: Int,
    repository: TmdbRepository,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit,
    onListDeleted: () -> Unit
) {
    var listDetail by remember { mutableStateOf<UserListDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadCounter by remember { mutableIntStateOf(0) }

    var showEditDialog by remember { mutableStateOf(false) }
    var isSavingEdit by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    var removingItemKey by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(listId, reloadCounter) {
        isLoading = true
        errorMessage = null
        try {
            listDetail = repository.getListDetail(listId)
            if (listDetail == null) {
                errorMessage = "List not found."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to load list."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = listDetail?.name ?: "List",
                onHomeClick = onHomeClick,
                onBackClick = onBackClick
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val detail = listDetail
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

            errorMessage != null || detail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(errorMessage ?: "List unavailable.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { reloadCounter++ }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header card with list info + Edit / Delete controls
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = detail.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (detail.isPublic) {
                                            Icons.Default.Public
                                        } else {
                                            Icons.Default.Lock
                                        },
                                        contentDescription = if (detail.isPublic) "Public" else "Private",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                val visibilityLabel = if (detail.isPublic) "Public" else "Private"
                                val countLabel = "${detail.totalItems} ${if (detail.totalItems == 1) "item" else "items"}"
                                Text(
                                    text = "$visibilityLabel • $countLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (detail.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = detail.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            editError = null
                                            showEditDialog = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit")
                                    }

                                    OutlinedButton(
                                        onClick = { showDeleteConfirm = true },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }

                    if (detail.items.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "This list is empty",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Search for any movie or TV show and tap \"Add to TMDB List\" on its detail page to add it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = detail.items,
                            key = { idx, item -> "listitem-$idx-${item.mediaType.name}-${item.id}" }
                        ) { _, item ->
                            val itemKey = "${item.mediaType.name}-${item.id}"
                            ListTitleRow(
                                item = item,
                                isRemoving = removingItemKey == itemKey,
                                onClick = { onTitleClick(item.id, item.mediaType) },
                                onRemoveClick = {
                                    coroutineScope.launch {
                                        removingItemKey = itemKey
                                        try {
                                            repository.removeItemFromList(listId, item.id, item.mediaType)
                                            // Update UI immediately without waiting for a full screen reload
                                            val updatedItems = detail.items.filterNot {
                                                it.id == item.id && it.mediaType == item.mediaType
                                            }
                                            listDetail = detail.copy(
                                                items = updatedItems,
                                                totalItems = (detail.totalItems - 1).coerceAtLeast(0)
                                            )
                                            snackbarHostState.showSnackbar("Removed \"${item.title}\"")
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(
                                                e.localizedMessage ?: "Couldn't remove item."
                                            )
                                        } finally {
                                            removingItemKey = null
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Edit list dialog
    val currentDetail = listDetail
    if (showEditDialog && currentDetail != null) {
        ListEditorDialog(
            dialogTitle = "Edit List",
            confirmLabel = "Save",
            initialName = currentDetail.name,
            initialDescription = currentDetail.description,
            initialIsPublic = currentDetail.isPublic,
            isSubmitting = isSavingEdit,
            errorMessage = editError,
            onDismiss = { showEditDialog = false },
            onConfirm = { newName, newDesc, newPublic ->
                coroutineScope.launch {
                    isSavingEdit = true
                    editError = null
                    try {
                        repository.updateList(listId, newName, newDesc, newPublic)
                        listDetail = currentDetail.copy(
                            name = newName,
                            description = newDesc,
                            isPublic = newPublic
                        )
                        showEditDialog = false
                        snackbarHostState.showSnackbar("List updated")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        editError = e.localizedMessage ?: "Couldn't update list."
                    } finally {
                        isSavingEdit = false
                    }
                }
            }
        )
    }

    // Delete list confirmation dialog
    if (showDeleteConfirm && currentDetail != null) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteConfirm = false },
            title = { Text("Delete \"${currentDetail.name}\"?") },
            text = {
                Text("This permanently deletes the list from your TMDB account and cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            isDeleting = true
                            try {
                                repository.deleteList(listId)
                                showDeleteConfirm = false
                                onListDeleted()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                showDeleteConfirm = false
                                snackbarHostState.showSnackbar(
                                    e.localizedMessage ?: "Couldn't delete list."
                                )
                            } finally {
                                isDeleting = false
                            }
                        }
                    },
                    enabled = !isDeleting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ListTitleRow(
    item: SearchResultItem,
    isRemoving: Boolean,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit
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
                imageUrl = item.imageUrl,
                mediaType = item.mediaType,
                contentDescription = item.title,
                modifier = Modifier.size(width = 50.dp, height = 75.dp),
                shape = MaterialTheme.shapes.small
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.rating != null) {
                        Text(
                            text = " • ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            IconButton(
                onClick = onRemoveClick,
                enabled = !isRemoving
            ) {
                if (isRemoving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove from list",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
