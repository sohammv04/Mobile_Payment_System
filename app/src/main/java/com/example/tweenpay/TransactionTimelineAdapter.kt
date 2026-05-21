package com.example.tweenpay

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tweenpay.databinding.ItemTransactionTimelineBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TimelineTransaction(
    val amount: Double,
    val senderId: String,
    val receiverId: String,
    val timestamp: Long
)

class TransactionTimelineAdapter(
    private val currentUserId: String
) : RecyclerView.Adapter<TransactionTimelineAdapter.TxnViewHolder>() {

    private val items = mutableListOf<TimelineTransaction>()

    inner class TxnViewHolder(private val binding: ItemTransactionTimelineBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: TimelineTransaction) {
            val isSent = item.senderId == currentUserId
            binding.tvTxnDirection.text = if (isSent) "Sent" else "Received"
            binding.tvTxnAmount.text = if (isSent) "- ₹%.2f".format(item.amount) else "+ ₹%.2f".format(item.amount)
            val counterparty = if (isSent) item.receiverId else item.senderId
            binding.tvTxnCounterparty.text = "With: $counterparty"
            binding.tvTxnTime.text = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                .format(Date(item.timestamp))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TxnViewHolder {
        val binding = ItemTransactionTimelineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TxnViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TxnViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<TimelineTransaction>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
