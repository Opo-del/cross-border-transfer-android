package com.example.remitrate.user.exchange

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import com.example.remitrate.user.RateAdapter
import com.google.android.material.tabs.TabLayout
import org.json.JSONObject

class ExchangeFragment : Fragment() {

    private lateinit var apiClient: ApiClient

    private lateinit var spinnerFrom: Spinner
    private lateinit var spinnerTo: Spinner
    private lateinit var etAmount: EditText
    private lateinit var tvResult: TextView
    private lateinit var tvRate: TextView
    private lateinit var tvFee: TextView
    private lateinit var tvFinalAmount: TextView
    private lateinit var btnConfirm: Button
    private lateinit var rvAllRates: RecyclerView
    private lateinit var etSearch: EditText
    private lateinit var tvClear: TextView
    private lateinit var tabLayout: TabLayout

    private lateinit var rateAdapter: RateAdapter

    private val currencyList = listOf("CNY", "USD", "EUR", "GBP", "JPY", "HKD", "CAD", "AUD")
    private val currencyNames = mapOf(
        "CNY" to "人民币", "USD" to "美元", "EUR" to "欧元", "GBP" to "英镑",
        "JPY" to "日元", "HKD" to "港币", "CAD" to "加元", "AUD" to "澳元"
    )
    private val currencyIcons = mapOf(
        "CNY" to "💰", "USD" to "💵", "EUR" to "💶", "GBP" to "💷",
        "JPY" to "💴", "HKD" to "🇭🇰", "CAD" to "🍁", "AUD" to "🦘"
    )

