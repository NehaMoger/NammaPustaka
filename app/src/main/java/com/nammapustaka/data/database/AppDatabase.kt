package com.nammapustaka.data.database

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nammapustaka.data.model.Book
import com.nammapustaka.data.model.Review
import com.nammapustaka.data.model.Transaction
import com.nammapustaka.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Book::class, Transaction::class, Review::class, User::class], version = 13, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun transactionDao(): TransactionDao
    abstract fun reviewDao(): ReviewDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "namma_pustaka_db")
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch { seedData(database.bookDao()) }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private suspend fun seedData(dao: BookDao) {
            listOf(
                Book(title="Malgudi Days", author="R.K. Narayan", category="Story",
                    description="A beloved collection of short stories set in the fictional South Indian town of Malgudi.",
                    descriptionKannada="ಮಾಲ್ಗುಡಿ ದಿನಗಳು - ದಕ್ಷಿಣ ಭಾರತದ ಕಾಲ್ಪನಿಕ ಪಟ್ಟಣದಲ್ಲಿ ನಡೆಯುವ ಕಥೆಗಳ ಸಂಕಲನ.",
                    totalPages=240, qrCode="BOOK001"),
                Book(title="Wings of Fire", author="A.P.J. Abdul Kalam", category="History",
                    description="Autobiography of India's missile man and former President Dr. APJ Abdul Kalam.",
                    descriptionKannada="ಭಾರತದ ಕ್ಷಿಪಣಿ ವಿಜ್ಞಾನಿ ಡಾ. ಎ.ಪಿ.ಜೆ. ಅಬ್ದುಲ್ ಕಲಾಂ ಅವರ ಆತ್ಮಚರಿತ್ರೆ.",
                    totalPages=196, qrCode="BOOK002"),
                Book(title="A Brief History of Time", author="Stephen Hawking", category="Science",
                    description="From the Big Bang to Black Holes. A landmark volume in science writing.",
                    descriptionKannada="ಬ್ರಹ್ಮಾಂಡದ ಉತ್ಪತ್ತಿಯಿಂದ ಕಪ್ಪು ಕುಳಿಗಳವರೆಗೆ ವಿಜ್ಞಾನದ ಅದ್ಭುತ ಪ್ರವಾಸ.",
                    totalPages=212, qrCode="BOOK003"),
                Book(title="Swami and Friends", author="R.K. Narayan", category="Story",
                    description="Adventures of young Swaminathan and his group of friends in Malgudi.",
                    descriptionKannada="ಸ್ವಾಮಿ ಮತ್ತು ಅವನ ಸ್ನೇಹಿತರ ಮಾಲ್ಗುಡಿಯಲ್ಲಿನ ಸಾಹಸಗಳ ಕಥೆ.",
                    totalPages=224, qrCode="BOOK004"),
                Book(title="India After Gandhi", author="Ramachandra Guha", category="History",
                    description="The history of the world's largest democracy after independence.",
                    descriptionKannada="ಸ್ವಾತಂತ್ರ್ಯದ ನಂತರ ವಿಶ್ವದ ಅತಿದೊಡ್ಡ ಪ್ರಜಾಪ್ರಭುತ್ವದ ಇತಿಹಾಸ.",
                    totalPages=864, qrCode="BOOK005"),
                Book(title="Cosmos", author="Carl Sagan", category="Science",
                    description="A personal voyage through the universe exploring astronomy, physics and the nature of life.",
                    descriptionKannada="ಬ್ರಹ್ಮಾಂಡದ ಅನ್ವೇಷಣೆ - ಖಗೋಳಶಾಸ್ತ್ರ ಮತ್ತು ಭೌತಶಾಸ್ತ್ರದ ಅದ್ಭುತ ಪ್ರಯಾಣ.",
                    totalPages=365, qrCode="BOOK006"),
                Book(title="Kashi Yatre", author="Triveni", category="Story",
                    description="A classic Kannada novel about a journey and life's deeper meanings.",
                    descriptionKannada="ಜೀವನದ ಆಳವಾದ ಅರ್ಥಗಳ ಬಗ್ಗೆ ಒಂದು ಕ್ಲಾಸಿಕ್ ಕನ್ನಡ ಕಾದಂಬರಿ.",
                    totalPages=160, qrCode="BOOK007"),
                Book(title="The Discovery of India", author="Jawaharlal Nehru", category="History",
                    description="A comprehensive history of India written by Nehru during his imprisonment.",
                    descriptionKannada="ಜೈಲಿನಲ್ಲಿ ನೆಹರು ಬರೆದ ಭಾರತದ ಸಮಗ್ರ ಇತಿಹಾಸ.",
                    totalPages=572, qrCode="BOOK008")
            ).forEach { dao.insertBook(it) }
        }
    }
}
