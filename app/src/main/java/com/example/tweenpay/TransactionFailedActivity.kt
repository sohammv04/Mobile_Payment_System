package com.example.tweenpay

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class TransactionFailedActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_transaction_failed)

        val reason = intent.getStringExtra("reason") ?: "Unknown issue"
        val transactionId = intent.getStringExtra("transactionId") ?: "-"
        val receiver = intent.getStringExtra("receiver")
        val amount = intent.getStringExtra("amount")

        findViewById<TextView>(R.id.tvFailedReason).text = "Reason: $reason"
        findViewById<TextView>(R.id.tvFailedTxnId).text = "Txn ID: $transactionId"

        findViewById<Button>(R.id.btnRetryPayment).setOnClickListener {
            val retryIntent = Intent(this, PaymentActivity::class.java).apply {
                putExtra("TWEENPAY_ID", receiver)
                putExtra("amount", amount)
            }
            startActivity(retryIntent)
            finish()
        }

        findViewById<Button>(R.id.btnBackHome).setOnClickListener {
            val homeIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(homeIntent)
            finish()
        }
    }
}