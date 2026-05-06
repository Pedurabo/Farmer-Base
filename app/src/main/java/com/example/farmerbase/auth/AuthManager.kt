package com.example.farmerbase.auth

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.*
import java.util.concurrent.TimeUnit

/**
 * Manages Firebase Authentication for FarmerBase (Phone, Email/Password).
 */
class AuthManager(private val activity: Activity) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private var verificationId: String? = null

    // --- PHONE AUTHENTICATION ---

    /**
     * Step 1: Send OTP to the provided phone number.
     * @param phoneNumber Format: +256... (Uganda)
     */
    fun sendOtp(
        phoneNumber: String,
        onCodeSent: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // Auto-verification or instant validation (rare, but handled by verifyOtp)
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    onFailure(e.localizedMessage ?: "Verification failed")
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    this@AuthManager.verificationId = verificationId
                    onCodeSent()
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    /**
     * Step 2: Verify the OTP entered by the user.
     * @param otp The 6-digit code received via SMS.
     */
    fun verifyOtp(
        otp: String,
        onSuccess: (FirebaseUser) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val id = verificationId ?: return onFailure("Invalid Verification ID. Resend OTP.")
        val credential = PhoneAuthProvider.getCredential(id, otp)
        signInWithCredential(credential, onSuccess, onFailure)
    }

    private fun signInWithCredential(
        credential: PhoneAuthCredential,
        onSuccess: (FirebaseUser) -> Unit,
        onFailure: (String) -> Unit
    ) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        onSuccess(user)
                    } else {
                        onFailure("User is null after sign-in")
                    }
                } else {
                    onFailure(task.exception?.localizedMessage ?: "Sign-in failed")
                }
            }
    }

    // --- EMAIL / PASSWORD AUTHENTICATION ---

    /**
     * Register a new user with Email and Password.
     */
    fun registerWithEmail(
        email: String,
        password: String,
        onSuccess: (FirebaseUser) -> Unit,
        onFailure: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    auth.currentUser?.let { onSuccess(it) } ?: onFailure("User is null")
                } else {
                    onFailure(task.exception?.localizedMessage ?: "Registration failed")
                }
            }
    }

    /**
     * Login with Email and Password.
     */
    fun loginWithEmail(
        email: String,
        password: String,
        onSuccess: (FirebaseUser) -> Unit,
        onFailure: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    auth.currentUser?.let { onSuccess(it) } ?: onFailure("User is null")
                } else {
                    onFailure(task.exception?.localizedMessage ?: "Login failed")
                }
            }
    }

    // --- COMMON HELPERS ---

    /**
     * Logs the current user out.
     */
    fun logout() {
        auth.signOut()
    }

    /**
     * Checks if a user is currently logged in.
     */
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    /**
     * Returns the UID of the currently logged-in user.
     */
    fun getCurrentUserUid(): String? {
        return auth.currentUser?.uid
    }
}
