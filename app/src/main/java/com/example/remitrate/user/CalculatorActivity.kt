package com.example.remitrate.user

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import org.json.JSONObject

class CalculatorActivity : AppCompatActivity() {

    private lateinit var apiClient: ApiClient

    private lateinit var etAmount: EditText
    private lateinit var spinnerFrom: Spinner
    private lateinit var spinnerTo: Spinner
    private lateinit var tvResult: TextView
    private lateinit var tvRateInfo: TextView
    private lateinit var tvSwap: TextView

    private val currencyList = listOf("CNY", "USD", "EUR", "GBP", "JPY", "HKD", "CAD", "AUD")
    private val currencyIcons = mapOf(
        "CNY" to "💰", "USD" to "💵", "EUR" to "💶", "GBP" to "💷",
        "JPY" to "💴", "HKD" to "🇭🇰", "CAD" to "🍁", "AUD" to "🦘"
    )

    private val ratesMap = mutableMapOf<String, Double>()  // "USDCNY" -> 7.22
    private var isLoading = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calculator)

        apiClient = ApiClient(this)

        initViews()
        setupListeners()
        loadRates()
    }

    private fun initViews() {
        etAmount = findViewById(R.id.et_amount)
        spinnerFrom = findViewById(R.id.spinner_from)
        spinnerTo = findViewById(R.id.spinner_to)
        tvResult = findViewById(R.id.tv_result)
        tvRateInfo = findViewById(R.id.tv_rate_info)
        tvSwap = findViewById(R.id.tv_swap)

        findViewById<ImageView>(R.id.iv_back).setOnClickListener {
            finish()
        }

        // 设置Spinner适配器 - 简化版（只显示货币代码）
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, currencyList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerFrom.adapter = adapter
        spinnerTo.adapter = adapter

        // 默认：CNY → USD
        spinnerFrom.setSelection(currencyList.indexOf("CNY"))
        spinnerTo.setSelection(currencyList.indexOf("USD"))
    }

    private fun setupListeners() {
        // 金额输入监听
        etAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isLoading) calculate()
            }
        })

        // 货币选择监听
        val onSelectListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isLoading) calculate()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spinnerFrom.onItemSelectedListener = onSelectListener
        spinnerTo.onItemSelectedListener = onSelectListener

        // 交换按钮
        tvSwap.setOnClickListener {
            val fromPos = spinnerFrom.selectedItemPosition
            val toPos = spinnerTo.selectedItemPosition
            spinnerFrom.setSelection(toPos)
            spinnerTo.setSelection(fromPos)
        }

        // 快捷货币点击
        setupQuickCurrencyClicks()
    }

    private fun setupQuickCurrencyClicks() {
        val quickMap = mapOf(
            R.id.quick_usd to "USD",
            R.id.quick_eur to "EUR",
            R.id.quick_gbp to "GBP",
            R.id.quick_jpy to "JPY",
            R.id.quick_hkd to "HKD",
            R.id.quick_cad to "CAD",
            R.id.quick_aud to "AUD",
            R.id.quick_cny to "CNY"
        )

        quickMap.forEach { (id, currency) ->
            findViewById<TextView>(id)?.setOnClickListener {
                // 设置目标货币为点击的货币
                val position = currencyList.indexOf(currency)
                if (position >= 0) {
                    spinnerTo.setSelection(position)
                }
            }
        }
    }

    private fun loadRates() {
        isLoading = true
        apiClient.getRates { success, message, rates ->
            runOnUiThread {
                if (success && rates != null) {
                    // 构建汇率映射表
                    for (rate in rates) {
                        val from = rate.optString("from_currency")
                        val to = rate.optString("to_currency")
                        val value = rate.optDouble("rate")
                        ratesMap["$from$to"] = value
                    }
                    // 补充反向汇率
                    for (rate in rates) {
                        val from = rate.optString("from_currency")
                        val to = rate.optString("to_currency")
                        val value = rate.optDouble("rate")
                        if (value > 0) {
                            ratesMap["$to$from"] = 1.0 / value
                        }
                    }
                    isLoading = false
                    calculate()
                } else {
                    Toast.makeText(this, "获取汇率失败: $message", Toast.LENGTH_SHORT).show()
                    isLoading = false
                }
            }
        }
    }

    private fun calculate() {
        if (isLoading) return

        val fromCurrency = currencyList[spinnerFrom.selectedItemPosition]
        val toCurrency = currencyList[spinnerTo.selectedItemPosition]
        val rateKey = "$fromCurrency$toCurrency"

        val rate = ratesMap[rateKey]
        if (rate == null) {
            tvRateInfo.text = "暂无 ${fromCurrency}/${toCurrency} 汇率"
            tvResult.text = "--"
            return
        }

        // 显示当前汇率
        tvRateInfo.text = String.format("1 %s = %.4f %s", fromCurrency, rate, toCurrency)

        // 计算换算结果
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        val result = amount * rate
        tvResult.text = String.format("%.2f", result)
    }
}