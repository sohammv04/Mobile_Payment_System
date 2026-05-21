package com.example.tweenpay

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tweenpay.databinding.ActivitySignUpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.util.*

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        // Navigate to SignIn Activity if user clicks on the SignIn text
        binding.textView.setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
        }

        // Sign up button functionality
        binding.button.setOnClickListener {
            val email = binding.emailEt.text.toString()
            val pass = binding.passET.text.toString()
            val confirmPass = binding.confirmPassEt.text.toString()

            if (email.isNotEmpty() && pass.isNotEmpty() && confirmPass.isNotEmpty()) {
                if (pass == confirmPass) {
                    // Create user with email and password
                    firebaseAuth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val userId = firebaseAuth.currentUser?.uid
                            if (userId != null) {
                                // Generate TweenPay ID and QR code
                                val tweenPayId = generateUniqueTweenPayId()
                                val qrCodeBitmap = generateQRCode(tweenPayId)

                                // Save user data to Firebase
                                saveUserToFirebase(userId, email, tweenPayId, qrCodeBitmap)

                                // Display the QR code in ImageView
                                binding.qrCodeImageView.setImageBitmap(qrCodeBitmap)

                                // Navigate to SignIn Activity
                                val intent = Intent(this, SignInActivity::class.java)
                                startActivity(intent)
                            }
                        } else {
                            Toast.makeText(this, task.exception.toString(), Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "Password does not match", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Empty fields are not allowed!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Generate a unique TweenPay ID (e.g., TP123456)
    private fun generateUniqueTweenPayId(): String {
        val randomId = "TP" + Random().nextInt(999999)
        return randomId
    }

    // Generate a QR Code from the TweenPay ID
    private fun generateQRCode(tweenPayId: String): Bitmap {
        val multiFormatWriter = MultiFormatWriter()
        val bitMatrix: BitMatrix = multiFormatWriter.encode(tweenPayId, BarcodeFormat.QR_CODE, 500, 500)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }

        return bitmap
    }

    // Save the user's data (including TweenPay ID and QR Code) to Firebase Realtime Database
    private fun saveUserToFirebase(userId: String, email: String, tweenPayId: String, qrCodeBitmap: Bitmap) {
        val userRef = FirebaseDatabase.getInstance().getReference("Users").child(userId)

        // Create a map to store the user's data
        val userData = mapOf(
            "userId" to userId,
            "email" to email,
            "tweenPayId" to tweenPayId,
            "walletBalance" to 5000.0 // Set an initial wallet balance (e.g., ₹5000)
        )

        // Save user data to Firebase
        userRef.setValue(userData).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Toast.makeText(this, "Account Created with ₹5000!", Toast.LENGTH_SHORT).show()
                // Optionally, you can store the QR code as an image in Firebase Storage if needed
            } else {
                Toast.makeText(this, task.exception.toString(), Toast.LENGTH_SHORT).show()
            }
        }
    }
}









