package com.cart3r.desktop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.cart3r.data.repository.DemoMediaRepository
import kotlinx.coroutines.runBlocking

fun main() = application {
    val catalog = runBlocking { DemoMediaRepository().getFeatured() }
    Window(onCloseRequest = ::exitApplication, title = "CART3R Desktop") {
        MaterialTheme {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(32.dp)) {
                    Text("CART3R", style = MaterialTheme.typography.headlineLarge)
                    Text("Filmes e séries • Desktop")
                    Spacer(Modifier.height(24.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(catalog) { media ->
                            Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.large) {
                                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text(media.title, style = MaterialTheme.typography.titleLarge)
                                    Text("${media.type} • ${media.releaseYear}")
                                    Text(media.synopsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
