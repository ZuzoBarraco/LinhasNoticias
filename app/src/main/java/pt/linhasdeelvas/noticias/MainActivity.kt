package pt.linhasdeelvas.noticias

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private val Forest = Color(0xFF00543F)
private val Ink = Color(0xFF202522)

class MainActivity : ComponentActivity() {
    private val requestNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scheduleNewsChecks()
        if (Build.VERSION.SDK_INT >= 33) requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Forest, onBackground = Ink)) {
                NewsScreen(
                    onOpen = { url -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                    onRefresh = { loadNews() }
                )
            }
        }
        loadNews()
    }

    private fun scheduleNewsChecks() {
        val request = PeriodicWorkRequestBuilder<NewsWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "linhas_news_check", ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    private fun loadNews() {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { NewsRepository.fetchLatest() }.getOrNull() }
            if (result != null) NewsUiState.articles = result
            NewsUiState.loading = false
        }
    }
}

private object NewsUiState {
    var articles by mutableStateOf<List<Article>>(emptyList())
    var loading by mutableStateOf(true)
    val favourites = mutableStateListOf<Int>()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewsScreen(onOpen: (String) -> Unit, onRefresh: () -> Unit) {
    var showFavourites by remember { mutableStateOf(false) }
    val articles = if (showFavourites) NewsUiState.articles.filter { it.id in NewsUiState.favourites } else NewsUiState.articles

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Image(
                        painter = painterResource(id = R.drawable.linhas_logo),
                        contentDescription = "Linhas de Elvas",
                        modifier = Modifier.height(42.dp).width(145.dp)
                    )
                },
                actions = {
                    TextButton(onClick = { showFavourites = !showFavourites }) {
                        Text(if (showFavourites) "Todas" else "Favoritas")
                    }
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Actualizar") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (NewsUiState.loading && NewsUiState.articles.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Forest)
                }
            } else if (articles.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(if (showFavourites) "Ainda não guardou notícias favoritas." else "Não foi possível carregar notícias. Tente novamente.")
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(articles, key = { it.id }) { article ->
                        NewsCard(article, onOpen)
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsCard(article: Article, onOpen: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen(article.url) },
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            if (article.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = article.imageUrl, contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Row(Modifier.fillMaxWidth().padding(start = 15.dp, top = 13.dp, end = 8.dp), verticalAlignment = Alignment.Top) {
                Text(article.title, modifier = Modifier.weight(1f), fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                IconButton(onClick = {
                    if (article.id in NewsUiState.favourites) NewsUiState.favourites.remove(article.id)
                    else NewsUiState.favourites.add(article.id)
                }) {
                    Icon(
                        if (article.id in NewsUiState.favourites) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Guardar como favorita", tint = Forest
                    )
                }
            }
            if (article.excerpt.isNotBlank()) {
                Text(article.excerpt, modifier = Modifier.padding(horizontal = 15.dp), fontSize = 14.sp, lineHeight = 19.sp, color = Color.DarkGray, maxLines = 3)
            }
            Text(article.date.take(10), modifier = Modifier.padding(start = 15.dp, top = 10.dp, bottom = 14.dp), fontSize = 12.sp, color = Color.Gray)
        }
    }
}
