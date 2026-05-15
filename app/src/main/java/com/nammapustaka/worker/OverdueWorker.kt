package com.nammapustaka.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nammapustaka.NammaPustakaApp
import com.nammapustaka.utils.NotificationHelper
import java.util.concurrent.TimeUnit

class OverdueWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as NammaPustakaApp).repository
        val notificationHelper = NotificationHelper(applicationContext)
        val activeTransactions = repository.getActiveTransactionsSync()
        val now = System.currentTimeMillis()

        activeTransactions.forEach { tx ->
            val diff = tx.dueDate - now
            val daysDiff = TimeUnit.MILLISECONDS.toDays(diff).toInt()

            when {
                diff < 0 -> {
                    // Overdue
                    val daysOverdue = TimeUnit.MILLISECONDS.toDays(-diff).toInt()
                    notificationHelper.showOverdueNotification(tx.bookTitle, daysOverdue)
                }
                daysDiff == 1 -> {
                    // Due tomorrow
                    notificationHelper.showDueReminderNotification(tx.bookTitle, 1)
                }
                daysDiff == 0 && diff > 0 -> {
                    // Due today
                    notificationHelper.showOverdueNotification(tx.bookTitle, 0)
                }
            }
        }

        return Result.success()
    }
}
