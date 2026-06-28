package com.example.remitrate.user.trade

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

class RecordsFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var tabLayout: TabLayout
    private lateinit var rvRecords: RecyclerView
    private lateinit var llEmpty: View
    private lateinit var etSearch: EditText
    private lateinit var tvSearch: TextView
    private lateinit var tvClearSearch: TextView

    private lateinit var recordAdapter: RecordAdapter
    private var allRecords = mutableListOf<Record>()
    private var filteredRecords = mutableListOf<Record>()
    private var currentTab = 0  // 0:全部, 1:兑换, 2:汇款
    private var currentTimeFilter = 30
    private var currentStatusFilter = "all"
    private var searchKeyword = ""
    private var userId = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_records, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        val sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        userId = sharedPref.getInt("userId", 0)

        initViews(view)
        setupTabLayout()
        setupRecyclerView()
        setupListeners(view)
        loadTransactions()
    }

    private fun initViews(view: View) {
        tabLayout = view.findViewById(R.id.tab_layout)
        rvRecords = view.findViewById(R.id.rv_records)
        llEmpty = view.findViewById(R.id.ll_empty)
        etSearch = view.findViewById(R.id.et_search)
        tvSearch = view.findViewById(R.id.tv_search)
        tvClearSearch = view.findViewById(R.id.tv_clear_search)
    }

    private fun setupTabLayout() {
        tabLayout.addTab(tabLayout.newTab().setText("全部"))
        tabLayout.addTab(tabLayout.newTab().setText("兑换"))
        tabLayout.addTab(tabLayout.newTab().setText("汇款"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                filterRecords()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupRecyclerView() {
        rvRecords.layoutManager = LinearLayoutManager(requireContext())
        recordAdapter = RecordAdapter(filteredRecords) { record ->
            showRecordDetail(record)
        }
        rvRecords.adapter = recordAdapter
    }

    private fun setupListeners(view: View) {
        // 搜索
        tvSearch.setOnClickListener {
            searchKeyword = etSearch.text.toString().trim()
            if (searchKeyword.isNotEmpty()) {
                tvClearSearch.visibility = View.VISIBLE
                filterRecords()
            } else {
                Toast.makeText(requireContext(), "请输入搜索关键词", Toast.LENGTH_SHORT).show()
            }
        }

        // 清除搜索
        tvClearSearch.setOnClickListener {
            etSearch.setText("")
            searchKeyword = ""
            tvClearSearch.visibility = View.GONE
            filterRecords()
        }

        // 实时搜索
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchKeyword = s.toString().trim()
                if (searchKeyword.isEmpty()) {
                    tvClearSearch.visibility = View.GONE
                    filterRecords()
                } else {
                    tvClearSearch.visibility = View.VISIBLE
                    filterRecords()
                }
            }
        })
    }

    private fun loadTransactions() {
        val type = when (currentTab) {
            1 -> "exchange"
            2 -> "remit"
            else -> "all"
        }

        apiClient.getTransactions(userId, type, currentStatusFilter, currentTimeFilter) { success, message, transactions ->
            requireActivity().runOnUiThread {
                if (success && transactions != null) {
                    allRecords.clear()
                    allRecords.addAll(transactions.map { convertToRecord(it) })
                    filterRecords()
                } else {
                    Toast.makeText(requireContext(), "获取记录失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun convertToRecord(tx: JSONObject): Record {
        val type = tx.optString("type")
        val statusCode = tx.optString("status")
        val fromAmount = tx.optDouble("from_amount")
        val toAmount = tx.optDouble("to_amount")
        val fromCurrency = tx.optString("from_currency")
        val toCurrency = tx.optString("to_currency")
        val recipientName = tx.optString("recipient_name")
        val createdAt = tx.optString("created_at")

        val statusText = when (statusCode) {
            "completed" -> "成功"
            "processing" -> "处理中"
            "pending" -> "待处理"
            "failed" -> "失败"
            "cancelled" -> "已取消"
            else -> statusCode
        }

        val formattedTime = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }

        return if (type == "exchange") {
            Record(
                id = tx.optString("id"),
                type = "exchange",
                title = "货币兑换",
                detail = "$fromCurrency → $toCurrency",
                amount = formatAmount(fromAmount, fromCurrency),
                result = formatAmount(toAmount, toCurrency),
                status = statusText,
                time = formattedTime,
                icon = "💱"
            )
        } else {
            Record(
                id = tx.optString("id"),
                type = "remit",
                title = "境外汇款",
                detail = "收款人: ${recipientName.take(10)}",
                amount = formatAmount(fromAmount, fromCurrency),
                result = formatAmount(toAmount, toCurrency),
                status = statusText,
                time = formattedTime,
                icon = "✈️"
            )
        }
    }

    private fun formatAmount(amount: Double, currency: String): String {
        val symbol = when (currency) {
            "CNY" -> "¥"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "JPY" -> "¥"
            else -> ""
        }
        return String.format("%s%.2f", symbol, amount)
    }

    private fun filterRecords() {
        filteredRecords.clear()

        val keyword = searchKeyword.lowercase()

        filteredRecords.addAll(allRecords.filter { record ->
            // Tab筛选
            val typeMatch = when (currentTab) {
                1 -> record.type == "exchange"
                2 -> record.type == "remit"
                else -> true
            }

            // 搜索关键词筛选（标题、详情、金额）
            val keywordMatch = keyword.isEmpty() ||
                    record.title.lowercase().contains(keyword) ||
                    record.detail.lowercase().contains(keyword) ||
                    record.amount.contains(keyword) ||
                    record.result.contains(keyword)

            typeMatch && keywordMatch
        })

        recordAdapter.updateData(filteredRecords)
        updateEmptyState()
    }

    private fun updateEmptyState() {
        if (filteredRecords.isEmpty()) {
            rvRecords.visibility = View.GONE
            llEmpty.visibility = View.VISIBLE
        } else {
            rvRecords.visibility = View.VISIBLE
            llEmpty.visibility = View.GONE
        }
    }

    private fun showRecordDetail(record: Record) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle(record.title)
            .setMessage("""
                详情：
                ${record.detail}
                金额：${record.amount}
                到账：${record.result}
                状态：${record.status}
                时间：${record.time}
            """.trimIndent())
            .setPositiveButton("关闭", null)
            .show()
    }
}