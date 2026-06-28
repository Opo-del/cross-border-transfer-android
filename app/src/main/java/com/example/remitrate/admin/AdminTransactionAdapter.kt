package com.example.remitrate.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import org.json.JSONObject

class AdminTransactionAdapter(
    private var transactions: List<JSONObject>,
    private val onItemClick: (JSONObject) -> Unit,
    private val onDetailClick: (JSONObject) -> Unit,
    private val onProcessClick: (JSONObject) -> Unit  // 新增处理点击
) : RecyclerView.Adapter<AdminTransactionAdapter.TransactionViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val tx = transactions[position]

        val type = tx.optString("type")
        val username = tx.optString("username", "用户")
        val fromCurrency = tx.optString("from_currency")
        val toCurrency = tx.optString("to_currency")
        val fromAmount = tx.optDouble("from_amount")
        val status = tx.optString("status")
        val createdAt = tx.optString("created_at", "")

        // 图标和标题
        if (type == "exchange") {
            holder.tvIcon.text = "💱"
            holder.tvDetail.text = "$fromCurrency → $toCurrency"
        } else {
            holder.tvIcon.text = "✈️"
            val recipient = tx.optString("recipient_name", "")
            holder.tvDetail.text = if (recipient.isNotEmpty()) "汇款给: $recipient" else "$fromCurrency → $toCurrency"
        }

        holder.tvUsername.text = username

        // 金额
        val symbol = when (fromCurrency) {
            "CNY" -> "¥"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> ""
        }
        holder.tvAmount.text = String.format("%s%.0f", symbol, fromAmount)

        // 状态
        val statusText = when (status) {
            "completed" -> "✅ 成功"
            "processing" -> "⏳ 处理中"
            "pending" -> "📌 待处理"
            "failed" -> "❌ 失败"
            else -> status
        }
        holder.tvStatus.text = statusText

        val statusColor = when (status) {
            "completed" -> android.graphics.Color.parseColor("#4CAF50")
            "processing" -> android.graphics.Color.parseColor("#FF9800")
            "pending" -> android.graphics.Color.parseColor("#2196F3")
            "failed" -> android.graphics.Color.parseColor("#F44336")
            else -> android.graphics.Color.parseColor("#999999")
        }
        holder.tvStatus.setTextColor(statusColor)

        // 时间
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }
        holder.tvTime.text = timeStr

        // 显示/隐藏处理按钮（只有处理中的才显示）
        if (status == "processing" || status == "pending") {
            holder.tvProcessBtn.visibility = View.VISIBLE
        } else {
            holder.tvProcessBtn.visibility = View.GONE
        }

        // 点击查看详情按钮
        holder.tvDetailBtn.setOnClickListener {
            onDetailClick(tx)
        }

        // 点击处理按钮
        holder.tvProcessBtn.setOnClickListener {
            onProcessClick(tx)
        }

        // 点击整行也可以查看详情
        holder.itemView.setOnClickListener {
            onItemClick(tx)
        }
    }

    override fun getItemCount(): Int = transactions.size

    fun updateData(newTransactions: List<JSONObject>) {
        transactions = newTransactions
        notifyDataSetChanged()
    }

    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
        val tvUsername: TextView = itemView.findViewById(R.id.tv_username)
        val tvDetail: TextView = itemView.findViewById(R.id.tv_detail)
        val tvAmount: TextView = itemView.findViewById(R.id.tv_amount)
        val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
        val tvTime: TextView = itemView.findViewById(R.id.tv_time)
        val tvDetailBtn: TextView = itemView.findViewById(R.id.tv_detail_btn)
        val tvProcessBtn: TextView = itemView.findViewById(R.id.tv_process_btn)
    }
}