package com.example.tweenpay

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tweenpay.databinding.FragmentHomeBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private var isBalanceVisible = false
    private var actualBalance = 0.0
    private var timelineAdapter: TransactionTimelineAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)

        setupListeners()
        fetchWalletBalance()
        setupTimeline()
        fetchTimelineTransactions()

        return binding.root
    }

    private fun setupListeners() {



        // Scan & Pay
        binding.btnScanPay.setOnClickListener {
            val intent = Intent(requireContext(), ScanActivity::class.java)
            startActivity(intent)
        }

        // Search Pay button
        binding.btnSearchPay.setOnClickListener {
            val enteredId = binding.etSearchUser.text.toString().trim()
            if (enteredId.isNotEmpty()) {
                val intent = Intent(requireContext(), PaymentActivity::class.java)
                intent.putExtra("TWEENPAY_ID", enteredId)
                startActivity(intent)
            } else {
                Toast.makeText(requireContext(), "Please enter a valid ID", Toast.LENGTH_SHORT).show()
            }
        }

        // Eye toggle
        binding.ivEyeToggle.setOnClickListener {
            isBalanceVisible = !isBalanceVisible
            updateBalanceVisibility()
        }

        binding.btnSplitBill.setOnClickListener {
            showSplitBillDialog()
        }

        binding.btnRequestMoney.setOnClickListener {
            showPocketMoneyRequestDialog()
        }
    }

    private fun showManualIdDialog() {
        val editText = EditText(requireContext())
        editText.hint = "Enter TweenPay ID"

        AlertDialog.Builder(requireContext())
            .setTitle("Enter Recipient's TweenPay ID")
            .setView(editText)
            .setPositiveButton("Proceed") { _, _ ->
                val tweenPayId = editText.text.toString().trim()
                if (tweenPayId.isNotEmpty()) {
                    val intent = Intent(requireContext(), PaymentActivity::class.java)
                    intent.putExtra("TWEENPAY_ID", tweenPayId)
                    startActivity(intent)
                } else {
                    Toast.makeText(requireContext(), "ID cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun fetchWalletBalance() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val walletRef = FirebaseDatabase.getInstance().getReference("Users").child(userId)
        walletRef.child("walletBalance").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                actualBalance = snapshot.getValue(Double::class.java) ?: 0.0
                updateBalanceVisibility()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Failed to fetch balance", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setupTimeline() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        timelineAdapter = TransactionTimelineAdapter(userId)
        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentTransactions.adapter = timelineAdapter
    }

    private fun fetchTimelineTransactions() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val txnRef = FirebaseDatabase.getInstance().getReference("Transactions")
        val merged = mutableMapOf<String, TimelineTransaction>()

        val applyList = {
            val sorted = merged.values.sortedByDescending { it.timestamp }.take(12)
            timelineAdapter?.submitList(sorted)
        }

        txnRef.orderByChild("senderId").equalTo(userId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val amount = child.child("amount").getValue(Double::class.java) ?: 0.0
                        val senderId = child.child("senderId").getValue(String::class.java) ?: ""
                        val receiverId = child.child("receiverId").getValue(String::class.java) ?: ""
                        val timestamp = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        merged[child.key ?: "$senderId-$timestamp"] =
                            TimelineTransaction(amount, senderId, receiverId, timestamp)
                    }
                    applyList()
                }

                override fun onCancelled(error: DatabaseError) = Unit
            })

        txnRef.orderByChild("receiverId").equalTo(userId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val amount = child.child("amount").getValue(Double::class.java) ?: 0.0
                        val senderId = child.child("senderId").getValue(String::class.java) ?: ""
                        val receiverId = child.child("receiverId").getValue(String::class.java) ?: ""
                        val timestamp = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        merged[child.key ?: "$receiverId-$timestamp"] =
                            TimelineTransaction(amount, senderId, receiverId, timestamp)
                    }
                    applyList()
                }

                override fun onCancelled(error: DatabaseError) = Unit
            })
    }

    private fun showSplitBillDialog() {
        val context = requireContext()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val totalEt = EditText(context).apply { hint = "Total amount" }
        val friendsEt = EditText(context).apply { hint = "Number of friends (including you)" }
        container.addView(totalEt)
        container.addView(friendsEt)

        AlertDialog.Builder(context)
            .setTitle("Split Bill")
            .setView(container)
            .setPositiveButton("Calculate") { _, _ ->
                val total = totalEt.text.toString().toDoubleOrNull()
                val people = friendsEt.text.toString().toIntOrNull()
                if (total == null || total <= 0 || people == null || people <= 0) {
                    Toast.makeText(context, "Enter valid values", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val each = total / people
                Toast.makeText(context, "Each person pays ₹%.2f".format(each), Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPocketMoneyRequestDialog() {
        val context = requireContext()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val parentIdEt = EditText(context).apply { hint = "Parent TweenPay ID" }
        val amountEt = EditText(context).apply { hint = "Requested amount" }
        container.addView(parentIdEt)
        container.addView(amountEt)

        AlertDialog.Builder(context)
            .setTitle("Request Pocket Money")
            .setView(container)
            .setPositiveButton("Send Request") { _, _ ->
                val parentId = parentIdEt.text.toString().trim()
                val amount = amountEt.text.toString().toDoubleOrNull()
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@setPositiveButton
                val note = binding.etEmojiNote.text.toString().trim()

                if (parentId.isEmpty() || amount == null || amount <= 0) {
                    Toast.makeText(context, "Enter valid request details", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val request = mapOf(
                    "requesterId" to uid,
                    "parentTweenPayId" to parentId,
                    "amount" to amount,
                    "note" to note,
                    "status" to "pending",
                    "timestamp" to System.currentTimeMillis()
                )
                FirebaseDatabase.getInstance().getReference("MoneyRequests")
                    .push()
                    .setValue(request)
                    .addOnSuccessListener {
                        Toast.makeText(context, "Request sent", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Failed to send request", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateBalanceVisibility() {
        if (isBalanceVisible) {
            binding.tvWalletBalance.text = "₹ %.2f".format(actualBalance)
            binding.ivEyeToggle.setImageResource(R.drawable.ic_eye_open)
        } else {
            binding.tvWalletBalance.text = "₹ ****"
            binding.ivEyeToggle.setImageResource(R.drawable.ic_eye_closed)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        timelineAdapter = null
        _binding = null
    }
}
