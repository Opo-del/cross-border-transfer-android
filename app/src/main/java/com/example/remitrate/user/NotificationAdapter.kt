package com.example.remitrate.user.mine

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R

class NotificationAdapter(
    private var notifications: List<Notification>,
    private val onItemClick: (Notification) -> Unit,
    private val onItemLongClick: (Notification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    private val typeIcons = mapOf(
        "system" to "🔔",
        "activity" to "🎉",
        "rate_alert" to "📈"
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = notifications[position]

        val icon = typeIcons[notification.type] ?: "🔔"
        holder.tvIcon.text = icon
        holder.tvTitle.text = notification.title
        holder.tvContent.text = notification.content
        holder.tvTime.text = notification.time

        // 未读标记
        if (!notification.isRead) {
            holder.viewUnread.visibility = View.VISIBLE
        } else {
            holder.viewUnread.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onItemClick(notification)
        }

        holder.itemView.setOnLongClickListener {
            onItemLongClick(notification)
            true
        }
    }

    override fun getItemCount(): Int = notifications.size

    fun updateData(newNotifications: List<Notification>) {
        notifications = newNotifications
        notifyDataSetChanged()
    }

    class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        val tvContent: TextView = itemView.findViewById(R.id.tv_content)
        val tvTime: TextView = itemView.findViewById(R.id.tv_time)
        val viewUnread: View = itemView.findViewById(R.id.view_unread)
    }
}