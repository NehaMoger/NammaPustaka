package com.nammapustaka.data.repository

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.firestore.Query
import com.nammapustaka.data.database.BookDao
import com.nammapustaka.data.database.ReviewDao
import com.nammapustaka.data.database.StudentPages
import com.nammapustaka.data.database.TransactionDao
import com.nammapustaka.data.model.*
import com.nammapustaka.utils.Constants
import com.nammapustaka.utils.FirebaseUtils
import com.nammapustaka.utils.QRUtils
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream

class LibraryRepository(
    private val bookDao: BookDao? = null,
    private val transactionDao: TransactionDao? = null,
    private val reviewDao: ReviewDao? = null
) {
    private val db = FirebaseUtils.db
    private val storage = FirebaseUtils.storage
    private val booksCollection = db.collection(Constants.BOOKS)
    private val borrowsCollection = db.collection(Constants.BORROWS)
    private val reviewsCollection = db.collection(Constants.REVIEWS)

    // Room Database Methods
    fun getAllBooks(): LiveData<List<Book>> = bookDao?.getAllBooks() ?: MutableLiveData(emptyList())
    fun getBorrowedBooks(): LiveData<List<Book>> = bookDao?.getBorrowedBooks() ?: MutableLiveData(emptyList())
    fun getActiveTransactions(): LiveData<List<Transaction>> = transactionDao?.getActiveTransactions() ?: MutableLiveData(emptyList())
    suspend fun getActiveTransactionsSync(): List<Transaction> = transactionDao?.getActiveTransactionsSync() ?: emptyList()
    fun getAllTransactions(): LiveData<List<Transaction>> = transactionDao?.getAllTransactions() ?: MutableLiveData(emptyList())
    fun getLeaderboard(startMillis: Long): LiveData<List<StudentPages>> = transactionDao?.getLeaderboard(startMillis) ?: MutableLiveData(emptyList())
    fun getTotalCount(): LiveData<Int> = bookDao?.getTotalCount() ?: MutableLiveData(0)
    fun getAvailableCount(): LiveData<Int> = bookDao?.getAvailableCount() ?: MutableLiveData(0)
    
    fun getGroupedBooks(): LiveData<List<GroupedBook>> = bookDao?.getGroupedBooks() ?: MutableLiveData(emptyList())
    fun searchGroupedBooks(q: String): LiveData<List<GroupedBook>> = bookDao?.searchGroupedBooks(q) ?: MutableLiveData(emptyList())

    suspend fun insertBook(book: Book) = bookDao?.insertBook(book)
    suspend fun updateBook(book: Book) = bookDao?.updateBook(book)
    suspend fun deleteBook(book: Book) = bookDao?.deleteBook(book)

    suspend fun insertTransaction(transaction: Transaction) = transactionDao?.insertTransaction(transaction)
    suspend fun updateTransaction(transaction: Transaction) = transactionDao?.updateTransaction(transaction)

    suspend fun getBookById(id: Int) = bookDao?.getBookById(id)
    suspend fun getBookByQrCode(qr: String) = bookDao?.getBookByQrCode(qr)

    fun getReviewsForBook(bookId: Int): LiveData<List<Review>> = reviewDao?.getReviewsForBook(bookId) ?: MutableLiveData(emptyList())
    fun getAverageRating(bookId: Int): LiveData<Float?> = reviewDao?.getAverageRating(bookId) ?: MutableLiveData(0f)
    suspend fun insertReview(review: Review) = reviewDao?.insertReview(review)
    fun getTransactionsByBook(bookId: Int): LiveData<List<Transaction>> = transactionDao?.getTransactionsByBook(bookId) ?: MutableLiveData(emptyList())
    fun getTransactionsByStudent(studentId: String): LiveData<List<Transaction>> = transactionDao?.getTransactionsByStudent(studentId) ?: MutableLiveData(emptyList())

    // Firebase Firestore Methods
    suspend fun addBook(book: BookDto, imageUri: Uri?): Boolean {
        return try {
            val docRef = booksCollection.document()
            var finalBook = book.copy(id = docRef.id)
            Log.d("LibraryRepository", "Starting upload for book: ${book.title}")

            // 1. Upload Book Cover
            if (imageUri != null) {
                try {
                    Log.d("LibraryRepository", "Uploading cover image...")
                    val imageRef = storage.reference.child("book_covers/${docRef.id}.jpg")
                    imageRef.putFile(imageUri).await()
                    val downloadUrl = imageRef.downloadUrl.await()
                    finalBook = finalBook.copy(imageUrl = downloadUrl.toString())
                    Log.d("LibraryRepository", "Cover image uploaded: ${finalBook.imageUrl}")
                } catch (e: Exception) {
                    Log.e("LibraryRepository", "Cover upload failed but continuing: ${e.message}")
                }
            }

            // 2. Generate and Upload QR Code
            try {
                Log.d("LibraryRepository", "Generating QR Code...")
                val qrBitmap = QRUtils.generateQRCode(docRef.id)
                if (qrBitmap != null) {
                    Log.d("LibraryRepository", "Uploading QR Code...")
                    val qrRef = storage.reference.child("qrcodes/${docRef.id}.png")
                    val baos = ByteArrayOutputStream()
                    qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
                    val data = baos.toByteArray()
                    qrRef.putBytes(data).await()
                    val qrUrl = qrRef.downloadUrl.await()
                    finalBook = finalBook.copy(qrCodeUrl = qrUrl.toString())
                    Log.d("LibraryRepository", "QR Code uploaded: ${finalBook.qrCodeUrl}")
                } else {
                    Log.e("LibraryRepository", "Failed to generate QR Code bitmap")
                }
            } catch (e: Exception) {
                Log.e("LibraryRepository", "QR Code process failed but continuing: ${e.message}")
            }

            // 3. Save to Firestore (The critical step)
            Log.d("LibraryRepository", "Saving book to Firestore...")
            docRef.set(finalBook).await()
            Log.d("LibraryRepository", "Book saved successfully!")
            true
        } catch (e: Exception) {
            Log.e("LibraryRepository", "Upload failed: ${e.message}", e)
            throw e
        }
    }

    suspend fun getBooks(): List<BookDto> {
        return booksCollection.get().await().toObjects(BookDto::class.java)
    }

    suspend fun getBookDto(bookId: String): BookDto? {
        return booksCollection.document(bookId).get().await().toObject(BookDto::class.java)
    }

    suspend fun syncBooksWithFirebase() {
        try {
            val firebaseBooks = booksCollection.get().await().toObjects(BookDto::class.java)
            firebaseBooks.forEach { dto ->
                val existing = bookDao?.getBookByFirebaseId(dto.id)
                val book = Book(
                    id = existing?.id ?: 0,
                    firebaseId = dto.id,
                    title = dto.title,
                    author = dto.author,
                    category = dto.category,
                    description = dto.description,
                    descriptionKannada = dto.descriptionKannada,
                    totalPages = dto.totalPages,
                    isAvailable = dto.status == Constants.STATUS_AVAILABLE,
                    qrCode = dto.id,
                    qrCodeUrl = dto.qrCodeUrl,
                    coverImageUri = dto.imageUrl
                )
                bookDao?.insertBook(book)
            }
        } catch (e: Exception) {
            Log.e("LibraryRepository", "Sync failed: ${e.message}")
        }
    }

    suspend fun borrowBook(borrowRecord: BorrowRecord): String {
        val docRef = borrowsCollection.document()
        val record = borrowRecord.copy(id = docRef.id)
        
        db.runBatch { batch ->
            batch.set(docRef, record)
            batch.update(booksCollection.document(record.bookId), "status", Constants.STATUS_BORROWED)
        }.await()
        return docRef.id
    }

    suspend fun returnBookInFirebase(bookId: String, studentId: String, pagesRead: Int) {
        val query = borrowsCollection
            .whereEqualTo("bookId", bookId)
            .whereEqualTo("studentId", studentId)
            .whereEqualTo("status", "Active")
            .limit(1)
            .get()
            .await()

        if (!query.isEmpty) {
            val doc = query.documents[0]
            db.runBatch { batch ->
                batch.update(doc.reference, 
                    "status", "Returned",
                    "returnedDate", com.google.firebase.Timestamp.now(),
                    "pagesRead", pagesRead
                )
                batch.update(booksCollection.document(bookId), "status", Constants.STATUS_AVAILABLE)
            }.await()
        }
    }

    suspend fun addReviewToFirebase(review: ReviewDto): String {
        val docRef = reviewsCollection.document()
        val finalReview = review.copy(id = docRef.id)
        docRef.set(finalReview).await()
        
        // Update average rating
        val allReviews = reviewsCollection.whereEqualTo("bookId", review.bookId).get().await().toObjects(ReviewDto::class.java)
        val avgRating = allReviews.map { it.rating }.average()
        booksCollection.document(review.bookId).update(
            "averageRating", avgRating,
            "totalReviews", allReviews.size
        ).await()
        return docRef.id
    }

    suspend fun syncReviewsWithFirebase(bookFirebaseId: String) {
        try {
            val firebaseReviews = reviewsCollection.whereEqualTo("bookId", bookFirebaseId).get().await().toObjects(ReviewDto::class.java)
            val localBook = bookDao?.getBookByFirebaseId(bookFirebaseId) ?: return
            
            firebaseReviews.forEach { dto ->
                val existing = reviewDao?.getReviewByFirebaseId(dto.id)
                val review = Review(
                    id = existing?.id ?: 0,
                    firebaseId = dto.id,
                    bookId = localBook.id,
                    bookTitle = localBook.title,
                    studentName = dto.userName,
                    rating = dto.rating,
                    reviewText = dto.comment,
                    reviewDate = dto.timestamp
                )
                reviewDao?.insertReview(review)
            }
        } catch (e: Exception) {
            Log.e("LibraryRepository", "Review sync failed: ${e.message}")
        }
    }

    fun getReviewsFromFirebase(bookId: String): Query {
        return reviewsCollection.whereEqualTo("bookId", bookId).orderBy("timestamp", Query.Direction.DESCENDING)
    }

    suspend fun getLeaderboardFromFirebase(): List<StudentPages> {
        val query = borrowsCollection.whereEqualTo("status", "Returned").get().await()
        return query.toObjects(BorrowRecord::class.java)
            .groupBy { it.studentName }
            .map { (name, records) ->
                StudentPages(name, records.sumOf { it.pagesRead }.toLong())
            }
            .sortedByDescending { it.totalPages }
    }

    suspend fun syncTransactionsWithFirebase(studentId: String? = null) {
        try {
            val query = if (studentId != null) {
                borrowsCollection.whereEqualTo("studentId", studentId).get().await()
            } else {
                borrowsCollection.get().await()
            }
            
            val firebaseBorrows = query.toObjects(BorrowRecord::class.java)
            firebaseBorrows.forEach { dto ->
                val existing = transactionDao?.getTransactionByFirebaseId(dto.id)
                val book = bookDao?.getBookByFirebaseId(dto.bookId) ?: return@forEach
                
                val transaction = Transaction(
                    id = existing?.id ?: 0,
                    firebaseId = dto.id,
                    bookId = book.id,
                    bookTitle = dto.bookTitle,
                    studentName = dto.studentName,
                    studentId = dto.studentId,
                    studentClass = dto.studentClass,
                    studentSection = dto.studentSection,
                    rollNumber = dto.rollNumber,
                    issueDate = dto.borrowDate?.toDate()?.time ?: System.currentTimeMillis(),
                    dueDate = dto.dueDate?.toDate()?.time ?: 0L,
                    returnDate = dto.returnedDate?.toDate()?.time,
                    isReturned = dto.status == "Returned",
                    pagesRead = dto.pagesRead
                )
                transactionDao?.insertTransaction(transaction)
            }
        } catch (e: Exception) {
            Log.e("LibraryRepository", "Transaction sync failed: ${e.message}")
        }
    }
}
