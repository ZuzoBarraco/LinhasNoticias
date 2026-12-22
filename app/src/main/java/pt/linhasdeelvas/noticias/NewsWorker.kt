package pt.linhasdeelvas.noticias

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.json.JSONArray

class NewsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val articles = NewsRepository.fetchLatest()
            if (articles.isEmpty()) return Result.retry()

            val prefs = applicationContext.getSharedPreferences("news_state", Context.MODE_PRIVATE)
            val stored = prefs.getString("known_ids", null)
            val known = stored?.split(",")?.filter { it.isNotBlank() }?.toSet()

            // Primeira execução: regista as notícias existentes sem enviar notificações antigas.
            if (known == null) {
                prefs.edit().putString("known_ids", articles.joinToString(",") { it.id.toString() }).apply()
                return Result.success()
            }

            val newArticles = articles.filter { it.id.toString() !in known }
            if (newArticles.isNotEmpty()) {
                createChannel()
                newArticles.take(4).forEachIndexed { index, article ->
                    val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle("Nova notícia – Linhas de Elvas")
                        .setContentText(article.title)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(article.title))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .build()
                    try {
                        NotificationManagerCompat.from(applicationContext)
                            .notify(article.id, notification)
                    } catch (_: SecurityException) { }
                }
            }

            val updated = (articles.map { it.id.toString() } + known).distinct().take(100)
            prefs.edit().putString("known_ids", updated.joinToString(",")).apply()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Novas notícias", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    companion object { const val CHANNEL_ID = "linhas_novas_noticias" }
}
