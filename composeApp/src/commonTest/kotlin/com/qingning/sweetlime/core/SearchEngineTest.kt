package com.qingning.sweetlime.core

import kotlin.test.Test
import kotlin.test.assertTrue

class SearchEngineTest {

    private val hua = "花"
    private val symbol = "符号"

    @Test
    fun emptyQueryGivesNothing() {
        assertTrue(SearchEngine.search("", "").isEmpty())
        assertTrue(SearchEngine.search("   ", "").isEmpty())
    }

    @Test
    fun findsStylesAndTheirCategories() {
        val hits = SearchEngine.search(hua, hua)
        assertTrue(hits.any { it is SearchHit.Style }, "should hit at least one style")
        assertTrue(
            hits.any { it is SearchHit.StyleCategory },
            "category names containing the keyword should give one entry each",
        )
        val style = hits.filterIsInstance<SearchHit.Style>().first()
        assertTrue(style.summary.isNotEmpty(), "style hits need a preview")
    }

    @Test
    fun singleHanziCarriesPinyin() {
        val hits = SearchEngine.search(hua, hua)
        assertTrue(hits.any { it is SearchHit.Hanzi })
    }

    @Test
    fun findsSymbolCategories() {
        val hits = SearchEngine.search(symbol, "")
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.any { it is SearchHit.SymbolCategory })
    }

    @Test
    fun digitPrefixedQueryStaysEmpty() {

        assertTrue(SearchEngine.search("1" + hua, "").isEmpty())
    }

    @Test
    fun findsToolById() {

        val hits = SearchEngine.search("\u6c47\u7387", "")
        assertTrue(hits.filterIsInstance<SearchHit.Tool>().any { it.id == "currency" })
    }

    @Test
    fun respectsLimit() {
        assertTrue(SearchEngine.search(symbol, "", limit = 5).size <= 5)
    }
    @Test
    fun scopedSearchLimitsAfterSelectingScope() {
        val styles = SearchEngine.searchStyles(hua, 1)
        assertTrue(styles.single() is SearchHit.Style || styles.single() is SearchHit.StyleCategory)
        assertTrue(SearchEngine.searchTools(hua, 1).single() is SearchHit.Hanzi)
        assertTrue(SearchEngine.searchTools(hua).none { it is SearchHit.Style || it is SearchHit.StyleCategory })
    }
    @Test
    fun largeFavoriteSearchFindsLastAndLimitsMatches() {
        val style = TransformRegistry.all.first()
        val keys = List(10000) { style.id + TransformItem.SEPARATOR + "sample-$it" }
        val last = SearchEngine.searchFavorites("sample-9999", keys, emptyList())
        assertTrue((last.single() as SearchHit.Favorite).input == "sample-9999")
        assertTrue(SearchEngine.searchFavorites("sample-", keys, emptyList()).size == 120)
        assertTrue(SearchEngine.searchFavorites("absent-query-98765", keys, emptyList()).isEmpty())
    }
    @Test
    fun cancelledSearchStopsScanning() {
        var scanned = 0
        kotlin.test.assertFailsWith<kotlin.coroutines.cancellation.CancellationException> {
            SearchEngine.searchFavorites("missing", List(10000) { it.toString() }, emptyList()) {
                if (++scanned == 10) throw kotlin.coroutines.cancellation.CancellationException("cancel")
            }
        }
        assertTrue(scanned == 10)
    }
}
