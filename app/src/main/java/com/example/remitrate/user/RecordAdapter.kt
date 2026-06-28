package com.example.remitrate.user.trade

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R

class RecordAdapter(
    private var records: List<Record>,
    private val onItemClick: (Record) -> Unit
) : RecyclerView.Adapter<RecordAdapter.RecordViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_record, parent, false)
        return RecordViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        val record = records[position]

        holder.tvIcon.text = record.icon
        holder.tvTitle.text = record.title
        holder.tvDetail.text = record.detail
        holder.tvAmount.text = record.amount
        holder.tvResult.text = record.result
        holder.tvTime.text = record.time
        holder.tvStatus.text = record.status

        // 设置状态颜色
        when (record.status) {
            "成功" -> {
                holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.success_color))
                holder.tvStatus.background = ContextCompat.getDrawable(holder.itemView.context, R.drawable.bg_status_success)
            }
            "处理中" -> {
                holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.warning_color))
                holder.tvStatus.background = ContextCompat.getDrawable(holder.itemView.context, R.drawable.bg_status_processing)
            }
            "失败" -> {
                holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.error_color))
                holder.tvStatus.background = ContextCompat.getDrawable(holder.itemView.context, R.drawable.bg_status_failed)
            }
        }

        holder.itemView.setOnClickListener {
            onItemClick(record)
        }
    }

    override fun getItemCount(): Int = records.size

    fun updateData(newRecords: List<Record>) {
        records = newRecords
        notifyDataSetChanged()
    }

    class RecordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        val tvDetail: TextView = itemView.findViewById(R.id.tv_detail)
        val tvAmount: TextView = itemView.findViewById(R.id.tv_amount)
        val tvResult: TextView = itemView.findViewById(R.id.tv_result)
        val tvTime: TextView = itemView.findViewById(R.id.tv_time)
        val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
    }
}