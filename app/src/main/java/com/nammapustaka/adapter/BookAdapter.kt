package com.nammapustaka.adapter

import android.graphics.Color
import android.view.*
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.nammapustaka.R
import com.nammapustaka.databinding.ItemBookBinding
import com.nammapustaka.data.model.Book
import com.nammapustaka.data.model.BookCatalogItem

class BookAdapter(private val onClick: (Book) -> Unit) : ListAdapter<BookCatalogItem, BookAdapter.VH>(DIFF) {

    inner class VH(val b: ItemBookBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: BookCatalogItem) {
            val book = item.book
            b.tvBookTitle.text = book.title
            b.tvBookAuthor.text = book.author
            b.tvBookCategory.text = book.category
            
            Glide.with(b.root.context)
                .load(book.coverImageUri)
                .placeholder(R.drawable.ic_book_placeholder)
                .error(R.drawable.ic_book_placeholder)
                .into(b.ivCover)

            b.tvStatus.text = "Available: ${item.availableCopies}/${item.totalCopies}"
            
            val statusColor = if (item.availableCopies > 0) {
                Color.parseColor("#2E7D32") // Green
            } else {
                Color.parseColor("#D32F2F") // Red
            }
            b.tvStatus.setTextColor(statusColor)

            // Hide overdue warning for catalog view as it's grouped
            b.tvOverdueWarning.visibility = View.GONE

            b.root.setOnClickListener { onClick(book) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemBookBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<BookCatalogItem>() {
            override fun areItemsTheSame(a: BookCatalogItem, b: BookCatalogItem) = 
                a.book.title == b.book.title && a.book.author == b.book.author
            override fun areContentsTheSame(a: BookCatalogItem, b: BookCatalogItem) = a == b
        }
    }
}
