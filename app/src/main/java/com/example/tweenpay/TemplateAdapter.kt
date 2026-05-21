package com.example.tweenpay

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tweenpay.databinding.ItemTemplateBinding

data class PaymentTemplate(
    val title: String,
    var amount: Double = 0.0
)

class TemplateAdapter(
    private val items: List<PaymentTemplate>,
    private val onAmountChanged: () -> Unit,
    private val onTemplateClicked: (PaymentTemplate) -> Unit
) : RecyclerView.Adapter<TemplateAdapter.TemplateViewHolder>() {

    inner class TemplateViewHolder(private val binding: ItemTemplateBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(template: PaymentTemplate) {
            binding.templateTitle.text = template.title
            binding.root.setOnClickListener { onTemplateClicked(template) }

            val currentText = if (template.amount > 0) "%.2f".format(template.amount) else ""
            if (binding.templateAmount.text.toString() != currentText) {
                binding.templateAmount.setText(currentText)
            }

            binding.templateAmount.setTag(R.id.templateAmount, null)
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

                override fun afterTextChanged(s: Editable?) {
                    template.amount = s?.toString()?.toDoubleOrNull() ?: 0.0
                    onAmountChanged()
                }
            }
            binding.templateAmount.addTextChangedListener(watcher)
            binding.templateAmount.setTag(R.id.templateAmount, watcher)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TemplateViewHolder {
        val binding = ItemTemplateBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TemplateViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TemplateViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: TemplateViewHolder) {
        val watcher = holder.itemView.findViewById<android.widget.EditText>(R.id.templateAmount)
            .getTag(R.id.templateAmount) as? TextWatcher
        if (watcher != null) {
            holder.itemView.findViewById<android.widget.EditText>(R.id.templateAmount)
                .removeTextChangedListener(watcher)
        }
        super.onViewRecycled(holder)
    }
}
