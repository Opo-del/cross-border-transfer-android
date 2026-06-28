package com.example.remitrate.user

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R

class RateAlertActivity : AppCompatActivity() {

    private lateinit var rvAlerts: RecyclerView
    private lateinit var llEmpty: LinearLayout
    private lateinit var tvTotal: TextView
    private lateinit var tvActive: TextView
    private lateinit var tvPending: TextView

    private val alerts = mutableListOf<AlertItem>()
    private var alertIdCounter = 1

    data class AlertItem(
        val id: Int,
        val fromCurrency: String,
        val toCurrency: String,
        val targetRate: Double,
        val condition: String,
        var status: String,
        var currentRate: Double
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rate_alert)

        initViews()
        setupListeners()
        loadMockData()
    }

    private fun initViews() {
        rvAlerts = findViewById(R.id.rv_alerts)
        llEmpty = findViewById(R.id.ll_empty)
        tvTotal = findViewById(R.id.tv_total)
        tvActive = findViewById(R.id.tv_active)
        tvPending = findViewById(R.id.tv_pending)

        findViewById<TextView>(R.id.iv_back).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tv_add_alert).setOnClickListener {
            showAddAlertDialog()
        }

        rvAlerts.layoutManager = LinearLayoutManager(this)
        rvAlerts.adapter = AlertAdapter(alerts) { alert ->
            deleteAlert(alert)
        }
    }

    private fun setupListeners() {
        // 无需额外设置
    }

    private fun loadMockData() {
        alerts.addAll(listOf(
            AlertItem(
                id = alertIdCounter++,
                fromCurrency = "USD",
                toCurrency = "CNY",
                targetRate = 7.20,
                condition = "below",
                status = "active",
                currentRate = 7.22
            ),
            AlertItem(
                id = alertIdCounter++,
                fromCurrency = "EUR",
                toCurrency = "CNY",
                targetRate = 7.80,
                condition = "above",
                status = "active",
                currentRate = 7.81
            ),
            AlertItem(
                id = alertIdCounter++,
                fromCurrency = "GBP",
                toCurrency = "CNY",
                targetRate = 9.00,
                condition = "below",
                status = "triggered",
                currentRate = 8.95
            )
        ))

        updateUI()
    }

    private fun showAddAlertDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_alert, null)

        val etFromCurrency = dialogView.findViewById<EditText>(R.id.et_from_currency)
        val etToCurrency = dialogView.findViewById<EditText>(R.id.et_to_currency)
        val etTargetRate = dialogView.findViewById<EditText>(R.id.et_target_rate)
        val rgCondition = dialogView.findViewById<RadioGroup>(R.id.rg_condition)

        AlertDialog.Builder(this)
            .setTitle("添加汇率预警")
            .setView(dialogView)
            .setPositiveButton("添加") { _, _ ->
                val fromCurrency = etFromCurrency.text.toString().trim().uppercase()
                val toCurrency = etToCurrency.text.toString().trim().uppercase()
                val targetRateStr = etTargetRate.text.toString().trim()
                val condition = if (rgCondition.checkedRadioButtonId == R.id.rb_above) "above" else "below"

                if (fromCurrency.isEmpty() || toCurrency.isEmpty()) {
                    Toast.makeText(this, "请输入货币对", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (targetRateStr.isEmpty()) {
                    Toast.makeText(this, "请输入目标汇率", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val targetRate = targetRateStr.toDoubleOrNull()
                if (targetRate == null) {
                    Toast.makeText(this, "请输入有效汇率", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // 模拟当前汇率（使用固定值代替 random）
                val currentRate = targetRate + 0.03

                alerts.add(AlertItem(
                    id = alertIdCounter++,
                    fromCurrency = fromCurrency,
                    toCurrency = toCurrency,
                    targetRate = targetRate,
                    condition = condition,
                    status = "active",
                    currentRate = currentRate
                ))

                updateUI()
                Toast.makeText(this, "✅ 预警已添加", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun updateUI() {
        val total = alerts.size
        val triggered = alerts.count { it.status == "triggered" }
        val pending = alerts.count { it.status == "active" }

        tvTotal.text = total.toString()
        tvActive.text = triggered.toString()
        tvPending.text = pending.toString()

        if (alerts.isEmpty()) {
            rvAlerts.visibility = View.GONE
            llEmpty.visibility = View.VISIBLE
        } else {
            rvAlerts.visibility = View.VISIBLE
            llEmpty.visibility = View.GONE
            rvAlerts.adapter?.notifyDataSetChanged()
        }
    }

    private fun deleteAlert(alert: AlertItem) {
        AlertDialog.Builder(this)
            .setTitle("删除预警")
            .setMessage("确定要删除 ${alert.fromCurrency}/${alert.toCurrency} 的汇率预警吗？")
            .setPositiveButton("删除") { _, _ ->
                alerts.removeAll { it.id == alert.id }
                updateUI()
                Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // 适配器类
    inner class AlertAdapter(
        private val data: List<AlertItem>,
        private val onDelete: (AlertItem) -> Unit
    ) : RecyclerView.Adapter<AlertAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_rate_alert, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val alert = data[position]

            holder.tvCurrencyPair.text = "${alert.fromCurrency}/${alert.toCurrency}"

            if (alert.status == "active") {
                holder.tvStatus.text = "🔵 监控中"
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#1E88E5"))
            } else {
                holder.tvStatus.text = "🔔 已触发"
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
            }

            val conditionText = if (alert.condition == "above") "高于" else "低于"
            holder.tvCondition.text = "条件：$conditionText ${String.format("%.4f", alert.targetRate)}"
            holder.tvCurrentRate.text = "当前：${String.format("%.4f", alert.currentRate)}"

            holder.tvDelete.setOnClickListener {
                onDelete(alert)
            }
        }

        override fun getItemCount(): Int = data.size

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvCurrencyPair: TextView = itemView.findViewById(R.id.tv_currency_pair)
            val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
            val tvCondition: TextView = itemView.findViewById(R.id.tv_condition)
            val tvCurrentRate: TextView = itemView.findViewById(R.id.tv_current_rate)
            val tvDelete: TextView = itemView.findViewById(R.id.tv_delete)
        }
    }
}