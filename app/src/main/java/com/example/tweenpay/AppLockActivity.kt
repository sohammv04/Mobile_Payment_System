package com.example.tweenpay

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class AppLockActivity : AppCompatActivity() {

    private var isPaymentFlow = false
    private lateinit var tvStatus: TextView
    private lateinit var tvSubText: TextView
    private lateinit var btnTryAgain: Button

    private var amount: Double = 0.0
    private var receiverId: String? = null
    private var transactionId: String? = null
    private var timestamp: Long = 0L

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        isPaymentFlow = intent.getBooleanExtra("isPaymentFlow", false)
        amount = intent.getStringExtra("amount")?.toDoubleOrNull() ?: 0.0
        receiverId = intent.getStringExtra("receiver") // ✅ fixed key here
        transactionId = intent.getStringExtra("transactionId")
        timestamp = intent.getStringExtra("timestamp")?.toLongOrNull() ?: System.currentTimeMillis()

        setContentView(
            if (isPaymentFlow) R.layout.activity_app_lock_payment
            else R.layout.activity_app_lock
        )

        tvStatus = findViewById(R.id.tvStatus)
        tvSubText = findViewById(R.id.tvSubText)
        btnTryAgain = findViewById(R.id.btnTryAgain)

        btnTryAgain.setOnClickListener { authenticateUser() }

        authenticateUser()
    }

    private fun authenticateUser() {
        val executor = Executors.newSingleThreadExecutor()
        val biometricPrompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                runOnUiThread {
                    if (isPaymentFlow) {
                        processTransaction()
                    } else {
                        getSharedPreferences("TweenPayPrefs", MODE_PRIVATE)
                            .edit().putBoolean("isAuthenticated", true).apply()

                        startActivity(Intent(this@AppLockActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        })
                        finish()
                    }
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                runOnUiThread {
                    tvSubText.text = "Authentication failed. Try again."
                    btnTryAgain.visibility = Button.VISIBLE
                }
            }
        })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(if (isPaymentFlow) "Confirm Payment" else "Unlock TweenPay")
            .setSubtitle("Authenticate using biometrics or device PIN")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ).build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun processTransaction() {
        val senderId = auth.currentUser?.uid ?: return
        if (receiverId.isNullOrEmpty()) {
            launchFailure("Invalid receiver ID")
            return
        }

        val senderRef = db.child("Users").child(senderId)
        val receiverRef = db.child("Users").child(receiverId!!)
        val txnRef = db.child("Transactions").child(transactionId!!)

        senderRef.get().addOnSuccessListener { senderSnapshot ->
            val senderBalance = senderSnapshot.child("walletBalance").getValue(Double::class.java) ?: 0.0

            if (senderBalance < amount) {
                launchFailure("Insufficient balance")
                return@addOnSuccessListener
            }

            receiverRef.get().addOnSuccessListener { receiverSnapshot ->
                if (!receiverSnapshot.exists()) {
                    launchFailure("Receiver does not exist")
                    return@addOnSuccessListener
                }

                val receiverBalance = receiverSnapshot.child("walletBalance").getValue(Double::class.java) ?: 0.0

                // Update balances
                senderRef.child("walletBalance").setValue(senderBalance - amount).addOnFailureListener {
                    launchFailure("Failed to debit wallet")
                }.addOnSuccessListener {
                    receiverRef.child("walletBalance").setValue(receiverBalance + amount).addOnFailureListener {
                        launchFailure("Failed to credit receiver")
                    }.addOnSuccessListener {
                        // Store transaction
                        val txnData = mapOf(
                            "amount" to amount,
                            "senderId" to senderId,
                            "receiverId" to receiverId,
                            "timestamp" to timestamp
                        )
                        txnRef.setValue(txnData).addOnFailureListener {
                            launchFailure("Failed to save transaction")
                        }.addOnSuccessListener {
                            // Format timestamp for display
                            val formattedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))

                            // Go to success screen
                            startActivity(Intent(this, TransactionSuccessActivity::class.java).apply {
                                putExtra("amount", amount.toString())
                                putExtra("receiver", receiverId)
                                putExtra("transactionId", transactionId)
                                putExtra("timestamp", formattedDate)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            })
                            finish()
                        }
                    }
                }
            }.addOnFailureListener {
                launchFailure("Unable to verify receiver")
            }
        }.addOnFailureListener {
            launchFailure("Unable to fetch sender wallet")
        }
    }

    private fun launchFailure(reason: String) {
        startActivity(Intent(this, TransactionFailedActivity::class.java).apply {
            putExtra("reason", reason)
            putExtra("amount", amount.toString())
            putExtra("receiver", receiverId)
            putExtra("transactionId", transactionId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
