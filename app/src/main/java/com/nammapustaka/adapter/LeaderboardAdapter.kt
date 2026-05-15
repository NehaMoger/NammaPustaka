package com.nammapustaka.adapter

import android.view.*
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nammapustaka.data.database.StudentPages
import com.nammapustaka.databinding.ItemLeaderboardBinding

class LeaderboardAdapter : ListAdapter<StudentPages, LeaderboardAdapter.VH>(DIFF) {

    inner class VH(val b: ItemLeaderboardBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(sp: StudentPages, pos: Int) {
            b.tvRank.text = "#${pos + 1}"
            b.tvStudentName.text = sp.studentName
            b.tvPages.text = "${sp.totalPages} pages"
            b.tvRank.setTextColor(when (pos) {
                0 -> android.graphics.Color.parseColor("#FFD700")
                1 -> android.graphics.Color.parseColor("#C0C0C0")
                2 -> android.graphics.Color.parseColor("#CD7F32")
                else -> android.graphics.Color.parseColor("#455A64")
            })
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemLeaderboardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), position)

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<StudentPages>() {
            override fun areItemsTheSame(a: StudentPages, b: StudentPages) = a.studentName == b.studentName
            override fun areContentsTheSame(a: StudentPages, b: StudentPages) = a == b
        }
    }
}
