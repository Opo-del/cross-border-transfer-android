package com.example.remitrate.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import org.json.JSONObject

class AdminNotificationAdapter(
    private var notifications: List<JSONObject>,
    private val onMarkRead: (JSONObject) -> Unit,
    private val onDelete: (JSONObject) -> Unit,
    private val onItemClick: (JSONObject) -> Unit
) : RecyclerView.Adapter<AdminNotificationAdapter.NotificationViewHolder>() {

    private val typeIcons = mapOf(
        "system" to "🔔",
        "activity" to "🎉",
        "rate_alert" to "📈"
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = notifications[position]

        val type = notification.optString("type", "system")
        val title = notification.optString("title", "")
        val content = notification.optString("content", "")
        val isRead = notification.optBoolean("is_read", false)
        val createdAt = notification.optString("created_at", "")

        // 图标
        holder.tvIcon.text = typeIcons[type] ?: "🔔"

        // 标题
        holder.tvTitle.text = title

        // 内容
        holder.tvContent.text = content

        // 状态
        if (isRead) {
            holder.tvStatus.text = "已读"
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
        } else {
            holder.tvStatus.text = "未读"
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
        }

        // 时间
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }
        holder.tvTime.text = timeStr

        // 标为已读按钮（已读的不显示）
        if (isRead) {
            holder.tvMarkRead.visibility = View.GONE
        } else {
            holder.tvMarkRead.visibility = View.VISIBLE
        }

        holder.tvMarkRead.setOnClickListener {
            onMarkRead(notification)
        }

        holder.tvDelete.setOnClickListener {
            onDelete(notification)
        }

        holder.itemView.setOnClickListener {
            onItemClick(notification)
        }
    }

    override fun getItemCount(): Int = notifications.size

    fun updateData(newNotifications: List<JSONObject>) {
        notifications = newNotifications
        notifyDataSetChanged()
    }

    class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        val tvContent: TextView = itemView.findViewById(R.id.tv_content)
        val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
        val tvTime: TextView = itemView.findViewById(R.id.tv_time)
        val tvMarkRead: TextView = itemView.findViewById(R.id.tv_mark_read)
        val tvDelete: TextView = itemView.findViewById(R.id.tv_delete)
    }
}