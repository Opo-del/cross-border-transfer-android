package com.example.remitrate.user.remit

import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import org.json.JSONObject

class RemitFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var sharedPref: SharedPreferences

    private lateinit var etAmount: EditText
    private lateinit var tvRate: TextView
    private lateinit var tvFee: TextView
    private lateinit var tvFinalAmount: TextView
    private lateinit var tvDeliveryTime: TextView
    private lateinit var etRecipientName: EditText
    private lateinit var etBankName: EditText
    private lateinit var etAccountNumber: EditText
    private lateinit var etSwiftCode: EditText
    private lateinit var spinnerCountry: Spinner
    private lateinit var spinnerPurpose: Spinner
    private lateinit var spinnerSavedRecipient: Spinner
    private lateinit var etNotes: EditText
    private lateinit var btnConfirm: Button
    private lateinit var btnSaveRecipient: Button

    private var currentRate = 7.22
    private val feeRate = 0.001
    private val minFee = 10.0
    private val maxPerTransaction = 50000.0
    private var userId = 0

    private val countryList = listOf(
        "美国", "英国", "欧洲", "日本", "加拿大", "澳大利亚",
        "新加坡", "韩国", "德国", "法国", "意大利", "其他"
    )

    private val countryCodeMap = mapOf(
        "美国" to "USD", "英国" to "GBP", "欧洲" to "EUR", "日本" to "JPY",
        "加拿大" to "CAD", "澳大利亚" to "AUD", "新加坡" to "SGD", "韩国" to "KRW",
        "德国" to "EUR", "法国" to "EUR", "意大利" to "EUR", "其他" to "USD"
    )

    private val deliveryTimeMap = mapOf(
        "美国" to "1-2个工作日",
        "英国" to "1-2个工作日",
        "欧洲" to "1-3个工作日",
        "日本" to "1-2个工作日",
        "加拿大" to "2-3个工作日",
        "澳大利亚" to "2-3个工作日",
        "新加坡" to "1-2个工作日",
        "韩国" to "1-2个工作日",
        "德国" to "1-3个工作日",
        "法国" to "1-3个工作日",
        "意大利" to "2-3个工作日",
        "其他" to "3-5个工作日"
    )

    private val purposeList = listOf(
        "个人消费", "留学教育", "旅游", "投资理财", "购房置业",
        "亲属汇款", "商务贸易", "医疗服务", "其他"
    )

    private val savedRecipients = mutableListOf<String>()
    private val savedRecipientsData = mutableMapOf<String, Map<String, String>>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_remit, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())
        sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        userId = sharedPref.getInt("userId", 0)

        initViews(view)
        setupListeners()
        loadRate()
        loadSavedRecipients()
    }

    private fun initViews(view: View) {
        etAmount = view.findViewById(R.id.et_amount)
        tvRate = view.findViewById(R.id.tv_rate)
        tvFee = view.findViewById(R.id.tv_fee)
        tvFinalAmount = view.findViewById(R.id.tv_final_amount)
        tvDeliveryTime = view.findViewById(R.id.tv_delivery_time)
        etRecipientName = view.findViewById(R.id.et_recipient_name)
        etBankName = view.findViewById(R.id.et_bank_name)
        etAccountNumber = view.findViewById(R.id.et_account_number)
        etSwiftCode = view.findViewById(R.id.et_swift_code)
        spinnerCountry = view.findViewById(R.id.spinner_country)
        spinnerPurpose = view.findViewById(R.id.spinner_purpose)
        spinnerSavedRecipient = view.findViewById(R.id.spinner_saved_recipient)
        etNotes = view.findViewById(R.id.et_notes)
        btnConfirm = view.findViewById(R.id.btn_confirm)
        btnSaveRecipient = view.findViewById(R.id.btn_save_recipient)

        // 设置国家选择器
        val countryAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, countryList)
        countryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCountry.adapter = countryAdapter

        // 设置汇款用途选择器
        val purposeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, purposeList)
        purposeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPurpose.adapter = purposeAdapter

        // 设置常用收款人选择器
        val savedAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, savedRecipients)
        savedAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSavedRecipient.adapter = savedAdapter

        // 设置默认值
        spinnerCountry.setSelection(0)
        spinnerPurpose.setSelection(0)

        // 到账时间监听
        spinnerCountry.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val country = countryList[position]
                tvDeliveryTime.text = deliveryTimeMap[country] ?: "1-3个工作日"
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupListeners() {
        setupQuickAmountButtons()

        etAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                calculate()
                checkLimit()
            }
        })

        spinnerSavedRecipient.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    val name = savedRecipients[position]
                    savedRecipientsData[name]?.let { data ->
                        etRecipientName.setText(data["name"])
                        etBankName.setText(data["bank"])
                        etAccountNumber.setText(data["account"])
                        etSwiftCode.setText(data["swift"])
                        val countryPos = countryList.indexOf(data["country"])
                        if (countryPos >= 0) spinnerCountry.setSelection(countryPos)
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnSaveRecipient.setOnClickListener {
            saveRecipient()
        }

        btnConfirm.setOnClickListener {
            confirmRemit()
        }

        requireView().findViewById<LinearLayout>(R.id.ll_rate_chart)?.setOnClickListener {
            Toast.makeText(requireContext(), "汇率走势图开发中", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupQuickAmountButtons() {
        val amounts = mapOf(
            R.id.quick_amount_500 to 500.0,
            R.id.quick_amount_1000 to 1000.0,
            R.id.quick_amount_5000 to 5000.0,
            R.id.quick_amount_10000 to 10000.0
        )

        amounts.forEach { (id, amount) ->
            requireView().findViewById<TextView>(id)?.setOnClickListener {
                etAmount.setText(amount.toInt().toString())
            }
        }
    }

    private fun loadRate() {
        apiClient.getRates { success, message, rates ->
            requireActivity().runOnUiThread {
                if (success && rates != null) {
                    for (rate in rates) {
                        val from = rate.optString("from_currency")
                        val to = rate.optString("to_currency")
                        if (from == "USD" && to == "CNY") {
                            currentRate = rate.optDouble("rate")
                            break
                        }
                    }
                    updateRateDisplay()
                    calculate()
                } else {
                    Toast.makeText(requireContext(), "获取汇率失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateRateDisplay() {
        tvRate.text = String.format("1 USD = %.4f CNY", currentRate)
    }

    private fun calculate() {
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0

        var fee = amount * feeRate
        if (fee < minFee) {
            fee = minFee
        }

        val finalAmount = (amount - fee) * currentRate

        tvFee.text = String.format("¥%.2f (%.1f%%, 最低¥10)", fee, feeRate * 100)
        tvFinalAmount.text = String.format("¥%.2f", finalAmount)
    }

    private fun checkLimit() {
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount > maxPerTransaction) {
            Toast.makeText(requireContext(), "单笔限额 ¥50,000", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadSavedRecipients() {
        val saved = sharedPref.getStringSet("saved_recipients", emptySet()) ?: emptySet()
        savedRecipients.clear()
        savedRecipients.add("-- 选择常用收款人 --")
        savedRecipients.addAll(saved)

        for (name in saved) {
            val nameData = sharedPref.getString("recipient_$name", "") ?: ""
            if (nameData.isNotEmpty()) {
                val parts = nameData.split("|")
                if (parts.size == 5) {
                    savedRecipientsData[name] = mapOf(
                        "name" to parts[0],
                        "bank" to parts[1],
                        "account" to parts[2],
                        "swift" to parts[3],
                        "country" to parts[4]
                    )
                }
            }
        }

        (spinnerSavedRecipient.adapter as? ArrayAdapter<String>)?.notifyDataSetChanged()
    }

    private fun saveRecipient() {
        val name = etRecipientName.text.toString().trim()
        val bank = etBankName.text.toString().trim()
        val account = etAccountNumber.text.toString().trim()
        val swift = etSwiftCode.text.toString().trim()
        val country = countryList[spinnerCountry.selectedItemPosition]

        if (name.isEmpty() || bank.isEmpty() || account.isEmpty() || swift.isEmpty()) {
            Toast.makeText(requireContext(), "请先填写完整的收款信息", Toast.LENGTH_SHORT).show()
            return
        }

        val recipientKey = "$name - $bank"
        val savedSet = sharedPref.getStringSet("saved_recipients", emptySet())?.toMutableSet() ?: mutableSetOf()
        savedSet.add(recipientKey)
        sharedPref.edit().putStringSet("saved_recipients", savedSet).apply()

        val dataString = "$name|$bank|$account|$swift|$country"
        sharedPref.edit().putString("recipient_$recipientKey", dataString).apply()

        Toast.makeText(requireContext(), "已保存收款人: $recipientKey", Toast.LENGTH_SHORT).show()
        loadSavedRecipients()
    }

    private fun confirmRemit() {
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount <= 0) {
            Toast.makeText(requireContext(), "请输入汇款金额", Toast.LENGTH_SHORT).show()
            return
        }

        if (amount > maxPerTransaction) {
            Toast.makeText(requireContext(), "单笔限额 ¥50,000", Toast.LENGTH_SHORT).show()
            return
        }

        val recipientName = etRecipientName.text.toString().trim()
        if (recipientName.isEmpty()) {
            Toast.makeText(requireContext(), "请输入收款人姓名", Toast.LENGTH_SHORT).show()
            return
        }

        val bankName = etBankName.text.toString().trim()
        if (bankName.isEmpty()) {
            Toast.makeText(requireContext(), "请输入收款银行", Toast.LENGTH_SHORT).show()
            return
        }

        val accountNumber = etAccountNumber.text.toString().trim()
        if (accountNumber.isEmpty()) {
            Toast.makeText(requireContext(), "请输入银行账号", Toast.LENGTH_SHORT).show()
            return
        }

        val swiftCode = etSwiftCode.text.toString().trim()
        if (swiftCode.isEmpty()) {
            Toast.makeText(requireContext(), "请输入SWIFT/BIC代码", Toast.LENGTH_SHORT).show()
            return
        }

        val country = countryList[spinnerCountry.selectedItemPosition]
        val toCurrency = countryCodeMap[country] ?: "USD"
        val purpose = purposeList[spinnerPurpose.selectedItemPosition]
        val notes = etNotes.text.toString().trim()

        val fee = if (amount * feeRate < minFee) minFee else amount * feeRate
        val finalAmount = (amount - fee) * currentRate

        // 先弹出确认对话框
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("确认汇款")
            .setMessage("""
            汇款详情：
            
            汇款金额：¥${String.format("%.2f", amount)}
            汇率：1 USD = ${String.format("%.4f", currentRate)} CNY
            手续费：¥${String.format("%.2f", fee)}
            预计到账：${String.format("%.2f", finalAmount)} $toCurrency
            
            收款信息：
            收款人：$recipientName
            银行：$bankName
            账号：$accountNumber
            SWIFT：$swiftCode
            国家：$country
            
            汇款用途：$purpose
            ${if (notes.isNotEmpty()) "附言：$notes" else ""}
            
            确认提交汇款申请吗？
        """.trimIndent())
            .setPositiveButton("确认汇款") { _, _ ->
                // 用户确认后，保存到数据库
                saveRemitToDatabase(
                    amount, fee, finalAmount, toCurrency,
                    recipientName, bankName, accountNumber, swiftCode,
                    country, purpose, notes
                )
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun saveRemitToDatabase(
        amount: Double,
        fee: Double,
        finalAmount: Double,
        toCurrency: String,
        recipientName: String,
        bankName: String,
        accountNumber: String,
        swiftCode: String,
        country: String,
        purpose: String,
        notes: String
    ) {
        val transactionData = JSONObject().apply {
            put("user_id", userId)
            put("type", "remit")
            put("from_currency", "CNY")
            put("to_currency", toCurrency)
            put("from_amount", amount)
            put("to_amount", finalAmount)
            put("rate", currentRate)
            put("fee", fee)
            put("status", "processing")
            put("recipient_name", recipientName)
            put("recipient_bank", bankName)
            put("recipient_account", accountNumber)
            put("swift_code", swiftCode)
            put("recipient_country", country)
            put("purpose", purpose)
            put("notes", notes)
        }

        apiClient.createTransaction(transactionData) { success, message, data ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "汇款申请已提交！\n预计到账金额: ${String.format("%.2f", finalAmount)} $toCurrency", Toast.LENGTH_LONG).show()

                    // 清空表单
                    etAmount.setText("")
                    etRecipientName.setText("")
                    etBankName.setText("")
                    etAccountNumber.setText("")
                    etSwiftCode.setText("")
                    etNotes.setText("")
                    spinnerCountry.setSelection(0)
                    spinnerPurpose.setSelection(0)
                } else {
                    Toast.makeText(requireContext(), "提交失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}