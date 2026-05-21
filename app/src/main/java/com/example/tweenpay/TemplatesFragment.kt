package com.example.tweenpay

import android.app.AlertDialog
import android.content.Intent
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tweenpay.databinding.FragmentTemplatesBinding

class TemplatesFragment : Fragment() {

    private var _binding: FragmentTemplatesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTemplatesBinding.inflate(inflater, container, false)
        setupTemplates()
        return binding.root
    }

    private fun setupTemplates() {
        val prefs = requireContext().getSharedPreferences("TweenPayTemplates", android.content.Context.MODE_PRIVATE)
        val templates = listOf(
            PaymentTemplate("Rent", prefs.getFloat("Rent", 0f).toDouble()),
            PaymentTemplate("Food", prefs.getFloat("Food", 0f).toDouble()),
            PaymentTemplate("Groceries", prefs.getFloat("Groceries", 0f).toDouble()),
            PaymentTemplate("Transport", prefs.getFloat("Transport", 0f).toDouble()),
            PaymentTemplate("Entertainment", prefs.getFloat("Entertainment", 0f).toDouble())
        )

        val adapter = TemplateAdapter(
            items = templates,
            onAmountChanged = {
                val total = templates.sumOf { it.amount }
                binding.tvTemplateTotal.text = "Total Planned: ₹%.2f".format(total)
            },
            onTemplateClicked = { template ->
                if (template.amount <= 0.0) {
                    Toast.makeText(requireContext(), "Set an amount for ${template.title} first", Toast.LENGTH_SHORT).show()
                } else {
                    showQuickPayDialog(template)
                }
            }
        )

        binding.templateRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.templateRecyclerView.adapter = adapter
        binding.tvTemplateTotal.text = "Total Planned: ₹%.2f".format(templates.sumOf { it.amount })

        binding.btnSaveTemplates.setOnClickListener {
            val editor = prefs.edit()
            templates.forEach { template ->
                editor.putFloat(template.title, template.amount.toFloat())
            }
            editor.apply()
            Toast.makeText(requireContext(), "Templates saved", Toast.LENGTH_SHORT).show()
        }

        setupGoalJars()
        setupFinEd()
    }

    private fun showQuickPayDialog(template: PaymentTemplate) {
        val input = EditText(requireContext())
        input.hint = "Enter recipient TweenPay ID"

        AlertDialog.Builder(requireContext())
            .setTitle("Quick Pay: ${template.title}")
            .setView(input)
            .setPositiveButton("Continue") { _, _ ->
                val receiverId = input.text.toString().trim()
                if (receiverId.isEmpty()) {
                    Toast.makeText(requireContext(), "Receiver ID is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val intent = Intent(requireContext(), PaymentActivity::class.java).apply {
                    putExtra("TWEENPAY_ID", receiverId)
                    putExtra("amount", "%.2f".format(template.amount))
                }
                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupGoalJars() {
        updateGoalUI()
        binding.btnAddGoalContribution.setOnClickListener {
            val context = requireContext()
            val prefs = context.getSharedPreferences("TweenPayGoals", Context.MODE_PRIVATE)
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 20, 40, 10)
            }
            val goalEt = EditText(context).apply { hint = "Goal name: phone/trip/gift" }
            val amountEt = EditText(context).apply { hint = "Amount to add" }
            container.addView(goalEt)
            container.addView(amountEt)

            AlertDialog.Builder(context)
                .setTitle("Add Contribution")
                .setView(container)
                .setPositiveButton("Add") { _, _ ->
                    val goal = goalEt.text.toString().trim().lowercase()
                    val amount = amountEt.text.toString().toIntOrNull()
                    if (amount == null || amount <= 0) {
                        Toast.makeText(context, "Enter valid amount", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    val key = when (goal) {
                        "phone" -> "goal_phone"
                        "trip" -> "goal_trip"
                        "gift", "gifts" -> "goal_gift"
                        else -> null
                    }
                    if (key == null) {
                        Toast.makeText(context, "Goal must be phone, trip, or gift", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    val current = prefs.getInt(key, 0)
                    prefs.edit().putInt(key, current + amount).apply()
                    updateGoalUI()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun updateGoalUI() {
        val prefs = requireContext().getSharedPreferences("TweenPayGoals", Context.MODE_PRIVATE)
        val phone = prefs.getInt("goal_phone", 0).coerceAtMost(20000)
        val trip = prefs.getInt("goal_trip", 0).coerceAtMost(10000)
        val gift = prefs.getInt("goal_gift", 0).coerceAtMost(5000)

        binding.pbGoalPhone.progress = phone
        binding.pbGoalTrip.progress = trip
        binding.pbGoalGift.progress = gift

        binding.tvGoalPhone.text = "Phone: ₹$phone / ₹20000"
        binding.tvGoalTrip.text = "Trip: ₹$trip / ₹10000"
        binding.tvGoalGift.text = "Gifts: ₹$gift / ₹5000"
    }

    private fun setupFinEd() {
        val prefs = requireContext().getSharedPreferences("TweenPayFinEd", Context.MODE_PRIVATE)
        updateLearningStreak()

        val completeLesson: (String) -> Unit = { lessonKey ->
            prefs.edit().putBoolean("lesson_$lessonKey", true).apply()
            val streak = prefs.getInt("streak_days", 0) + 1
            prefs.edit().putInt("streak_days", streak).apply()
            updateLearningStreak()
            Toast.makeText(requireContext(), "Lesson complete! +1 streak day", Toast.LENGTH_SHORT).show()
        }

        binding.btnLessonBudget.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Smart Budgeting")
                .setMessage("50/30/20 rule: 50% needs, 30% wants, 20% savings. Track daily spends before buying non-essentials.")
                .setPositiveButton("Mark Complete") { _, _ -> completeLesson("budget") }
                .setNegativeButton("Close", null)
                .show()
        }

        binding.btnLessonScam.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Scam Safety")
                .setMessage("Never share OTP/PIN. Verify QR receiver name before paying. Ignore urgent reward/lottery links.")
                .setPositiveButton("Mark Complete") { _, _ -> completeLesson("scam") }
                .setNegativeButton("Close", null)
                .show()
        }

        binding.btnLessonSaving.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Saving Habits")
                .setMessage("Set auto goals and save small amounts daily. Celebrate consistency, not just big deposits.")
                .setPositiveButton("Mark Complete") { _, _ -> completeLesson("saving") }
                .setNegativeButton("Close", null)
                .show()
        }
    }

    private fun updateLearningStreak() {
        val prefs = requireContext().getSharedPreferences("TweenPayFinEd", Context.MODE_PRIVATE)
        val streak = prefs.getInt("streak_days", 0)
        binding.tvLearningStreak.text = "Learning streak: $streak days"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
