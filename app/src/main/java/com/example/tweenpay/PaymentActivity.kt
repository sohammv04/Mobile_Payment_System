package com.example.tweenpay

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PaymentActivity : AppCompatActivity() {

    private lateinit var etAmount: EditText
    private lateinit var btnContinue: Button
    private var receiverId: String? = null  // Comes from Scan or Manual ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        etAmount = findViewById(R.id.etAmount)
        btnContinue = findViewById(R.id.btnSend)

        // Use "TWEENPAY_ID" if passed from HomeFragment or ScanActivity
        receiverId = intent.getStringExtra("TWEENPAY_ID") ?: intent.getStringExtra("receiverId")
        intent.getStringExtra("amount")?.let { etAmount.setText(it) }

        btnContinue.setOnClickListener {
            val amount = etAmount.text.toString().trim().toDoubleOrNull()

            if (amount != null && amount > 0 && receiverId != null) {
                val transactionId = "TXN${System.currentTimeMillis()}"
                val timestamp = System.currentTimeMillis().toString()

                val intent = Intent(this, AppLockActivity::class.java)
                intent.putExtra("isPaymentFlow", true)
                intent.putExtra("amount", String.format("%.2f", amount))
                intent.putExtra("receiver", receiverId)
                intent.putExtra("transactionId", transactionId)
                intent.putExtra("timestamp", timestamp)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

