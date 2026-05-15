package com.nammapustaka.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.*
import com.google.firebase.Timestamp
import com.nammapustaka.NammaPustakaApp
import com.nammapustaka.data.repository.UserRepository
import com.nammapustaka.data.model.Book
import com.nammapustaka.data.model.BookDto
import com.nammapustaka.data.model.Review
import com.nammapustaka.data.model.Transaction
import com.nammapustaka.data.model.User
import com.nammapustaka.utils.NotificationHelper
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application, private val userRepository: UserRepository) : AndroidViewModel(application) {
    private val repo = (application as NammaPustakaApp).repository
    private val notificationHelper = NotificationHelper(application)

    private val _searchQuery = MutableLiveData("")
    private val _selectedCategory = MutableLiveData("All")

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    fun setCurrentUser(user: User?) { 
        _currentUser.value = user 
        refreshBooks()
    }

    init {
        refreshBooks()
    }

    fun refreshBooks() = viewModelScope.launch {
        repo.syncBooksWithFirebase()
        val user = _currentUser.value
        if (user != null) {
            if (user.role == com.nammapustaka.utils.Constants.ROLE_TEACHER) {
                repo.syncTransactionsWithFirebase()
            } else {
                repo.syncTransactionsWithFirebase(user.uid)
            }
        }
        _cloudLeaderboard.value = repo.getLeaderboardFromFirebase()
    }

    private fun awardPoints(pointsToAdd: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val oneDayMs = 24 * 60 * 60 * 1000L
            val isConsecutive = user.lastActiveDate > 0 && (now - user.lastActiveDate) < (2 * oneDayMs)
            val isToday = user.lastActiveDate > 0 && (now / oneDayMs == user.lastActiveDate / oneDayMs)
            
            val newStreak = if (isToday) user.streak else if (isConsecutive) user.streak + 1 else 1
            val newPoints = user.points + pointsToAdd
            
            val newBadges = user.badges.toMutableList()
            if (newPoints >= 20 && !newBadges.contains("Beginner Reader")) newBadges.add("Beginner Reader")
            if (newPoints >= 100 && !newBadges.contains("Book Worm")) newBadges.add("Book Worm")
            if (newPoints >= 250 && !newBadges.contains("Top Reader")) newBadges.add("Top Reader")
            
            val updatedUser = user.copy(
                points = newPoints,
                streak = newStreak,
                lastActiveDate = now,
                badges = newBadges
            )
            userRepository.updateUser(updatedUser)
            _currentUser.value = updatedUser
        }
    }

    val allBooks: LiveData<List<Book>> = repo.getAllBooks()
    val groupedBooks: LiveData<List<com.nammapustaka.data.model.BookCatalogItem>> = allBooks.map { books ->
        books.groupBy { "${it.title}|${it.author}|${it.category}" }
            .map { (_, grouped) ->
                val representative = grouped.find { it.isAvailable } ?: grouped.first()
                com.nammapustaka.data.model.BookCatalogItem(representative, grouped.size, grouped.count { it.isAvailable })
            }
    }
    val borrowedBooks: LiveData<List<Book>> = repo.getBorrowedBooks()
    val activeTransactions: LiveData<List<Transaction>> = repo.getActiveTransactions()
    val allTransactions: LiveData<List<Transaction>> = repo.getAllTransactions()

    fun getMyActiveTransactions(studentId: String): LiveData<List<Transaction>> {
        return repo.getTransactionsByStudent(studentId).map { list ->
            list.filter { !it.isReturned }
        }
    }

    fun getMyHistory(studentId: String): LiveData<List<Transaction>> {
        return repo.getTransactionsByStudent(studentId).map { list ->
            list.filter { it.isReturned }
        }
    }

    fun getOverdueBooksForStudent(studentId: String): LiveData<List<Transaction>> {
        return repo.getTransactionsByStudent(studentId).map { list ->
            val now = System.currentTimeMillis()
            list.filter { !it.isReturned && it.dueDate < now }
        }
    }

    private val startOfMonth: Long by lazy {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }
    val leaderboard = repo.getLeaderboard(startOfMonth)

    private val _cloudLeaderboard = MutableLiveData<List<com.nammapustaka.data.database.StudentPages>>()
    val cloudLeaderboard: LiveData<List<com.nammapustaka.data.database.StudentPages>> = _cloudLeaderboard

    val totalCount = repo.getTotalCount()
    val availableCount = repo.getAvailableCount()

    val filteredCatalogItems: LiveData<List<com.nammapustaka.data.model.BookCatalogItem>> = MediatorLiveData<List<com.nammapustaka.data.model.BookCatalogItem>>().apply {
        var books: List<Book> = emptyList()
        var query = ""
        var category = "All"

        fun filter() {
            val filteredList = books.filter { book ->
                val matchCat = category == "All" || book.category.contains(category, ignoreCase = true)
                val matchQ = query.isEmpty() ||
                        book.title.contains(query, ignoreCase = true) ||
                        book.author.contains(query, ignoreCase = true) ||
                        book.category.contains(query, ignoreCase = true)
                matchCat && matchQ
            }

            // Grouping logic
            value = filteredList.groupBy { "${it.title}|${it.author}|${it.category}" }
                .map { (_, groupedBooks) ->
                    val representative = groupedBooks.find { it.isAvailable } ?: groupedBooks.first()
                    com.nammapustaka.data.model.BookCatalogItem(
                        book = representative,
                        totalCopies = groupedBooks.size,
                        availableCopies = groupedBooks.count { it.isAvailable }
                    )
                }
        }

        addSource(allBooks) { books = it ?: emptyList(); filter() }
        addSource(_searchQuery) { query = it ?: ""; filter() }
        addSource(_selectedCategory) { category = it ?: "All"; filter() }
    }

    private val _bookSummary = MutableLiveData<String?>()
    val bookSummary: LiveData<String?> = _bookSummary

    private val _isSummaryLoading = MutableLiveData<Boolean>()
    val isSummaryLoading: LiveData<Boolean> = _isSummaryLoading

    private val _isUploading = MutableLiveData<Boolean>(false)
    val isUploading: LiveData<Boolean> = _isUploading

    fun fetchBookSummary(title: String, author: String) {
        _isSummaryLoading.value = true
        _bookSummary.value = null
        viewModelScope.launch {
            val summary = com.nammapustaka.utils.GeminiService.generateBookSummary(title, author)
            _bookSummary.value = summary ?: "Failed to generate summary. Please try again later."
            _isSummaryLoading.value = false
        }
    }

    suspend fun getAiAssistance(title: String, author: String) = 
        com.nammapustaka.utils.GeminiService.getAiAssistance(title, author)

    fun setSearch(q: String) { _searchQuery.value = q }
    fun setCategory(cat: String) { _selectedCategory.value = cat }

    fun addBook(book: Book) = viewModelScope.launch { repo.insertBook(book) }
    
    fun addBookToFirebase(bookDto: BookDto, imageUri: Uri?, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        _isUploading.value = true
        try {
            val success = repo.addBook(bookDto, imageUri)
            if (success) refreshBooks()
            onResult(success, if (success) null else "Check logs or Firebase rules")
        } catch (e: Exception) {
            onResult(false, e.message)
        } finally {
            _isUploading.value = false
        }
    }

    fun updateBook(book: Book) = viewModelScope.launch { repo.updateBook(book) }
    fun deleteBook(book: Book) = viewModelScope.launch { repo.deleteBook(book) }

    fun issueBook(
        book: Book,
        studentName: String,
        studentId: String,
        studentClass: String,
        studentSection: String,
        rollNumber: String,
        onResult: (Boolean) -> Unit
    ) =
        viewModelScope.launch {
            if (!book.isAvailable) { onResult(false); return@launch }
            val now = System.currentTimeMillis()
            val due = now + com.nammapustaka.utils.Constants.BORROW_DAYS * 86_400_000L
            
            try {
                // 1. Firebase Update (Prioritize cloud for consistency)
                var firebaseTxId: String? = null
                if (book.firebaseId != null) {
                    val record = com.nammapustaka.data.model.BorrowRecord(
                        bookId = book.firebaseId,
                        bookTitle = book.title,
                        studentId = studentId,
                        studentName = studentName,
                        studentClass = studentClass,
                        studentSection = studentSection,
                        rollNumber = rollNumber,
                        borrowDate = Timestamp(java.util.Date(now)),
                        dueDate = Timestamp(java.util.Date(due))
                    )
                    firebaseTxId = repo.borrowBook(record)
                }

                // 2. Local Update
                repo.updateBook(book.copy(
                    isAvailable = false, 
                    borrowedBy = studentName,
                    borrowedById = studentId, 
                    studentClass = "$studentClass $studentSection", 
                    borrowedDate = now, 
                    dueDate = due
                ))
                repo.insertTransaction(Transaction(
                    firebaseId = firebaseTxId,
                    bookId = book.id, 
                    bookTitle = book.title,
                    studentName = studentName, 
                    studentId = studentId, 
                    studentClass = studentClass,
                    studentSection = studentSection,
                    rollNumber = rollNumber,
                    issueDate = now,
                    dueDate = due
                ))
                
                awardPoints(5)
                notificationHelper.showBorrowNotification(book.title)
                onResult(true)
            } catch (e: Exception) {
                Log.e("LibraryViewModel", "Error issuing book: ${e.message}")
                onResult(false)
            }
        }

    fun returnBook(transaction: Transaction, pagesRead: Int, onResult: () -> Unit) =
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val onTime = transaction.dueDate >= now
            
            // Calculate fine: 1.5 per day
            val fine = if (!onTime) {
                val diff = now - transaction.dueDate
                val days = (diff / (1000 * 60 * 60 * 24)).toInt()
                if (days > 0) days * 1.5 else 0.0
            } else 0.0

            try {
                // 1. Firebase Update
                repo.getBookById(transaction.bookId)?.firebaseId?.let { fId ->
                    repo.returnBookInFirebase(fId, transaction.studentId, pagesRead)
                }

                // 2. Local Update
                repo.updateTransaction(transaction.copy(
                    isReturned = true,
                    returnDate = now, 
                    pagesRead = pagesRead,
                    fineAmount = fine
                ))
                repo.getBookById(transaction.bookId)?.let {
                    repo.updateBook(it.copy(isAvailable = true, borrowedBy = null,
                        borrowedById = null, studentClass = null, borrowedDate = null, dueDate = null))
                }
                if (onTime) awardPoints(10)
                notificationHelper.showReturnNotification(transaction.bookTitle, pagesRead)
                onResult()
            } catch (e: Exception) {
                Log.e("LibraryViewModel", "Error returning book: ${e.message}")
                // Still do local update to keep UI responsive, or handle error
                onResult()
            }
        }

    suspend fun getBookByQrCode(qr: String) = repo.getBookByQrCode(qr)
    suspend fun getBookById(id: Int) = repo.getBookById(id)
    fun getReviewsForBook(bookId: Int) = repo.getReviewsForBook(bookId)
    fun getAverageRating(bookId: Int) = repo.getAverageRating(bookId)
    fun addReview(review: Review, firebaseBookId: String?, userId: String) = viewModelScope.launch {
        try {
            var fId: String? = null
            if (firebaseBookId != null) {
                val dto = com.nammapustaka.data.model.ReviewDto(
                    bookId = firebaseBookId,
                    userId = userId,
                    userName = review.studentName,
                    rating = review.rating,
                    comment = review.reviewText
                )
                fId = repo.addReviewToFirebase(dto)
            }
            repo.insertReview(review.copy(firebaseId = fId))
            awardPoints(3)
        } catch (e: Exception) {
            Log.e("LibraryViewModel", "Error adding review: ${e.message}")
        }
    }

    fun fetchReviews(firebaseBookId: String) = viewModelScope.launch {
        repo.syncReviewsWithFirebase(firebaseBookId)
    }
    fun getTransactionsByBook(bookId: Int) = repo.getTransactionsByBook(bookId)
    fun getTransactionsByStudent(studentId: String) = repo.getTransactionsByStudent(studentId)
}

class LibraryViewModelFactory(private val app: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        val userRepository = (app as NammaPustakaApp).userRepository
        return LibraryViewModel(app, userRepository) as T
    }
}
