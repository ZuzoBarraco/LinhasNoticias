package pt.linhasdeelvas.noticias

data class Article(
    val id: Int,
    val title: String,
    val excerpt: String,
    val url: String,
    val date: String,
    val imageUrl: String
)
