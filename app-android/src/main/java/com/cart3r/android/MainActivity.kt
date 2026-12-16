package com.cart3r.android

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cart3r.data.repository.DemoMediaRepository
import com.cart3r.domain.model.Media
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isTv = packageManager.hasSystemFeature("android.software.leanback")
        setContent { Cart3rApp(isTv = isTv) }
    }
}

@Composable
private fun Cart3rApp(isTv: Boolean) {
    val repository = remember { DemoMediaRepository() }
    var catalog by remember { mutableStateOf<List<Media>>(emptyList()) }
    var selected by remember { mutableStateOf("Início") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { catalog = repository.getFeatured() }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(if (isTv) 40.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 28.dp else 16.dp)
            ) {
                Text("CART3R", style = MaterialTheme.typography.headlineLarge)
                Text(if (isTv) "Experiência Android TV" else "Filmes e séries")
                androidx.compose.foundation.lazy.LazyRowCompat(
                    labels = listOf("Início", "Filmes", "Séries", "Minha lista"),
                    isTv = isTv,
                    selected = selected,
                    onSelect = { selected = it }
                )
                Text("Destaques", style = MaterialTheme.typography.titleLarge)
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(catalog) { media ->
                        Surface(
                            tonalElevation = 2.dp,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.focusable()
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(media.title, style = MaterialTheme.typography.titleMedium)
                                Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}")
                                Text(media.synopsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.lazy.LazyRowCompat(
    labels: List<String>,
    isTv: Boolean,
    selected: String,
    onSelect: (String) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(labels) { label ->
            Button(onClick = { onSelect(label) }) { Text(label) }
        }
    }
}
