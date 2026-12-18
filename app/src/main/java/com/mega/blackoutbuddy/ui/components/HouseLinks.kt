package com.mega.blackoutbuddy.ui.components

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.map.HouseSheet

private val LocalHouse = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Each screen retains its own viewer when navigating through a household. */
@Composable
fun HouseLinks(state: UiState, residentId: String? = null, onOpenMatch: (String) -> Unit, content: @Composable () -> Unit) {
    var id by rememberSaveable(residentId) { mutableStateOf<String?>(null) }
    CompositionLocalProvider(LocalHouse provides { id = it }) {
        content()
        state.ds.householdById[id]?.let { house ->
            HouseSheet(state, house, residentId, onDismiss = { id = null }) { need ->
                id = null
                onOpenMatch(need)
            }
        }
    }
}

@Composable
fun linkedNames(text: String, vararg people: Household?): AnnotatedString {
    val open = LocalHouse.current
    return buildAnnotatedString {
        append(text)
        var start = 0
        for (person in people.filterNotNull()) {
            val name = firstName(person, "")
            if (name.isBlank()) continue
            val index = text.indexOf(name, start)
            if (index < 0) continue
            start = index + name.length
            val style = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.Underline))
            addLink(LinkAnnotation.Clickable(person.householdId, style) { open(person.householdId) }, index, start)
        }
    }
}
