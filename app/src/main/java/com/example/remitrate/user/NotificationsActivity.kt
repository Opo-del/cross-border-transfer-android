package com.example.remitrate.user.mine

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import org.json.JSONObject

class NotificationsActivity : AppCompatActivity() {

    private lateinit var apiClient: ApiClient
    private lateinit var rvNotifications: RecyclerView
    private lateinit var llEmpty: View
    private lateinit var tvMarkAll: TextView

    private lateinit var adapter: NotificationAdapter
    private var notifications = mutableListOf<Notification>()
    private var userId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        apiClient = ApiClient(this)

        val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
        userId = sharedPref.getInt("userId", 0)

        initViews()
        loadNotifications()
    }

    private fun initViews() {
        rvNotifications = findViewById(R.id.rv_notifications)
        llEmpty = findViewById(R.id.ll_empty)
        tvMarkAll = findViewById(R.id.tv_mark_all)

        findViewById<TextView>(R.id.iv_back).setOnClickListener {
            finish()
        }

        tvMarkAll.setOnClickListener {
            markAllAsRead()
        }

        rvNotifications.layoutManager = LinearLayoutManager(this)
        adapter = NotificationAdapter(
            notifications,
            { notification -> showNotificationDetail(notification) },
            { notification -> showDeleteDialog(notification) }
        )
        rvNotifications.adapter = adapter
    }

    private fun loadNotifications() {
        apiClient.getNotifications(userId) { success, message, data ->
            runOnUiThread {
                if (success && data != null) {
                    notifications.clear()
                    for (item in data) {
                        val notification = Notification(
                            id = item.optInt("id"),
                            title = item.optString("title"),
                            content = item.optString("content"),
                            type = item.optString("type"),
                            isRead = item.optBoolean("is_read"),
                            time = formatTime(item.optString("created_at"))
                        )
                        notifications.add(notification)
                    }
                    adapter.updateData(notifications)

                    if (notifications.isEmpty()) {
                        rvNotifications.visibility = View.GONE
                        llEmpty.visibility = View.VISIBLE
                    } else {
                        rvNotifications.visibility = View.VISIBLE
                        llEmpty.visibility = View.GONE
                    }
                } else {
                    Toast.makeText(this, "获取通知失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun formatTime(timeStr: String): String {
        return if (timeStr.length > 16) {
            timeStr.substring(0, 16).replace("T", " ")
        } else {
            timeStr
        }
    }

    private fun showNotificationDetail(notification: Notification) {
        // 标记为已读
        if (!notification.isRead) {
            apiClient.markNotificationRead(notification.id, userId) { _, _, _ -> }
        }

        AlertDialog.Builder(this)
            .setTitle(notification.title)
            .setMessage(notification.content)
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun showDeleteDialog(notification: Notification) {
        AlertDialog.Builder(this)
            .setTitle("删除通知")
            .setMessage("确定要删除这条通知吗？")
            .setPositiveButton("删除") { _, _ ->
                deleteNotification(notification)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun deleteNotification(notification: Notification) {
        apiClient.deleteNotification(notification.id, userId) { success, message, _ ->
            runOnUiThread {
                if (success) {
                    Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show()
                    loadNotifications()
                } else {
                    Toast.makeText(this, "删除失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun markAllAsRead() {
        apiClient.markAllNotificationsRead(userId) { success, message, _ ->
            runOnUiThread {
                if (success) {
                    Toast.makeText(this, "全部已读", Toast.LENGTH_SHORT).show()
                    loadNotifications()
                } else {
                    Toast.makeText(this, "操作失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}