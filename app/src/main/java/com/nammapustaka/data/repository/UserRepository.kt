package com.nammapustaka.data.repository

import com.nammapustaka.data.database.UserDao
import com.nammapustaka.data.model.User
import com.nammapustaka.utils.Constants
import com.nammapustaka.utils.FirebaseUtils
import kotlinx.coroutines.tasks.await

class UserRepository(private val userDao: UserDao? = null) {
    private val db = FirebaseUtils.db
    private val usersCollection = db.collection(Constants.USERS)

    suspend fun saveUser(user: User) {
        userDao?.insertUser(user)
        usersCollection.document(user.uid).set(user).await()
    }

    suspend fun getUser(uid: String): User? {
        // Try local first
        val localUser = userDao?.getUserById(uid)
        if (localUser != null) return localUser

        // Fallback to Firebase
        val remoteUser = usersCollection.document(uid).get().await().toObject(User::class.java)
        remoteUser?.let { userDao?.insertUser(it) }
        return remoteUser
    }

    suspend fun updateUser(user: User) {
        userDao?.updateUser(user)
        usersCollection.document(user.uid).set(user).await()
    }
}
