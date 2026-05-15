package com.nammapustaka.data.database
import androidx.lifecycle.LiveData
import androidx.room.*
import com.nammapustaka.data.model.Review

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE bookId = :bookId ORDER BY reviewDate DESC")
    fun getReviewsForBook(bookId: Int): LiveData<List<Review>>

    @Query("SELECT AVG(rating) FROM reviews WHERE bookId = :bookId")
    fun getAverageRating(bookId: Int): LiveData<Float?>

    @Query("SELECT * FROM reviews WHERE firebaseId = :firebaseId")
    suspend fun getReviewByFirebaseId(firebaseId: String): Review?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: Review)

    @Delete
    suspend fun deleteReview(review: Review)
}
