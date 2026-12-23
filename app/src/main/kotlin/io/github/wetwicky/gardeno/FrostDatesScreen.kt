package io.github.wetwicky.gardeno

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.FrenchDate
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.FrostSuggestion
import io.github.wetwicky.gardeno.core.Place
import io.github.wetwicky.gardeno.core.ProvenanceLabel
import java.time.MonthDay
import java.util.Locale

/**
 * US-APP-03: the frost dates in use, a station or grid suggestion from my location or a place (source, statistic and
 * period per date), and typed dates, which always win. No hardiness zone anywhere.
 */
@Composable
fun FrostDatesScreen(
    state: GardenUiState,
    onUseMyLocation: () -> Unit,
    onPlaceQuery: (String) -> Unit,
    onPlaceChosen: (Place) -> Unit,
    onAcceptSuggestion: () -> Unit,
    onAcceptStationAlternative: () -> Unit,
    onTypedDates: (MonthDay, MonthDay) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var typedLast by rememberSaveable { mutableStateOf("") }
    var typedFirst by rememberSaveable { mutableStateOf("") }
    var typedError by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.testTag("screen:dates-de-gel"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Title(stringResource(R.string.frost_used_title)) }
        item { Line("frost:used-last", stringResource(R.string.frost_last, used(state.lastFrost))) }
        item { Line("frost:used-first", stringResource(R.string.frost_first, used(state.firstFrost))) }

        item { Title(stringResource(R.string.frost_suggest_title)) }
        if (!state.hasFrostData) {
            item { Line("frost:no-data", stringResource(R.string.frost_no_data)) }
        } else {
            item {
                Button(
                    onClick = onUseMyLocation,
                    modifier = Modifier.padding(horizontal = 16.dp).testTag("action:use-location"),
                ) { Text(stringResource(R.string.frost_use_location)) }
            }
            if (state.locationUnavailable) {
                item { Line("frost:location-unavailable", stringResource(R.string.frost_location_unavailable)) }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; onPlaceQuery(it) },
                    label = { Text(stringResource(R.string.frost_place_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("field:place-search"),
                )
            }
            items(state.places, key = { "place:${it.id}" }) { place ->
                Text(
                    text = place.label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { query = place.name; onPlaceChosen(place) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("place:${place.id}"),
                )
            }
            val suggestion = state.suggestion
            if (suggestion != null) {
                item {
                    FrostSuggestionCard(suggestion, onAcceptSuggestion, onAcceptStationAlternative)
                }
            }
        }

        item { Title(stringResource(R.string.frost_typed_title)) }
        item {
            OutlinedTextField(
                value = typedLast,
                onValueChange = { typedLast = it },
                label = { Text(stringResource(R.string.frost_typed_last)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("field:last-frost"),
            )
        }
        item {
            OutlinedTextField(
                value = typedFirst,
                onValueChange = { typedFirst = it },
                label = { Text(stringResource(R.string.frost_typed_first)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("field:first-frost"),
            )
        }
        if (typedError) {
            item { Line("frost:typed-error", stringResource(R.string.frost_typed_error)) }
        }
        item {
            Button(
                onClick = {
                    val last = FrenchDate.parse(typedLast)
                    val first = FrenchDate.parse(typedFirst)
                    typedError = last == null || first == null
                    if (last != null && first != null) onTypedDates(last, first)
                },
                modifier = Modifier.padding(16.dp).testTag("action:use-typed-dates"),
            ) { Text(stringResource(R.string.frost_typed_use)) }
        }
    }
}

@Composable
private fun FrostSuggestionCard(
    suggestion: FrostSuggestion,
    onAcceptSuggestion: () -> Unit,
    onAcceptStationAlternative: () -> Unit,
) {
    val heading = when (suggestion) {
        is FrostSuggestion.Station -> stringResource(
            R.string.frost_suggestion_station,
            suggestion.lastFrost.provenance.stationName,
        )
        is FrostSuggestion.Grid -> stringResource(
            R.string.frost_suggestion_grid,
            suggestion.lastFrost.provenance.resolutionKm.toInt(),
        )
    }
    val distanceKm = when (suggestion) {
        is FrostSuggestion.Station -> suggestion.distanceKm
        is FrostSuggestion.Grid -> suggestion.stationDistanceKm
    }
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            heading,
            modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp)
                .testTag(if (suggestion is FrostSuggestion.Grid) "frost:suggestion-grid" else "frost:suggestion-station"),
        )
        if (distanceKm != null) {
            Text(
                stringResource(R.string.frost_suggestion_distance, String.format(Locale.FRANCE, "%.1f", distanceKm)),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("frost:suggestion-distance"),
            )
        }
        Text(
            stringResource(
                if (suggestion is FrostSuggestion.Grid) R.string.frost_grid_uncertainty_unavailable
                else R.string.frost_uncertainty_unavailable,
            ),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("frost:uncertainty-unavailable"),
        )
        Text(
            stringResource(R.string.frost_last, withLabel(suggestion.lastFrost)),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("frost:suggestion-last"),
        )
        Text(
            stringResource(R.string.frost_first, withLabel(suggestion.firstFrost)),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("frost:suggestion-first"),
        )
        Button(
            onClick = onAcceptSuggestion,
            modifier = Modifier.padding(16.dp).testTag("action:accept-suggestion"),
        ) { Text(stringResource(R.string.frost_accept)) }
        val stationAlternative = (suggestion as? FrostSuggestion.Grid)?.stationAlternative
        if (stationAlternative != null) {
            Button(
                onClick = onAcceptStationAlternative,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .testTag("action:accept-station-alternative"),
            ) {
                Text(
                    stringResource(
                        R.string.frost_station_alternative,
                        stationAlternative.lastFrost.provenance.stationName,
                        String.format(Locale.FRANCE, "%.1f", stationAlternative.distanceKm),
                    ),
                )
            }
        }
    }
}

@Composable
private fun used(date: FrostDate?): String = when (date) {
    null -> stringResource(R.string.frost_none)
    is FrostDate.Manual -> "${FrenchDate.format(date.date)} — ${stringResource(R.string.frost_typed)}"
    is FrostDate.FromStation -> "${withLabel(date)}, ${stringResource(R.string.frost_from_station, date.provenance.stationName)}"
    is FrostDate.FromGrid -> "${withLabel(date)}, grille AAFC ${date.provenance.resolutionKm.toInt()} km"
}

private fun withLabel(date: FrostDate.Suggested) = "${FrenchDate.format(date.date)} — ${ProvenanceLabel.of(date.provenance)}"

@Composable
private fun Title(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))

@Composable
private fun Line(tag: String, text: String) =
    Text(text, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag(tag))
