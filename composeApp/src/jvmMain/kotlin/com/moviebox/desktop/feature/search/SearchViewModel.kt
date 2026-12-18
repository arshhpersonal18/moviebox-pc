package com.moviebox.desktop.feature.search

import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.data.CatalogRepository
import com.moviebox.desktop.data.HistoryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel(
    private val catalog: CatalogRepository,
    private val history: HistoryRepository
) : MviViewModel<SearchState, SearchIntent, SearchEffect>(SearchState()) {

    private var searchJob: Job? = null

    init {
        scope.launch {
            history.recentSearches.collect { queries ->
                setState { copy(recentSearches = queries) }
            }
        }
        scope.launch {
            history.refreshHistory()
            val res = catalog.trending("all")
            if (res is NetworkResult.Success) {
                setState { copy(trending = res.data.items.take(12)) }
            }
        }
    }

    override fun onIntent(intent: SearchIntent) {
        when (intent) {
            is SearchIntent.QueryChanged -> {
                setState { copy(query = intent.query, error = null) }
                scheduleSearch(debounceMs = 350L)
            }
            is SearchIntent.SelectFilter -> {
                setState { copy(filter = intent.filter) }
                if (state.value.query.trim().length >= 2) scheduleSearch(debounceMs = 0L)
            }
            SearchIntent.SubmitSearch -> {
                val first = state.value.results.firstOrNull()
                if (first != null) {
                    sendEffect(SearchEffect.NavigateToDetails(first))
                } else if (state.value.query.trim().length >= 2) {
                    scheduleSearch(debounceMs = 0L)
                }
            }
            SearchIntent.ClearQuery -> {
                searchJob?.cancel()
                setState { copy(query = "", results = emptyList(), isSearching = false, hasMore = false, error = null) }
            }
            SearchIntent.ClearHistory -> scope.launch {
                history.clearSearchHistory()
            }
            SearchIntent.LoadNextPage -> loadNextPage()
            is SearchIntent.OpenMedia -> sendEffect(SearchEffect.NavigateToDetails(intent.item))
        }
    }

    private fun scheduleSearch(debounceMs: Long) {
        searchJob?.cancel()
        val q = state.value.query.trim()
        if (q.length < 2) {
            setState { copy(results = emptyList(), isSearching = false, hasMore = false, error = null) }
            return
        }
        searchJob = scope.launch {
            if (debounceMs > 0) delay(debounceMs)
            setState { copy(isSearching = true, error = null) }
            when (val res = catalog.search(q, state.value.filter.apiValue, page = 1)) {
                is NetworkResult.Success -> {
                    val items = res.data.items.filter { it.posterPath != null }
                    if (items.isNotEmpty()) history.addSearchQuery(q)
                    setState {
                        copy(
                            isSearching = false,
                            results = items,
                            page = res.data.page,
                            hasMore = res.data.hasMore
                        )
                    }
                }
                is NetworkResult.Failure -> setState {
                    copy(isSearching = false, error = res.error.userMessage())
                }
            }
        }
    }

    private fun loadNextPage() {
        val s = state.value
        val q = s.query.trim()
        if (q.length < 2 || s.isSearching || !s.hasMore) return
        scope.launch {
            setState { copy(isSearching = true) }
            when (val res = catalog.search(q, s.filter.apiValue, s.page + 1)) {
                is NetworkResult.Success -> {
                    val next = res.data.items.filter { it.posterPath != null }
                    setState {
                        copy(
                            isSearching = false,
                            results = (results + next).distinctBy { "${it.type}:${it.id}" },
                            page = res.data.page,
                            hasMore = res.data.hasMore
                        )
                    }
                }
                is NetworkResult.Failure -> setState {
                    copy(isSearching = false, error = res.error.userMessage())
                }
            }
        }
    }
}
