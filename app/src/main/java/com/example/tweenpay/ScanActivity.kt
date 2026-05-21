package com.example.tweenpay

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView

class ScanActivity : AppCompatActivity() {

    private lateinit var barcodeView: DecoratedBarcodeView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan)

        barcodeView = findViewById(R.id.barcode_scanner)
        barcodeView.decodeContinuous(callback)
    }

    private val callback = object : BarcodeCallback {
        override fun barcodeResult(result: BarcodeResult?) {
            result?.text?.let { scannedId ->
                barcodeView.pause() // stop scanning

                if (scannedId.isNotEmpty()) {
                    val usersRef = FirebaseDatabase.getInstance().getReference("Users")
                    usersRef.orderByChild("tweenPayId").equalTo(scannedId)
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(snapshot: DataSnapshot) {
                                if (snapshot.exists()) {
                                    // Valid user, go to PaymentActivity
                                    val intent = Intent(this@ScanActivity, PaymentActivity::class.java)
                                    intent.putExtra("TWEENPAY_ID", scannedId)
                                    startActivity(intent)
                                    finish()
                                } else {
                                    Toast.makeText(this@ScanActivity, "Invalid TweenPay ID", Toast.LENGTH_SHORT).show()
                                    barcodeView.resume()
                                }
                            }

                            override fun onCancelled(error: DatabaseError) {
                                Toast.makeText(this@ScanActivity, "Database error", Toast.LENGTH_SHORT).show()
                                barcodeView.resume()
                            }
                        })
                } else {
                    Toast.makeText(this@ScanActivity, "Invalid QR Code", Toast.LENGTH_SHORT).show()
                    barcodeView.resume()
                }
            }
        }

        override fun possibleResultPoints(resultPoints: MutableList<com.google.zxing.ResultPoint>?) {}
    }

    override fun onResume() {
        super.onResume()
        barcodeView.resume()
    }

    override fun onPause() {
        super.onPause()
        barcodeView.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        barcodeView.pause()
    }
}
