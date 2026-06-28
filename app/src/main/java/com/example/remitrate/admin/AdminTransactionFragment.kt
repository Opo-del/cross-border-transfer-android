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

class AdminTransactionFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var rvTransactions: RecyclerView
    private lateinit var llEmpty: LinearLayout
    private lateinit var tvTotalCount: TextView
    private lateinit var tvTodayCount: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvPendingCount: TextView
    private lateinit var tabLayout: TabLayout
    private lateinit var tvRefresh: TextView
    private lateinit var etSearch: EditText
    private lateinit var tvSearch: TextView
    private lateinit var tvClearSearch: TextView

    private lateinit var filterAll: TextView
    private lateinit var filterCompleted: TextView
    private lateinit var filterProcessing: TextView
    private lateinit var filterFailed: TextView

    private lateinit var adapter: AdminTransactionAdapter
    private var allTransactions = mutableListOf<JSONObject>()
    private var filteredTransactions = mutableListOf<JSONObject>()

    private var currentTab = 0
    private var currentStatus = "all"
    private var searchKeyword = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_admin_transaction, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        initViews(view)
        setupListeners(view)
        setupTabLayout()
        loadTransactions()
    }

    private fun initViews(view: View) {
        rvTransactions = view.findViewById(R.id.rv_transactions)
        llEmpty = view.findViewById(R.id.ll_empty)
        tvTotalCount = view.findViewById(R.id.tv_total_count)
        tvTodayCount = view.findViewById(R.id.tv_today_count)
        tvTotalAmount = view.findViewById(R.id.tv_total_amount)
        tvPendingCount = view.findViewById(R.id.tv_pending_count)
        tabLayout = view.findViewById(R.id.tab_layout)
        tvRefresh = view.findViewById(R.id.tv_refresh)
        etSearch = view.findViewById(R.id.et_search)
        tvSearch = view.findViewById(R.id.tv_search)
        tvClearSearch = view.findViewById(R.id.tv_clear_search)

        filterAll = view.findViewById(R.id.filter_all)
        filterCompleted = view.findViewById(R.id.filter_completed)
        filterProcessing = view.findViewById(R.id.filter_processing)
        filterFailed = view.findViewById(R.id.filter_failed)

        rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminTransactionAdapter(
            filteredTransactions,
            { tx -> showTransactionDetail(tx) },
            { tx -> showTransactionDetail(tx) },
            { tx -> showProcessDialog(tx) }
        )
        rvTransactions.adapter = adapter
    }

    private fun setupTabLayout() {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                filterTransactions()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupListeners(view: View) {
        tvRefresh.setOnClickListener {
            loadTransactions()
        }

        // 搜索
        tvSearch.setOnClickListener {
            searchKeyword = etSearch.text.toString().trim()
            if (searchKeyword.isNotEmpty()) {
                tvClearSearch.visibility = View.VISIBLE
                filterTransactions()
            } else {
                Toast.makeText(requireContext(), "请输入搜索关键词", Toast.LENGTH_SHORT).show()
            }
        }

        // 清除搜索
        tvClearSearch.setOnClickListener {
            etSearch.setText("")
            searchKeyword = ""
            tvClearSearch.visibility = View.GONE
            filterTransactions()
        }

        // 实时搜索（输入时自动搜索）
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchKeyword = s.toString().trim()
                if (searchKeyword.isEmpty()) {
                    tvClearSearch.visibility = View.GONE
                    filterTransactions()
                } else {
                    tvClearSearch.visibility = View.VISIBLE
                    filterTransactions()
                }
            }
        })

        // 状态筛选
        filterAll.setOnClickListener {
            setFilterActive(filterAll)
            currentStatus = "all"
            filterTransactions()
        }

        filterCompleted.setOnClickListener {
            setFilterActive(filterCompleted)
            currentStatus = "completed"
            filterTransactions()
        }

        filterProcessing.setOnClickListener {
            setFilterActive(filterProcessing)
            currentStatus = "processing"
            filterTransactions()
        }

        filterFailed.setOnClickListener {
            setFilterActive(filterFailed)
            currentStatus = "failed"
            filterTransactions()
        }
    }

    private fun setFilterActive(selected: TextView) {
        val filters = listOf(filterAll, filterCompleted, filterProcessing, filterFailed)
        for (filter in filters) {
            if (filter == selected) {
                filter.setBackgroundColor(requireContext().getColor(android.R.color.holo_blue_dark))
                filter.setTextColor(requireContext().getColor(android.R.color.white))
            } else {
                filter.setBackgroundColor(requireContext().getColor(android.R.color.darker_gray))
                filter.setTextColor(requireContext().getColor(android.R.color.black))
            }
        }
    }

    private fun loadTransactions() {
        tvRefresh.text = "刷新中..."
        tvRefresh.isEnabled = false

        apiClient.getAllTransactions { success, message, transactions ->
            requireActivity().runOnUiThread {
                tvRefresh.text = "刷新"
                tvRefresh.isEnabled = true

                if (success && transactions != null) {
                    allTransactions.clear()
                    allTransactions.addAll(transactions)
                    filterTransactions()
                    updateStatistics()
                    Toast.makeText(requireContext(), "刷新成功 ✅", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "获取交易失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun filterTransactions() {
        filteredTransactions.clear()

        val keyword = searchKeyword.lowercase()

        filteredTransactions.addAll(allTransactions.filter { tx ->
            // Tab筛选
            val typeMatch = when (currentTab) {
                1 -> tx.optString("type") == "exchange"
                2 -> tx.optString("type") == "remit"
                else -> true
            }

            // 状态筛选
            val statusMatch = currentStatus == "all" || tx.optString("status") == currentStatus

            // 搜索关键词筛选（用户名 或 交易编号）
            val username = tx.optString("username", "").lowercase()
            val transactionNo = tx.optString("transaction_no", "").lowercase()
            val keywordMatch = keyword.isEmpty() ||
                    username.contains(keyword) ||
                    transactionNo.contains(keyword)

            typeMatch && statusMatch && keywordMatch
        })

        adapter.updateData(filteredTransactions)
        updateEmptyState()
    }

    private fun updateStatistics() {
        val total = allTransactions.size
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())
        val today = allTransactions.count { tx ->
            val createdAt = tx.optString("created_at", "")
            createdAt.startsWith(todayStr)
        }
        val totalAmount = allTransactions.sumOf { tx ->
            tx.optDouble("from_amount", 0.0)
        }
        val pending = allTransactions.count { tx ->
            val status = tx.optString("status")
            status == "pending" || status == "processing"
        }

        tvTotalCount.text = total.toString()
        tvTodayCount.text = today.toString()
        tvTotalAmount.text = String.format("¥%.0f", totalAmount)
        tvPendingCount.text = pending.toString()
    }

    private fun updateEmptyState() {
        if (filteredTransactions.isEmpty()) {
            rvTransactions.visibility = View.GONE
            llEmpty.visibility = View.VISIBLE
        } else {
            rvTransactions.visibility = View.VISIBLE
            llEmpty.visibility = View.GONE
        }
    }

    private fun showTransactionDetail(tx: JSONObject) {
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
        val bankName = tx.optString("recipient_bank", "")

        var detail = """
            交易编号：$transactionNo
            用户：$username
            类型：$type
            状态：$statusText
            金额：${String.format("%.2f", fromAmount)} $fromCurrency
            到账：${String.format("%.2f", toAmount)} $toCurrency
            时间：$timeStr
        """.trimIndent()

        if (recipientName.isNotEmpty() && recipientName != "null") {
            detail += "\n收款人：$recipientName"
        }
        if (bankName.isNotEmpty() && bankName != "null") {
            detail += "\n收款银行：$bankName"
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("📄 交易详情")
            .setMessage(detail)
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun showProcessDialog(tx: JSONObject) {
        val transactionNo = tx.optString("transaction_no", "")
        val username = tx.optString("username", "用户")
        val amount = tx.optDouble("from_amount")
        val currency = tx.optString("from_currency")

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("⏳ 处理交易")
            .setMessage("""
                交易编号：$transactionNo
                用户：$username
                金额：${String.format("%.0f", amount)} $currency
                
                请选择要更新的状态：
            """.trimIndent())
            .setPositiveButton("✅ 标记为成功") { _, _ ->
                updateTransactionStatus(tx, "completed")
            }
            .setNeutralButton("❌ 标记为失败") { _, _ ->
                updateTransactionStatus(tx, "failed")
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun updateTransactionStatus(tx: JSONObject, newStatus: String) {
        val transactionId = tx.optInt("id")

        apiClient.updateTransactionStatus(transactionId, newStatus) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    val statusText = if (newStatus == "completed") "成功" else "失败"
                    Toast.makeText(requireContext(), "✅ 交易已标记为$statusText", Toast.LENGTH_SHORT).show()
                    loadTransactions()
                } else {
                    Toast.makeText(requireContext(), "更新失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}