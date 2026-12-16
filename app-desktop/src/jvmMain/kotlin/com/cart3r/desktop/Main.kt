package com.cart3r.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.cart3r.data.repository.DemoMediaRepository
import com.cart3r.domain.model.Media
import com.cart3r.domain.model.MediaType
import kotlinx.coroutines.runBlocking

fun main() = application {
    val repository = remember { DemoMediaRepository() }
    var catalog by remember { mutableStateOf<List<Media>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("Início") }
    var selected by remember { mutableStateOf<Media?>(null) }

    Window(onCloseRequest = ::exitApplication, title = "CART3R Desktop") {
        LaunchedEffect(Unit) { catalog = repository.getFeatured() }
        val visible = catalog.filter { media ->
            val textMatches = query.isBlank() || media.title.contains(query.trim(), ignoreCase = true)
            val tabMatches = when (activeTab) {
                "Filmes" -> media.type == MediaType.MOVIE
                "Séries" -> media.type == MediaType.SERIES
                "Minha lista" -> false
                else -> true
            }
            textMatches && tabMatches
        }

        MaterialTheme {
            Surface(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.width(220.dp).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("CART3R", style = MaterialTheme.typography.headlineMedium)
                        listOf("Início", "Filmes", "Séries", "Minha lista").forEach { tab ->
                            Button(onClick = { activeTab = tab }, modifier = Modifier.fillMaxWidth()) {
                                Text(tab)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f).padding(28.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text("Filmes e séries", style = MaterialTheme.typography.headlineLarge)
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Buscar no catálogo") }
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(visible, key = { it.id.value }) { media ->
                                Card(
                                    onClick = { selected = media },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                        Text(media.title, style = MaterialTheme.typography.titleLarge)
                                        Text("${media.type} • ${media.releaseYear ?: "Ano não informado"}")
                                        Text(media.synopsis)
                                    }
                                }
                            }
                        }
                    }
                    selected?.let { media ->
                        Column(
                            modifier = Modifier.width(300.dp).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Detalhes", style = MaterialTheme.typography.titleLarge)
                            Text(media.title, style = MaterialTheme.typography.headlineSmall)
                            Text(media.synopsis)
                            Text("Reprodução ainda não conectada.")
                            Button(onClick = { selected = null }) { Text("Fechar") }
                        }
                    }
                }
            }
        }
    }
}
