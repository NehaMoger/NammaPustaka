package com.nammapustaka.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nammapustaka.databinding.ItemHistoryBinding
import com.nammapustaka.data.model.Transaction
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class HistoryAdapter : ListAdapter<Transaction, HistoryAdapter.HistoryViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class HistoryViewHolder(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        private val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        fun bind(item: Transaction) {
            binding.tvBookTitle.text = item.bookTitle
            binding.tvStudentName.text = "Borrowed by: ${item.studentName}"
            binding.tvBorrowDate.text = sdf.format(Date(item.issueDate))
            
            if (item.isReturned && item.returnDate != null) {
                binding.tvReturnDate.text = sdf.format(Date(item.returnDate))
                val diff = item.returnDate - item.issueDate
                val days = TimeUnit.MILLISECONDS.toDays(diff)
                binding.tvDuration.text = "Duration: $days days"
                binding.chipStatus.text = "Returned"
                binding.chipStatus.setChipBackgroundColorResource(android.R.color.transparent)
            } else {
                binding.tvReturnDate.text = "Pending"
                val diff = System.currentTimeMillis() - item.issueDate
                val days = TimeUnit.MILLISECONDS.toDays(diff)
                binding.tvDuration.text = "Currently reading ($days days)"
                binding.chipStatus.text = "Active"
                binding.chipStatus.setChipBackgroundColorResource(android.R.color.holo_orange_light)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Transaction>() {
        override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction) = oldItem == newItem
    }
}
