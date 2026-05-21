package com.example.tweenpay

import android.graphics.drawable.AnimatedVectorDrawable
import android.media.MediaPlayer
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class TransactionSuccessActivity : AppCompatActivity() {

    private lateinit var mediaPlayer: MediaPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_transaction_success)

        val tvAmount: TextView = findViewById(R.id.tvAmount)
        val tvReceiver: TextView = findViewById(R.id.tvReceiver)
        val tvTransactionId: TextView = findViewById(R.id.tvTransactionId)
        val tvTimestamp: TextView = findViewById(R.id.tvTimestamp)
        val imgCheckmark: ImageView = findViewById(R.id.imgCheckmark)
        val btnDone: Button = findViewById(R.id.btnDone)

        val amount = intent.getStringExtra("amount") ?: "0"
        val receiver = intent.getStringExtra("receiver") ?: "Unknown"
        val transactionId = intent.getStringExtra("transactionId") ?: "-"
        val timestamp = intent.getStringExtra("timestamp") ?: "-"

        tvAmount.text = "₹$amount"
        tvReceiver.text = "To: $receiver"
        tvTransactionId.text = "Txn ID: $transactionId"
        tvTimestamp.text = "Date: $timestamp"

        val avd = imgCheckmark.drawable as? AnimatedVectorDrawable
        avd?.start()

        mediaPlayer = MediaPlayer.create(this, R.raw.success_sound)
        mediaPlayer.start()

        btnDone.setOnClickListener {
            mediaPlayer.release()
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::mediaPlayer.isInitialized && mediaPlayer.isPlaying) {
            mediaPlayer.stop()
            mediaPlayer.release()
        }
    }
}
