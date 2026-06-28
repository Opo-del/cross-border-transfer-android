package com.example.remitrate.admin

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import com.google.android.material.tabs.TabLayout
import org.json.JSONObject
import android.widget.RadioGroup

class AdminNotificationFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var rvNotifications: RecyclerView
    private lateinit var llEmpty: LinearLayout
    private lateinit var tvTotal: TextView
    private lateinit var tvUnread: TextView
    private lateinit var tvRead: TextView
    private lateinit var tvToday: TextView
    private lateinit var tabLayout: TabLayout
    private lateinit var etSearch: EditText
    private lateinit var tvSearch: TextView

    private lateinit var adapter: AdminNotificationAdapter
    private var allNotifications = mutableListOf<JSONObject>()
    private var filteredNotifications = mutableListOf<JSONObject>()

    private var currentTab = 0
    private var searchKeyword = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_admin_notification, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        initViews(view)
        setupListeners(view)
        setupTabLayout()
        loadNotifications()
    }

    private fun initViews(view: View) {
        rvNotifications = view.findViewById(R.id.rv_notifications)
        llEmpty = view.findViewById(R.id.ll_empty)
        tvTotal = view.findViewById(R.id.tv_total)
        tvUnread = view.findViewById(R.id.tv_unread)
        tvRead = view.findViewById(R.id.tv_read)
        tvToday = view.findViewById(R.id.tv_today)
        tabLayout = view.findViewById(R.id.tab_layout)
        etSearch = view.findViewById(R.id.et_search)
        tvSearch = view.findViewById(R.id.tv_search)

        rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminNotificationAdapter(
            filteredNotifications,
            { notification -> markAsRead(notification) },
            { notification -> showDeleteDialog(notification) },
            { notification -> showNotificationDetail(notification) }
        )
        rvNotifications.adapter = adapter

        // 发送通知
        view.findViewById<TextView>(R.id.tv_send).setOnClickListener {
            showSendDialog()
        }
    }

    private fun setupTabLayout() {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                filterNotifications()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupListeners(view: View) {
        tvSearch.setOnClickListener {
            searchKeyword = etSearch.text.toString().trim()
            filterNotifications()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchKeyword = s.toString().trim()
                filterNotifications()
            }
        })
    }

    private fun loadNotifications() {
        apiClient.getAllNotifications { success, message, notifications ->
            requireActivity().runOnUiThread {
                if (success && notifications != null) {
                    allNotifications.clear()
                    allNotifications.addAll(notifications)
                    filterNotifications()
                    updateStatistics()
                } else {
                    Toast.makeText(requireContext(), "获取通知失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun filterNotifications() {
        filteredNotifications.clear()

        val keyword = searchKeyword.lowercase()
        val typeFilter = when (currentTab) {
            1 -> "system"
            2 -> "activity"
            3 -> "rate_alert"
            else -> null
        }

        filteredNotifications.addAll(allNotifications.filter { notification ->
            val type = notification.optString("type", "system")
            val typeMatch = typeFilter == null || type == typeFilter

            val title = notification.optString("title", "").lowercase()
            val content = notification.optString("content", "").lowercase()
            val keywordMatch = keyword.isEmpty() || title.contains(keyword) || content.contains(keyword)

            typeMatch && keywordMatch
        })

        adapter.updateData(filteredNotifications)
        updateEmptyState()
    }

    private fun updateStatistics() {
        val total = allNotifications.size
        val unread = allNotifications.count { !it.optBoolean("is_read", false) }
        val read = allNotifications.count { it.optBoolean("is_read", false) }
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())
        val today = allNotifications.count { notification ->
            val createdAt = notification.optString("created_at", "")
            createdAt.startsWith(todayStr)
        }

        tvTotal.text = total.toString()
        tvUnread.text = unread.toString()
        tvRead.text = read.toString()
        tvToday.text = today.toString()
    }

    private fun updateEmptyState() {
        if (filteredNotifications.isEmpty()) {
            rvNotifications.visibility = View.GONE
            llEmpty.visibility = View.VISIBLE
        } else {
            rvNotifications.visibility = View.VISIBLE
            llEmpty.visibility = View.GONE
        }
    }

    private fun showSendDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_send_notification, null)

        val etTitle = dialogView.findViewById<EditText>(R.id.et_title)
        val etContent = dialogView.findViewById<EditText>(R.id.et_content)
        val rgType = dialogView.findViewById<RadioGroup>(R.id.rg_type)
        val btnSend = dialogView.findViewById<TextView>(R.id.btn_send)

        val dialog = android.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnSend.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val content = etContent.text.toString().trim()

            if (title.isEmpty() || content.isEmpty()) {
                Toast.makeText(requireContext(), "请填写标题和内容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val type = when (rgType.checkedRadioButtonId) {
                R.id.rb_system -> "system"
                R.id.rb_activity -> "activity"
                R.id.rb_rate_alert -> "rate_alert"
                else -> "system"
            }

            sendNotification(title, content, type, dialog)
        }

        dialog.show()
    }

    private fun sendNotification(title: String, content: String, type: String, dialog: android.app.AlertDialog) {
        apiClient.sendNotification(title, content, type) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "✅ 通知发送成功", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadNotifications()
                } else {
                    Toast.makeText(requireContext(), "发送失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun markAsRead(notification: JSONObject) {
        val notificationId = notification.optInt("id")
        apiClient.markNotificationRead(notificationId) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "已标记为已读", Toast.LENGTH_SHORT).show()
                    loadNotifications()
                } else {
                    Toast.makeText(requireContext(), "操作失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showDeleteDialog(notification: JSONObject) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("删除通知")
            .setMessage("确定要删除这条通知吗？")
            .setPositiveButton("删除") { _, _ ->
                deleteNotification(notification)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun deleteNotification(notification: JSONObject) {
        val notificationId = notification.optInt("id")
        apiClient.deleteNotification(notificationId) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "删除成功", Toast.LENGTH_SHORT).show()
                    loadNotifications()
                } else {
                    Toast.makeText(requireContext(), "删除失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showNotificationDetail(notification: JSONObject) {
        val title = notification.optString("title", "")
        val content = notification.optString("content", "")
        val createdAt = notification.optString("created_at", "")
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage("$content\n\n发送时间：$timeStr")
            .setPositiveButton("关闭", null)
            .show()
    }
}