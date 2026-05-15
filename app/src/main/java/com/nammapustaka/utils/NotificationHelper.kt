package com.nammapustaka.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nammapustaka.MainActivity
import com.nammapustaka.R

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_BORROW_ID = "borrow_return_channel"
        private const val CHANNEL_BORROW_NAME = "Borrow & Return Updates"
        private const val CHANNEL_REMINDER_ID = "reminder_channel"
        private const val CHANNEL_REMINDER_NAME = "Due Date Reminders"
        
        private const val BORROW_NOTIFICATION_ID = 101
        private const val RETURN_NOTIFICATION_ID = 102
        private const val REMINDER_NOTIFICATION_ID = 103
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val borrowChannel = NotificationChannel(
                CHANNEL_BORROW_ID,
                CHANNEL_BORROW_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for book borrow and return events"
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDER_ID,
                CHANNEL_REMINDER_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for book due dates and overdue status"
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(borrowChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }

    fun showBorrowNotification(bookTitle: String) {
        showNotification(
            BORROW_NOTIFICATION_ID + bookTitle.hashCode(),
            CHANNEL_BORROW_ID,
            "Book Borrowed",
            "You have successfully borrowed '$bookTitle'."
        )
    }

    fun showReturnNotification(bookTitle: String, pages: Int) {
        showNotification(
            RETURN_NOTIFICATION_ID + bookTitle.hashCode(),
            CHANNEL_BORROW_ID,
            "Book Returned",
            "'$bookTitle' returned! Recorded $pages pages read."
        )
    }

    fun showOverdueNotification(bookTitle: String, daysOverdue: Int) {
        val message = if (daysOverdue > 0) {
            "'$bookTitle' is $daysOverdue days overdue! Please return it soon."
        } else {
            "'$bookTitle' is due today! Please return it to the library."
        }
        
        showNotification(
            REMINDER_NOTIFICATION_ID + bookTitle.hashCode(),
            CHANNEL_REMINDER_ID,
            "Overdue Warning",
            message
        )
    }

    fun showDueReminderNotification(bookTitle: String, daysRemaining: Int) {
        showNotification(
            REMINDER_NOTIFICATION_ID + bookTitle.hashCode(),
            CHANNEL_REMINDER_ID,
            "Return Reminder",
            "'$bookTitle' is due in $daysRemaining days."
        )
    }

    private fun showNotification(id: Int, channelId: String, title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(id, builder.build())
            } catch (e: SecurityException) {
                // Permission not granted on Android 13+
            }
        }
    }
}
