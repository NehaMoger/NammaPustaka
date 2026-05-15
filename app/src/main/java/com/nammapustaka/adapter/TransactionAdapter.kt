package com.nammapustaka.adapter

import android.graphics.Color
import android.view.*
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nammapustaka.databinding.ItemTransactionBinding
import com.nammapustaka.data.model.Transaction
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter(
    private var isTeacher: Boolean = false,
    private val onReturn: (Transaction) -> Unit
) : ListAdapter<Transaction, TransactionAdapter.VH>(DIFF) {

    fun updateRole(teacher: Boolean) {
        isTeacher = teacher
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(tx: Transaction) {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            b.tvTxBook.text = tx.bookTitle
            b.tvTxStudent.text = "${tx.studentName} | Class: ${tx.studentClass}"
            b.tvTxIssued.text = sdf.format(Date(tx.issueDate))
            b.tvTxDue.text = sdf.format(Date(tx.dueDate))
            
            if (tx.isReturned && tx.returnDate != null) {
                b.tvTxReturned.visibility = View.VISIBLE
                b.tvTxReturned.text = "✓ Returned: ${sdf.format(Date(tx.returnDate))}"
            } else {
                b.tvTxReturned.visibility = View.GONE
            }

            val now = System.currentTimeMillis()
            val overdue = !tx.isReturned && tx.dueDate < now
            
            // Fine calculation: Rs. 1.5 per day
            val currentFine = if (overdue) {
                val diff = now - tx.dueDate
                val days = (diff / (1000 * 60 * 60 * 24)).toInt()
                if (days > 0) days * 1.5 else 0.0
            } else if (tx.isReturned) {
                tx.fineAmount
            } else {
                0.0
            }

            b.tvTxStatus.text = when {
                tx.isReturned -> "Returned"
                overdue -> "OVERDUE"
                else -> "Active"
            }

            // Material 3 styling logic
            val statusColor = when {
                tx.isReturned -> Color.parseColor("#2E7D32") // Success green
                overdue -> Color.parseColor("#B00020") // Error red
                else -> Color.parseColor("#0056D2") // Primary blue
            }
            
            b.tvTxStatus.setTextColor(statusColor)
            b.tvTxStatus.setChipBackgroundColorResource(android.R.color.transparent)
            b.tvTxStatus.chipStrokeColor = android.content.res.ColorStateList.valueOf(statusColor)
            
            // Show overdue warning or fine if applicable
            val showFine = currentFine > 0
            b.cvOverdueWarning.isVisible = overdue || (tx.isReturned && tx.fineAmount > 0)
            
            if (overdue) {
                b.tvTxDue.setTextColor(Color.parseColor("#B00020"))
                val diff = now - tx.dueDate
                val days = (diff / (1000 * 60 * 60 * 24)).toInt()
                b.tvOverdueWarning.text = if (days > 0) "OVERDUE BY $days DAYS" else "OVERDUE TODAY"
                b.tvFineAmount.text = "Estimated Fine: Rs. ${String.format("%.2f", currentFine)}"
                b.tvFineAmount.visibility = if (currentFine > 0) View.VISIBLE else View.GONE
                
                b.root.setStrokeColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#B00020")))
                b.root.setCardBackgroundColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF0F0")))
            } else if (tx.isReturned && tx.fineAmount > 0) {
                b.tvOverdueWarning.text = "RETURNED LATE"
                b.tvFineAmount.text = "Fine Paid/Due: Rs. ${String.format("%.2f", tx.fineAmount)}"
                b.tvFineAmount.visibility = View.VISIBLE
                b.cvOverdueWarning.setCardBackgroundColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#F5F5F5")))
                b.tvOverdueWarning.setTextColor(Color.GRAY)
                b.tvFineAmount.setTextColor(Color.GRAY)
            } else {
                b.tvTxDue.setTextColor(Color.BLACK)
                b.root.setStrokeColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#E0E0E0")))
                b.root.setCardBackgroundColor(android.content.res.ColorStateList.valueOf(Color.WHITE))
            }

            // Only show return button if user is a teacher and transaction is not returned
            b.btnReturn.isVisible = isTeacher && !tx.isReturned
            b.btnReturn.setOnClickListener { onReturn(tx) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Transaction>() {
            override fun areItemsTheSame(a: Transaction, b: Transaction) = a.id == b.id
            override fun areContentsTheSame(a: Transaction, b: Transaction) = a == b
        }
    }
}
