package com.nammapustaka.ui.auth

import android.app.Activity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.nammapustaka.data.model.User
import com.nammapustaka.data.repository.UserRepository
import com.nammapustaka.utils.FirebaseUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit

class AuthViewModel(private val userRepository: UserRepository) : ViewModel() {
    private val auth = FirebaseUtils.auth

    private val _authState = MutableLiveData<AuthState>()
    val authState: LiveData<AuthState> = _authState

    private val _userData = MutableLiveData<User?>()
    val userData: LiveData<User?> = _userData

    private var verificationId: String? = null
    private var pendingUser: User? = null

    sealed class AuthState {
        object Loading : AuthState()
        object Success : AuthState()
        object CodeSent : AuthState()
        data class Error(val message: String) : AuthState()
        object Unauthenticated : AuthState()
        object UserNotFound : AuthState()
    }

    init {
        checkUserStatus()
    }

    private fun checkUserStatus() {
        val firebaseUser = auth.currentUser
        if (firebaseUser != null) {
            fetchUserData(firebaseUser.uid)
        } else {
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun sendOtp(phone: String, activity: Activity, newUser: User? = null) {
        _authState.value = AuthState.Loading
        pendingUser = newUser
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    signInWithCredential(credential)
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    _authState.value = AuthState.Error(e.message ?: "Verification failed")
                }

                override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                    verificationId = id
                    _authState.value = AuthState.CodeSent
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyOtp(code: String) {
        val id = verificationId ?: run {
            _authState.value = AuthState.Error("Session expired")
            return
        }
        val credential = PhoneAuthProvider.getCredential(id, code)
        signInWithCredential(credential)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                val result = auth.signInWithCredential(credential).await()
                result.user?.let { firebaseUser ->
                    val userInDb = withTimeout(10000) { userRepository.getUser(firebaseUser.uid) }
                    if (userInDb != null) {
                        _userData.value = userInDb
                        _authState.value = AuthState.Success
                    } else if (pendingUser != null) {
                        val user = pendingUser!!.copy(uid = firebaseUser.uid)
                        userRepository.saveUser(user)
                        _userData.value = user
                        _authState.value = AuthState.Success
                    } else {
                        _authState.value = AuthState.UserNotFound
                    }
                } ?: run {
                    _authState.value = AuthState.Error("Sign in failed")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Sign in failed")
            }
        }
    }

    private fun fetchUserData(uid: String) {
        viewModelScope.launch {
            try {
                val user = withTimeout(10000) { userRepository.getUser(uid) }
                if (user != null) {
                    _userData.value = user
                    _authState.value = AuthState.Success
                } else {
                    _authState.value = AuthState.UserNotFound
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Failed to fetch user data")
            }
        }
    }

    fun logout() {
        auth.signOut()
        _userData.value = null
        _authState.value = AuthState.Unauthenticated
    }

    fun updateUser(user: User) {
        viewModelScope.launch {
            try {
                userRepository.updateUser(user)
                _userData.value = user
            } catch (e: Exception) {
                _authState.value = AuthState.Error("Update failed: ${e.message}")
            }
        }
    }
}

class AuthViewModelFactory(private val userRepository: UserRepository) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(userRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
