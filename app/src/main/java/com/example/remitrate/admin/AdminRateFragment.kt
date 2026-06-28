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

class AdminRateFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var rvRates: RecyclerView
    private lateinit var llEmpty: LinearLayout
    private lateinit var tvTotalRates: TextView
    private lateinit var tvTodayUpdate: TextView
    private lateinit var tvActivePairs: TextView
    private lateinit var etSearch: EditText
    private lateinit var tvSearch: TextView
    private lateinit var tabLayout: TabLayout

    private lateinit var adapter: AdminRateAdapter
    private var allRatesList = mutableListOf<JSONObject>()
    private var filteredRates = mutableListOf<JSONObject>()
    private var currentCurrencyFilter = "全部"
    private var searchKeyword = ""
    private var isEditMode = false
    private var editingRateId = -1

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_admin_rate, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        initViews(view)
        setupListeners(view)
        setupTabLayout()
        loadRates()
    }

    private fun initViews(view: View) {
        rvRates = view.findViewById(R.id.rv_rates)
        llEmpty = view.findViewById(R.id.ll_empty)
        tvTotalRates = view.findViewById(R.id.tv_total_rates)
        tvTodayUpdate = view.findViewById(R.id.tv_today_update)
        tvActivePairs = view.findViewById(R.id.tv_active_pairs)
        etSearch = view.findViewById(R.id.et_search)
        tvSearch = view.findViewById(R.id.tv_search)
        tabLayout = view.findViewById(R.id.tab_currency)

        rvRates.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminRateAdapter(
            filteredRates,
            { rate -> showEditDialog(rate) },
            { rate -> showDeleteDialog(rate) }
        )
        rvRates.adapter = adapter
    }

    private fun setupTabLayout() {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentCurrencyFilter = tab?.text?.toString() ?: "全部"
                filterRates()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupListeners(view: View) {
        view.findViewById<TextView>(R.id.tv_add_rate)?.setOnClickListener {
            showAddDialog()
        }

        tvSearch.setOnClickListener {
            searchKeyword = etSearch.text.toString().trim()
            filterRates()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchKeyword = s.toString().trim()
                filterRates()
            }
        })
    }

    private fun filterRates() {
        val keyword = searchKeyword.lowercase()

        filteredRates.clear()
        filteredRates.addAll(allRatesList.filter { rate ->
            val fromCurrency = rate.optString("from_currency")
            val toCurrency = rate.optString("to_currency")

            // 分类筛选
            val filterMatch = currentCurrencyFilter == "全部" ||
                    fromCurrency == currentCurrencyFilter ||
                    toCurrency == currentCurrencyFilter

            // 搜索匹配
            val keywordMatch = keyword.isEmpty() ||
                    fromCurrency.lowercase().contains(keyword) ||
                    toCurrency.lowercase().contains(keyword) ||
                    "$fromCurrency/$toCurrency".lowercase().contains(keyword)

            filterMatch && keywordMatch
        })

        adapter.updateData(filteredRates)
        updateEmptyState()
    }

    private fun loadRates() {
        apiClient.getAdminRates { success, message, rates ->
            requireActivity().runOnUiThread {
                if (success && rates != null) {
                    allRatesList.clear()
                    allRatesList.addAll(rates)
                    filterRates()
                    updateStatistics()
                } else {
                    Toast.makeText(requireContext(), "获取汇率失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateStatistics() {
        val total = allRatesList.size
        val today = allRatesList.count { rate ->
            val updateTime = rate.optString("update_time", "")
            updateTime.startsWith(java.time.LocalDate.now().toString())
        }
        val active = allRatesList.count { rate ->
            rate.optDouble("rate", 0.0) > 0
        }

        tvTotalRates.text = total.toString()
        tvTodayUpdate.text = today.toString()
        tvActivePairs.text = active.toString()
    }

    private fun updateEmptyState() {
        if (filteredRates.isEmpty()) {
            rvRates.visibility = View.GONE
            llEmpty.visibility = View.VISIBLE
        } else {
            rvRates.visibility = View.VISIBLE
            llEmpty.visibility = View.GONE
        }
    }

    private fun showAddDialog() {
        isEditMode = false
        editingRateId = -1
        showRateDialog("添加汇率", null)
    }

    private fun showEditDialog(rate: JSONObject) {
        isEditMode = true
        editingRateId = rate.optInt("id")
        showRateDialog("编辑汇率", rate)
    }

    private fun showRateDialog(title: String, rate: JSONObject?) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_rate_edit, null)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val etFromCurrency = dialogView.findViewById<EditText>(R.id.et_from_currency)
        val etToCurrency = dialogView.findViewById<EditText>(R.id.et_to_currency)
        val etRate = dialogView.findViewById<EditText>(R.id.et_rate)
        val etBuyRate = dialogView.findViewById<EditText>(R.id.et_buy_rate)
        val etSellRate = dialogView.findViewById<EditText>(R.id.et_sell_rate)
        val btnConfirm = dialogView.findViewById<TextView>(R.id.btn_confirm)

        tvTitle.text = title

        if (rate != null) {
            etFromCurrency.setText(rate.optString("from_currency"))
            etToCurrency.setText(rate.optString("to_currency"))
            etRate.setText(rate.optDouble("rate").toString())
            etBuyRate.setText(rate.optDouble("buy_rate").toString())
            etSellRate.setText(rate.optDouble("sell_rate").toString())
            etFromCurrency.isEnabled = false
            etToCurrency.isEnabled = false
        } else {
            etFromCurrency.isEnabled = true
            etToCurrency.isEnabled = true
        }

        val dialog = android.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnConfirm.setOnClickListener {
            val fromCurrency = etFromCurrency.text.toString().trim().uppercase()
            val toCurrency = etToCurrency.text.toString().trim().uppercase()
            val rateStr = etRate.text.toString().trim()
            val buyStr = etBuyRate.text.toString().trim()
            val sellStr = etSellRate.text.toString().trim()

            if (fromCurrency.isEmpty() || toCurrency.isEmpty()) {
                Toast.makeText(requireContext(), "请输入货币对", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (rateStr.isEmpty()) {
                Toast.makeText(requireContext(), "请输入汇率", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val rateValue = rateStr.toDoubleOrNull()
            val buyValue = buyStr.toDoubleOrNull()
            val sellValue = sellStr.toDoubleOrNull()

            if (rateValue == null) {
                Toast.makeText(requireContext(), "请输入有效的汇率", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val finalBuy = buyValue ?: rateValue
            val finalSell = sellValue ?: rateValue

            if (isEditMode) {
                updateRate(editingRateId, fromCurrency, toCurrency, rateValue, finalBuy, finalSell, dialog)
            } else {
                addRate(fromCurrency, toCurrency, rateValue, finalBuy, finalSell, dialog)
            }
        }

        dialog.show()
    }

    private fun addRate(fromCurrency: String, toCurrency: String, rate: Double, buy: Double, sell: Double, dialog: android.app.AlertDialog) {
        apiClient.addRate(fromCurrency, toCurrency, rate, buy, sell) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "添加成功", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadRates()
                } else {
                    Toast.makeText(requireContext(), "添加失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateRate(id: Int, fromCurrency: String, toCurrency: String, rate: Double, buy: Double, sell: Double, dialog: android.app.AlertDialog) {
        apiClient.updateRate(id, fromCurrency, toCurrency, rate, buy, sell) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "更新成功", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadRates()
                } else {
                    Toast.makeText(requireContext(), "更新失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showDeleteDialog(rate: JSONObject) {
        val fromCurrency = rate.optString("from_currency")
        val toCurrency = rate.optString("to_currency")

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("删除汇率")
            .setMessage("确定要删除 $fromCurrency/$toCurrency 的汇率吗？")
            .setPositiveButton("确定") { _, _ ->
                deleteRate(rate)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun deleteRate(rate: JSONObject) {
        val rateId = rate.optInt("id")

        apiClient.deleteRate(rateId) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "删除成功", Toast.LENGTH_SHORT).show()
                    loadRates()
                } else {
                    Toast.makeText(requireContext(), "删除失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}