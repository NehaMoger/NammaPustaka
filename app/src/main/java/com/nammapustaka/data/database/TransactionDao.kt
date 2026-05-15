package com.nammapustaka.data.database
import androidx.lifecycle.LiveData
import androidx.room.*
import com.nammapustaka.data.model.Transaction

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY issueDate DESC")
    fun getAllTransactions(): LiveData<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE isReturned = 0")
    suspend fun getActiveTransactionsSync(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE isReturned = 0 ORDER BY dueDate ASC")
    fun getActiveTransactions(): LiveData<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE bookId = :bookId ORDER BY issueDate DESC")
    fun getTransactionsByBook(bookId: Int): LiveData<List<Transaction>>
    
    @Query("SELECT * FROM transactions WHERE studentId = :studentId ORDER BY issueDate DESC")
    fun getTransactionsByStudent(studentId: String): LiveData<List<Transaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Int): Transaction?

    @Query("SELECT * FROM transactions WHERE firebaseId = :firebaseId")
    suspend fun getTransactionByFirebaseId(firebaseId: String): Transaction?

    @Query("SELECT studentName, SUM(pagesRead) as totalPages FROM transactions WHERE isReturned=1 AND returnDate >= :startMillis GROUP BY studentName ORDER BY totalPages DESC LIMIT 20")
    fun getLeaderboard(startMillis: Long): LiveData<List<StudentPages>>
}

data class StudentPages(val studentName: String, val totalPages: Long)