    private val ratesMap = mutableMapOf<String, Double>()
    private var allRatesList = mutableListOf<JSONObject>()
    private var filteredRatesList = mutableListOf<JSONObject>()
    private var isLoading = true
    private var currentRate = 0.0
    private var currentCurrencyFilter = "全部"
    private var searchKeyword = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_exchange, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        initViews(view)
        setupListeners()
        setupTabLayout()
        loadRates()
    }

    private fun initViews(view: View) {
        spinnerFrom = view.findViewById(R.id.spinner_from)
        spinnerTo = view.findViewById(R.id.spinner_to)
        etAmount = view.findViewById(R.id.et_amount)
        tvResult = view.findViewById(R.id.tv_result)
        tvRate = view.findViewById(R.id.tv_rate)
        tvFee = view.findViewById(R.id.tv_fee)
        tvFinalAmount = view.findViewById(R.id.tv_final_amount)
        btnConfirm = view.findViewById(R.id.btn_confirm)
        rvAllRates = view.findViewById(R.id.rv_all_rates)
        etSearch = view.findViewById(R.id.et_search)
        tvClear = view.findViewById(R.id.tv_clear)
        tabLayout = view.findViewById(R.id.tab_currency)

        // 设置Spinner适配器 - 不带图标
        val displayList = currencyList.map { "${currencyNames[it]} ($it)" }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, displayList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerFrom.adapter = adapter
        spinnerTo.adapter = adapter

        // 设置汇率列表
        rvAllRates.layoutManager = LinearLayoutManager(requireContext())
        rvAllRates.isNestedScrollingEnabled = false
        rateAdapter = RateAdapter(filteredRatesList) { rate ->
            val fromCurrency = rate.optString("from_currency")
            val toCurrency = rate.optString("to_currency")
            spinnerFrom.setSelection(currencyList.indexOf(fromCurrency))
            spinnerTo.setSelection(currencyList.indexOf(toCurrency))
            Toast.makeText(requireContext(), "已选择 $fromCurrency → $toCurrency", Toast.LENGTH_SHORT).show()
        }
        rvAllRates.adapter = rateAdapter

        // 默认：CNY → USD
        spinnerFrom.setSelection(currencyList.indexOf("CNY"))
        spinnerTo.setSelection(currencyList.indexOf("USD"))

        tvFee.text = "0.1% (最低¥10)"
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

    private fun getSelectedCurrency(spinner: Spinner): String {
        val position = spinner.selectedItemPosition
        return if (position >= 0 && position < currencyList.size) {
            currencyList[position]
        } else {
            "CNY"
        }
    }

    private fun setupListeners() {
        etAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isLoading) calculate()
            }
        })

        // 搜索框
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchKeyword = s.toString().trim()
                if (searchKeyword.isEmpty()) {
                    tvClear.visibility = View.GONE
                } else {
                    tvClear.visibility = View.VISIBLE
                }
                filterRates()
            }
        })

        tvClear.setOnClickListener {
            etSearch.setText("")
            searchKeyword = ""
            tvClear.visibility = View.GONE
            filterRates()
        }

        val onSelectListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isLoading) calculate()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spinnerFrom.onItemSelectedListener = onSelectListener
        spinnerTo.onItemSelectedListener = onSelectListener

        requireView().findViewById<TextView>(R.id.tv_swap)?.setOnClickListener {
            val fromPos = spinnerFrom.selectedItemPosition
            val toPos = spinnerTo.selectedItemPosition
            spinnerFrom.setSelection(toPos)
            spinnerTo.setSelection(fromPos)
        }

        btnConfirm.setOnClickListener {
            confirmExchange()
        }
    }

    private fun filterRates() {
        val keyword = searchKeyword.lowercase()

        filteredRatesList.clear()
        filteredRatesList.addAll(allRatesList.filter { rate ->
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

        rateAdapter.updateData(filteredRatesList)
    }

    private fun loadRates() {
        isLoading = true
        apiClient.getRates { success, message, rates ->
            requireActivity().runOnUiThread {
                if (success && rates != null) {
                    allRatesList.clear()
                    allRatesList.addAll(rates)

                    for (rate in rates) {
                        val from = rate.optString("from_currency")
                        val to = rate.optString("to_currency")
                        val value = rate.optDouble("rate")
                        ratesMap["$from$to"] = value
                        if (value > 0) {
                            ratesMap["$to$from"] = 1.0 / value
                        }
                    }

                    filterRates()
                    isLoading = false
                    calculate()
                } else {
                    Toast.makeText(requireContext(), "获取汇率失败: $message", Toast.LENGTH_SHORT).show()
                    isLoading = false
                }
            }
        }
    }

    private fun calculate() {
        if (isLoading) return

        val fromCurrency = getSelectedCurrency(spinnerFrom)
        val toCurrency = getSelectedCurrency(spinnerTo)
        val rateKey = "$fromCurrency$toCurrency"

        currentRate = ratesMap[rateKey] ?: 0.0

        if (currentRate == 0.0) {
            tvRate.text = "暂无汇率"
            tvResult.text = "--"
            tvFinalAmount.text = "--"
            return
        }

        tvRate.text = String.format("1 %s = %.4f %s", fromCurrency, currentRate, toCurrency)

        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        val rawResult = amount * currentRate

        val feeRate = 0.001
        var fee = amount * feeRate
        val minFee = 10.0
        if (fromCurrency == "CNY" && fee < minFee) {
            fee = minFee
        }

        val finalAmount = rawResult - fee
        val displayFee = if (fromCurrency == "CNY") {
            String.format("¥%.2f", fee)
        } else {
            String.format("%.2f %s", fee, fromCurrency)
        }

        tvFee.text = String.format("0.1%% (最低¥10) - 手续费: %s", displayFee)
        tvResult.text = String.format("%.4f", rawResult)
        tvFinalAmount.text = String.format("%.4f %s", if (finalAmount > 0) finalAmount else 0.0, toCurrency)
    }

    private fun confirmExchange() {
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount <= 0) {
            Toast.makeText(requireContext(), "请输入兑换金额", Toast.LENGTH_SHORT).show()
            return
        }

        val fromCurrency = getSelectedCurrency(spinnerFrom)
        val toCurrency = getSelectedCurrency(spinnerTo)
        val result = tvResult.text.toString().toDoubleOrNull() ?: 0.0

        // 计算手续费
        val feeRate = 0.001
        var fee = amount * feeRate
        val minFee = 10.0
        if (fromCurrency == "CNY" && fee < minFee) {
            fee = minFee
        }

        val sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        val userId = sharedPref.getInt("userId", 0)

        if (userId == 0) {
            Toast.makeText(requireContext(), "请先登录", Toast.LENGTH_SHORT).show()
            return
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("确认兑换")
            .setMessage("""
            兑换详情：
            卖出：$amount $fromCurrency
            买入：${String.format("%.4f", result)} $toCurrency
            汇率：1 $fromCurrency = ${String.format("%.4f", currentRate)} $toCurrency
            手续费：${tvFee.text}
            
            确认兑换吗？
        """.trimIndent())
            .setPositiveButton("确认") { _, _ ->
                // 保存兑换记录到数据库
                saveExchangeRecord(userId, fromCurrency, toCurrency, amount, result, fee)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun saveExchangeRecord(
        userId: Int,
        fromCurrency: String,
        toCurrency: String,
        amount: Double,
        result: Double,
        fee: Double
    ) {
        val transactionData = JSONObject().apply {
            put("user_id", userId)
            put("type", "exchange")
            put("from_currency", fromCurrency)
            put("to_currency", toCurrency)
            put("from_amount", amount)
            put("to_amount", result)
            put("rate", currentRate)
            put("fee", fee)
            put("status", "completed")
        }

        apiClient.createTransaction(transactionData) { success, message, data ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "✅ 兑换成功！", Toast.LENGTH_SHORT).show()
                    etAmount.setText("")
                    // 刷新当前页面汇率
                    loadRates()
                } else {
                    Toast.makeText(requireContext(), "兑换失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}