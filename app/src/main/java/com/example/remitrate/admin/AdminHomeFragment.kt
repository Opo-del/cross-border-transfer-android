package com.example.remitrate.admin

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AdminHomeFragment : Fragment() {

    private lateinit var apiClient: ApiClient

    private lateinit var tvAdminName: TextView
//    private lateinit var tvUserCount: TextView
//    private lateinit var tvTodayOrders: TextView
//    private lateinit var tvTotalRemit: TextView
//    private lateinit var tvPending: TextView
    private lateinit var llTradeList: LinearLayout
    private lateinit var tvTradeStatus: TextView
    private lateinit var tvLastUpdate: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_admin_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        initViews(view)
        setupListeners(view)
        loadRecentTrades()
        updateLastUpdateTime()
    }

    private fun initViews(view: View) {
        tvAdminName = view.findViewById(R.id.tv_admin_name)
        llTradeList = view.findViewById(R.id.ll_trade_list)
        tvTradeStatus = view.findViewById(R.id.tv_trade_status)
        tvLastUpdate = view.findViewById(R.id.tv_last_update)

        val sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "管理员") ?: "管理员"
        tvAdminName.text = username

        // 问候语
        val tvGreeting = view.findViewById<TextView>(R.id.tv_greeting)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 0..5 -> "🌙 夜深了"
            in 6..8 -> "🌅 早上好"
            in 9..11 -> "☀️ 上午好"
            in 12..13 -> "🌤️ 中午好"
            in 14..17 -> "☀️ 下午好"
            in 18..20 -> "🌇 晚上好"
            else -> "🌙 晚上好"
        }
        tvGreeting.text = greeting
    }


    private fun setupListeners(view: View) {
        // 个人中心入口
        view.findViewById<TextView>(R.id.tv_profile_entry)?.setOnClickListener {
            val intent = Intent(requireContext(), AdminProfileActivity::class.java)
            startActivity(intent)
        }

        // 统计卡片点击 - 弹出对话框
        view.findViewById<LinearLayout>(R.id.stat_users)?.setOnClickListener {
            showUserListDialog()
        }

        view.findViewById<LinearLayout>(R.id.stat_orders)?.setOnClickListener {
            showTransactionListDialog("今日交易")
        }

        view.findViewById<LinearLayout>(R.id.stat_remit)?.setOnClickListener {
            showTransactionListDialog("总汇款")
        }

        view.findViewById<LinearLayout>(R.id.stat_pending)?.setOnClickListener {
            showTransactionListDialog("待处理")
        }

        // 快捷功能点击
        view.findViewById<LinearLayout>(R.id.quick_users)?.setOnClickListener {
            (activity as? AdminMainActivity)?.switchToFragment(R.id.nav_admin_users)
        }
        view.findViewById<LinearLayout>(R.id.quick_rates)?.setOnClickListener {
            (activity as? AdminMainActivity)?.switchToFragment(R.id.nav_admin_rates)
        }
        view.findViewById<LinearLayout>(R.id.quick_transactions)?.setOnClickListener {
            (activity as? AdminMainActivity)?.switchToFragment(R.id.nav_admin_transactions)
        }
        view.findViewById<LinearLayout>(R.id.quick_notifications)?.setOnClickListener {
            (activity as? AdminMainActivity)?.switchToFragment(R.id.nav_admin_notifications)
        }

        // 查看更多 → 跳转到交易监控页面
        view.findViewById<TextView>(R.id.tv_view_all)?.setOnClickListener {
            (activity as? AdminMainActivity)?.switchToFragment(R.id.nav_admin_transactions)
        }
    }

    private fun loadRecentTrades() {
        val userId = 0
        tvTradeStatus.text = "加载中..."
        tvTradeStatus.visibility = View.VISIBLE

        apiClient.getRecentTransactions(userId, 3) { success, message, transactions ->
            requireActivity().runOnUiThread {
                llTradeList.removeAllViews()

                if (success && transactions != null && transactions.isNotEmpty()) {
                    tvTradeStatus.visibility = View.GONE

                    for (tx in transactions) {
                        val itemView = createTradeItemView(tx)
                        llTradeList.addView(itemView)

                        val divider = View(requireContext())
                        divider.layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            1
                        )
                        divider.setBackgroundColor(requireContext().getColor(android.R.color.darker_gray))
                        divider.alpha = 0.3f
                        llTradeList.addView(divider)
                    }
                } else {
                    tvTradeStatus.text = "📭 暂无交易记录"
                    tvTradeStatus.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun createTradeItemView(tx: JSONObject): View {
        val context = requireContext()
        val inflater = LayoutInflater.from(context)
        val itemView = inflater.inflate(R.layout.item_admin_trade, null)

        val tvType = itemView.findViewById<TextView>(R.id.tv_type)
        val tvUsername = itemView.findViewById<TextView>(R.id.tv_username)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
        val tvTime = itemView.findViewById<TextView>(R.id.tv_time)

        val type = tx.optString("type")
        tvType.text = if (type == "exchange") " 兑换" else " 汇款"

        val username = tx.optString("username", "用户")
        tvUsername.text = username

        val fromAmount = tx.optDouble("from_amount")
        val fromCurrency = tx.optString("from_currency")
        tvAmount.text = String.format("%.0f %s", fromAmount, fromCurrency)

        val status = tx.optString("status")
        val statusText = when (status) {
            "completed" -> " 成功"
            "processing" -> " 处理中"
            "pending" -> " 待处理"
            "failed" -> " 失败"
            else -> " $status"
        }
        tvStatus.text = statusText

        val statusColor = when (status) {
            "completed" -> android.graphics.Color.parseColor("#4CAF50")
            "processing" -> android.graphics.Color.parseColor("#FF9800")
            "pending" -> android.graphics.Color.parseColor("#2196F3")
            "failed" -> android.graphics.Color.parseColor("#F44336")
            else -> android.graphics.Color.parseColor("#999999")
        }
        tvStatus.setTextColor(statusColor)

        val createdAt = tx.optString("created_at", "")
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }
        tvTime.text = timeStr

        return itemView
    }

    private fun updateLastUpdateTime() {
        val format = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        tvLastUpdate.text = format.format(Date())
    }

    private fun showUserListDialog() {
        apiClient.getAllUsers { success, message, users ->
            requireActivity().runOnUiThread {
                if (success && users != null && users.isNotEmpty()) {
                    // 构建格式化的用户列表
                    val items = users.map { user ->
                        val username = user.optString("username", "未知")
                        val phone = user.optString("phone", "未绑定")
                        val role = if (user.optString("role") == "admin") "👑 管理员" else "👤 用户"
                        val status = user.optString("status", "active")
                        val statusEmoji = if (status == "active") "🟢" else "🔴"
                        "$statusEmoji $role | $username | 📱 $phone"
                    }

                    val dialogView = LayoutInflater.from(requireContext())
                        .inflate(R.layout.dialog_user_list, null)
                    val tvTitle = dialogView.findViewById<TextView>(R.id.tv_title)
                    val rvUsers = dialogView.findViewById<RecyclerView>(R.id.rv_user_list)

                    tvTitle.text = "👥 用户列表 (${users.size}人)"

                    rvUsers.layoutManager = LinearLayoutManager(requireContext())
                    rvUsers.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                            val view = LayoutInflater.from(parent.context)
                                .inflate(R.layout.item_dialog_user, parent, false)
                            return object : RecyclerView.ViewHolder(view) {}
                        }

                        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                            val user = users[position]
                            val tvUserInfo = holder.itemView.findViewById<TextView>(R.id.tv_user_info)
                            val tvUserStatus = holder.itemView.findViewById<TextView>(R.id.tv_user_status)

                            val username = user.optString("username", "未知")
                            val phone = user.optString("phone", "未绑定")
                            val role = if (user.optString("role") == "admin") "管理员" else "用户"
                            val status = user.optString("status", "active")
                            val statusText = if (status == "active") "✅ 正常" else "⛔ 停用"

                            tvUserInfo.text = "$role | $username | $phone"
                            tvUserStatus.text = statusText
                            tvUserStatus.setTextColor(
                                if (status == "active")
                                    android.graphics.Color.parseColor("#4CAF50")
                                else
                                    android.graphics.Color.parseColor("#F44336")
                            )

                            holder.itemView.setOnClickListener {
                                showUserDetailDialog(user)
                            }
                        }

                        override fun getItemCount(): Int = users.size
                    }

                    val dialog = android.app.AlertDialog.Builder(requireContext())
                        .setView(dialogView)
                        .setPositiveButton("关闭", null)
                        .create()
                    dialog.show()

                } else {
                    android.app.AlertDialog.Builder(requireContext())
                        .setTitle("👥 用户列表")
                        .setMessage("暂无用户数据")
                        .setPositiveButton("关闭", null)
                        .show()
                }
            }
        }
    }

    private fun showUserDetailDialog(user: JSONObject) {
        val username = user.optString("username", "未知")
        val phone = user.optString("phone", "未绑定")
        val email = user.optString("email", "未设置")
        val role = if (user.optString("role") == "admin") "管理员" else "普通用户"
        val status = user.optString("status", "active")
        val statusText = when (status) {
            "active" -> "✅ 正常"
            "inactive" -> "⛔ 已停用"
            "banned" -> "🚫 已封禁"
            else -> status
        }
        val createdAt = user.optString("created_at", "")
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("👤 用户详情")
            .setMessage("""
            用户名：$username
            角色：$role
            状态：$statusText
            手机号：$phone
            邮箱：$email
            注册时间：$timeStr
        """.trimIndent())
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun showTransactionListDialog(title: String) {
        when (title) {
            "总汇款" -> showSimpleSummaryDialog()
            "今日订单" -> showTodayOrdersDialog()
            "待处理" -> showPendingOrdersDialog()
            else -> showSimpleSummaryDialog()
        }
    }

    private fun showTransactionDetailDialog(tx: JSONObject) {
        val type = if (tx.optString("type") == "exchange") "货币兑换" else "境外汇款"
        val username = tx.optString("username", "用户")
        val fromAmount = tx.optDouble("from_amount")
        val toAmount = tx.optDouble("to_amount")
        val fromCurrency = tx.optString("from_currency")
        val toCurrency = tx.optString("to_currency")
        val status = tx.optString("status")
        val statusText = when (status) {
            "completed" -> "✅ 成功"
            "processing" -> "⏳ 处理中"
            "pending" -> "📌 待处理"
            "failed" -> "❌ 失败"
            else -> status
        }
        val createdAt = tx.optString("created_at", "")
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }
        val transactionNo = tx.optString("transaction_no", "")
        val recipientName = tx.optString("recipient_name", "")

        var detail = """
        交易编号：$transactionNo
        用户：$username
        类型：$type
        状态：$statusText
        金额：${String.format("%.2f", fromAmount)} $fromCurrency
        到账：${String.format("%.2f", toAmount)} $toCurrency
        时间：$timeStr
    """.trimIndent()

        // 如果是汇款，显示收款人信息
        if (recipientName.isNotEmpty() && recipientName != "null") {
            detail += "\n收款人：$recipientName"
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("📄 交易详情")
            .setMessage(detail)
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun showSimpleSummaryDialog() {
        apiClient.getAdminStats { success, message, stats ->
            requireActivity().runOnUiThread {
                if (success && stats != null) {
                    val totalUser = stats.optInt("user_count", 0)
                    val totalRemit = stats.optDouble("total_remit", 0.0)
                    val todayOrders = stats.optInt("today_orders", 0)
                    val pendingCount = stats.optInt("pending_count", 0)

                    val msg = """
                    总用户：$totalUser 人
                    总汇款：¥${String.format("%.2f", totalRemit)}
                    今日订单：$todayOrders 笔
                    待处理：$pendingCount 笔
                """.trimIndent()

                    android.app.AlertDialog.Builder(requireContext())
                        .setTitle("📊 汇总统计")
                        .setMessage(msg)
                        .setPositiveButton("关闭", null)
                        .show()
                } else {
                    android.app.AlertDialog.Builder(requireContext())
                        .setTitle("📊 汇总统计")
                        .setMessage("暂无数据")
                        .setPositiveButton("关闭", null)
                        .show()
                }
            }
        }
    }

    private fun showSimpleSummary(totalUser: Int, totalRemit: Double, todayOrders: Int, pendingCount: Int) {
        val message = """
        📊 汇总统计
        
        👥 总用户：$totalUser 人
        💰 总汇款：¥${String.format("%.2f", totalRemit)}
        📦 今日订单：$todayOrders 笔
        ⏳ 待处理：$pendingCount 笔
    """.trimIndent()

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("📊 汇总统计")
            .setMessage(message)
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun showTodayOrdersDialog() {
        val userId = 0
        apiClient.getRecentTransactions(userId, 20) { success, message, transactions ->
            requireActivity().runOnUiThread {
                if (success && transactions != null && transactions.isNotEmpty()) {
                    // 只显示今天的交易
                    val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                        .format(java.util.Date())
                    val todayTransactions = transactions.filter { tx ->
                        val createdAt = tx.optString("created_at", "")
                        createdAt.startsWith(today)
                    }

                    if (todayTransactions.isNotEmpty()) {
                        val items = todayTransactions.map { tx ->
                            val type = if (tx.optString("type") == "exchange") "兑换" else "汇款"
                            val username = tx.optString("username", "用户")
                            val amount = tx.optDouble("from_amount")
                            val currency = tx.optString("from_currency")
                            val status = tx.optString("status")
                            val statusEmoji = when (status) {
                                "completed" -> "✅"
                                "processing" -> "⏳"
                                "pending" -> "📌"
                                "failed" -> "❌"
                                else -> "📌"
                            }
                            "$statusEmoji $type | $username | ${String.format("%.0f", amount)}$currency"
                        }

                        android.app.AlertDialog.Builder(requireContext())
                            .setTitle("📦 今日订单 (${todayTransactions.size}笔)")
                            .setItems(items.toTypedArray()) { _, position ->
                                showTransactionDetailDialog(todayTransactions[position])
                            }
                            .setPositiveButton("关闭", null)
                            .show()
                    } else {
                        android.app.AlertDialog.Builder(requireContext())
                            .setTitle("📦 今日订单")
                            .setMessage("今日暂无订单")
                            .setPositiveButton("关闭", null)
                            .show()
                    }
                } else {
                    android.app.AlertDialog.Builder(requireContext())
                        .setTitle("📦 今日订单")
                        .setMessage("暂无数据")
                        .setPositiveButton("关闭", null)
                        .show()
                }
            }
        }
    }

    private fun showPendingOrdersDialog() {
        val userId = 0
        apiClient.getRecentTransactions(userId, 20) { success, message, transactions ->
            requireActivity().runOnUiThread {
                if (success && transactions != null && transactions.isNotEmpty()) {
                    val pendingTransactions = transactions.filter { tx ->
                        val status = tx.optString("status")
                        status == "pending" || status == "processing"
                    }

                    if (pendingTransactions.isNotEmpty()) {
                        val items = pendingTransactions.map { tx ->
                            val type = if (tx.optString("type") == "exchange") "兑换" else "汇款"
                            val username = tx.optString("username", "用户")
                            val amount = tx.optDouble("from_amount")
                            val currency = tx.optString("from_currency")
                            val status = tx.optString("status")
                            val statusEmoji = if (status == "processing") "⏳" else "📌"
                            "$statusEmoji $type | $username | ${String.format("%.0f", amount)}$currency"
                        }

                        android.app.AlertDialog.Builder(requireContext())
                            .setTitle("⏳ 待处理 (${pendingTransactions.size}笔)")
                            .setItems(items.toTypedArray()) { _, position ->
                                showTransactionDetailDialog(pendingTransactions[position])
                            }
                            .setPositiveButton("关闭", null)
                            .show()
                    } else {
                        android.app.AlertDialog.Builder(requireContext())
                            .setTitle("⏳ 待处理")
                            .setMessage("暂无待处理订单 🎉")
                            .setPositiveButton("关闭", null)
                            .show()
                    }
                } else {
                    android.app.AlertDialog.Builder(requireContext())
                        .setTitle("⏳ 待处理")
                        .setMessage("暂无待处理订单 🎉")
                        .setPositiveButton("关闭", null)
                        .show()
                }
            }
        }
    }


}