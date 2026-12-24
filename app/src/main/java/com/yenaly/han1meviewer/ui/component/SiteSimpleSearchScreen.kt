package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import com.yenaly.han1meviewer.SiteType

/**
 * Search page shared by sites with a single query box and one result list.
 *
 * @param onSearch runs for every non-blank submitted query. Call `clear` when the query
 * was consumed (for example a pasted video link), so the prompt shows again on return.
 * @param results shown once a query has been submitted.
 */
@Composable
fun SiteSimpleSearchScreen(
    site: SiteType,
    initialQuery: String?,
    hint: String,
    prompt: String,
    onBack: () -> Unit,
    onSearch: (submitted: String, clear: () -> Unit) -> Unit,
    results: @Composable ColumnScope.() -> Unit,
) {
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted) {
        if (submitted.isNotBlank()) onSearch(submitted) { submitted = "" }
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = site,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = hint,
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (submitted.isBlank()) {
                SiteSearchPrompt(
                    prompt,
                    site = site,
                    query = query,
                    onPick = { query = it; submitted = it.trim() },
                )
            } else {
                results()
            }
        }
    }
}
