package com.nammapustaka.data.database
import androidx.lifecycle.LiveData
import androidx.room.*
import com.nammapustaka.data.model.Book

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY addedDate DESC")
    fun getAllBooks(): LiveData<List<Book>>

    @Query("SELECT * FROM books WHERE category = :category ORDER BY addedDate DESC")
    fun getBooksByCategory(category: String): LiveData<List<Book>>

    @Query("SELECT * FROM books WHERE title LIKE '%' || :q || '%' OR author LIKE '%' || :q || '%'")
    fun searchBooks(q: String): LiveData<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: Int): Book?

    @Query("SELECT * FROM books WHERE firebaseId = :firebaseId")
    suspend fun getBookByFirebaseId(firebaseId: String): Book?

    @Query("SELECT * FROM books WHERE qrCode = :qrCode LIMIT 1")
    suspend fun getBookByQrCode(qrCode: String): Book?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book): Long

    @Update
    suspend fun updateBook(book: Book)

    @Delete
    suspend fun deleteBook(book: Book)

    @Query("SELECT * FROM books WHERE isAvailable = 0")
    fun getBorrowedBooks(): LiveData<List<Book>>

    @Query("SELECT COUNT(*) FROM books")
    fun getTotalCount(): LiveData<Int>

    @Query("SELECT COUNT(*) FROM books WHERE isAvailable = 1")
    fun getAvailableCount(): LiveData<Int>

    @Query("""
        SELECT title, author, category, description, descriptionKannada, totalPages, coverImageUri, 
               COUNT(*) as totalCopies, 
               SUM(CASE WHEN isAvailable = 1 THEN 1 ELSE 0 END) as availableCopies 
        FROM books 
        GROUP BY title, author, category 
        ORDER BY addedDate DESC
    """)
    fun getGroupedBooks(): LiveData<List<com.nammapustaka.data.model.GroupedBook>>

    @Query("""
        SELECT title, author, category, description, descriptionKannada, totalPages, coverImageUri, 
               COUNT(*) as totalCopies, 
               SUM(CASE WHEN isAvailable = 1 THEN 1 ELSE 0 END) as availableCopies 
        FROM books 
        WHERE title LIKE '%' || :q || '%' OR author LIKE '%' || :q || '%'
        GROUP BY title, author, category
    """)
    fun searchGroupedBooks(q: String): LiveData<List<com.nammapustaka.data.model.GroupedBook>>
}
