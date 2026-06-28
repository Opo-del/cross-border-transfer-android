package com.example.remitrate.user

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import org.json.JSONObject

class HomeRecordAdapter(
    private var records: List<JSONObject>,
    private val onItemClick: (JSONObject) -> Unit
) : RecyclerView.Adapter<HomeRecordAdapter.RecordViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_home_record, parent, false)
        return RecordViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        val record = records[position]

        val type = record.optString("type")
        val fromCurrency = record.optString("from_currency")
        val toCurrency = record.optString("to_currency")
        val fromAmount = record.optDouble("from_amount")
        val status = record.optString("status")
        val createdAt = record.optString("created_at")

        // 设置标题和图标
        if (type == "exchange") {
            holder.tvIcon.text = "💱"
            holder.tvTitle.text = "货币兑换"
            holder.tvDetail.text = "$fromCurrency → $toCurrency"
        } else {
            holder.tvIcon.text = "✈️"
            holder.tvTitle.text = "境外汇款"
            val recipientName = record.optString("recipient_name")
            holder.tvDetail.text = "收款人: ${recipientName.take(10)}"
        }

        // 金额显示
        val symbol = when (fromCurrency) {
            "CNY" -> "¥"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> ""
        }
        holder.tvAmount.text = String.format("%s%.2f", symbol, fromAmount)

        // 状态显示
        val statusText = when (status) {
            "completed" -> "成功"
            "processing" -> "处理中"
            "pending" -> "待处理"
            "failed" -> "失败"
            else -> status
        }
        holder.tvStatus.text = statusText

        // 状态颜色
        when (status) {
            "completed" -> holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
            "processing" -> holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
            "failed" -> holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#F44336"))
            else -> holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#999999"))
        }

        // 时间
        val formattedTime = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }
        holder.tvTime.text = formattedTime

        holder.itemView.setOnClickListener {
            onItemClick(record)
        }
    }

    override fun getItemCount(): Int = records.size

    fun updateData(newRecords: List<JSONObject>) {
        records = newRecords
        notifyDataSetChanged()
    }

    class RecordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        val tvDetail: TextView = itemView.findViewById(R.id.tv_detail)
        val tvAmount: TextView = itemView.findViewById(R.id.tv_amount)
        val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
        val tvTime: TextView = itemView.findViewById(R.id.tv_time)
    }
}