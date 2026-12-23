package io.github.wetwicky.gardeno

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.DataSource
import io.github.wetwicky.gardeno.core.FrenchDate
import io.github.wetwicky.gardeno.core.SourceDates

/**
 * US-APP-27, ADR 0002 (rev. 2026-12-13): the credits of the bundled data, from Fouine's accepted text. The dates are
 * those of the files the app carries ([sources]), so a regenerated file changes its credit without a code change.
 */
@Composable
fun AboutScreen(sources: List<SourceDates>, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.testTag("screen:a-propos").padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleLarge) }
        items(sources.sortedBy { it.source }, key = { it.source }) { dates ->
            val consulted = FrenchDate.format(dates.consulted)
            val updated = dates.updated?.let(FrenchDate::format)
            val (tag, text) = when (dates.source) {
                DataSource.ECCC_NORMALS -> "eccc-normals" to stringResource(R.string.about_eccc, consulted)
                DataSource.AAFC_FROST_GRID -> "aafc-frost-grid" to stringResource(R.string.about_aafc, consulted)
                DataSource.CTQ_TOPONYMES -> "ctq-toponymes" to stringResource(R.string.about_ctq, updated!!, consulted)
                DataSource.MAMH_MUNICIPALITES -> "mamh-municipalites" to stringResource(R.string.about_mamh, updated!!, consulted)
            }
            Text(withLinks(text), modifier = Modifier.testTag("credit:$tag"))
        }
        item { Text(stringResource(R.string.about_disclaimer), modifier = Modifier.testTag("about:disclaimer")) }
    }
}

private val URL = Regex("""https://[^\s)\]]+""")

private fun withLinks(text: String): AnnotatedString = buildAnnotatedString {
    var from = 0
    for (url in URL.findAll(text)) {
        append(text.substring(from, url.range.first))
        withLink(LinkAnnotation.Url(url.value)) { append(url.value) }
        from = url.range.last + 1
    }
    append(text.substring(from))
}
