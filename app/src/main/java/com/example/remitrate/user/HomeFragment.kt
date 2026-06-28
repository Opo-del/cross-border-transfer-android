package com.example.remitrate.user

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.content.SharedPreferences
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.MainActivity
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import org.json.JSONObject

class HomeFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var sharedPref: SharedPreferences
    private lateinit var rateAdapter: RateAdapter
    private var ratesList = mutableListOf<JSONObject>()
    private var allRatesList = mutableListOf<JSONObject>()

    private lateinit var homeRecordAdapter: HomeRecordAdapter
    private var recentRecords = mutableListOf<JSONObject>()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())
        sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        // 获取用户名
        val sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "用户") ?: "用户"

        // 显示欢迎信息
        val tvUsername = view.findViewById<TextView>(R.id.tv_username)
        tvUsername.text = username

        // 初始化汇率列表（只显示4条）
        val rvRates = view.findViewById<RecyclerView>(R.id.rv_rates)
        rvRates.layoutManager = LinearLayoutManager(requireContext())
        rvRates.isNestedScrollingEnabled = false  // 禁止RecyclerView内部滚动
        rateAdapter = RateAdapter(ratesList) { rate ->
            // 点击汇率项，跳转到兑换页面
            Toast.makeText(requireContext(), "${rate.optString("from_currency")} → ${rate.optString("to_currency")}", Toast.LENGTH_SHORT).show()
        }
        rvRates.adapter = rateAdapter

        // 设置点击事件
        setupClickListeners(view)

        // 加载汇率数据
        loadRates()

        // 初始化走势图
        setupChart()

        // 初始化最近交易
        initRecentTrades(view)

        // 加载最近交易
        loadRecentTransactions()
    }

    private fun initRecentTrades(view: View) {
        val rvRecentTrades = view.findViewById<RecyclerView>(R.id.rv_recent_trades)
        rvRecentTrades.layoutManager = LinearLayoutManager(requireContext())
        rvRecentTrades.isNestedScrollingEnabled = false
        homeRecordAdapter = HomeRecordAdapter(recentRecords) { record ->
            // 点击跳转到交易详情
            Toast.makeText(requireContext(), "查看详情", Toast.LENGTH_SHORT).show()
        }
        rvRecentTrades.adapter = homeRecordAdapter

        // 查看全部
        view.findViewById<TextView>(R.id.tv_view_all_records)?.setOnClickListener {
            (activity as? MainActivity)?.switchToFragment(R.id.nav_records)
        }
    }

    // 加载最近交易
    private fun loadRecentTransactions() {
        val userId = sharedPref.getInt("userId", 0)
        if (userId == 0) return

        apiClient.getRecentTransactions(userId, 5) { success, message, transactions ->
            requireActivity().runOnUiThread {
                if (success && transactions != null) {
                    recentRecords.clear()
                    recentRecords.addAll(transactions)
                    homeRecordAdapter.updateData(recentRecords)

                    val llEmptyTrade = view?.findViewById<LinearLayout>(R.id.ll_empty_trade)
                    if (recentRecords.isEmpty()) {
                        llEmptyTrade?.visibility = View.VISIBLE
                    } else {
                        llEmptyTrade?.visibility = View.GONE
                    }
                }
            }
        }
    }


    private fun setupClickListeners(view: View) {
        // 快捷操作区
        view.findViewById<LinearLayout>(R.id.ll_exchange_rate)?.setOnClickListener {
            // 跳转到兑换页面（通过Activity切换Fragment）
            (activity as? MainActivity)?.switchToFragment(R.id.nav_exchange)
        }

        view.findViewById<LinearLayout>(R.id.ll_quick_remit)?.setOnClickListener {
            (activity as? MainActivity)?.switchToFragment(R.id.nav_remit)
        }

        view.findViewById<LinearLayout>(R.id.ll_transaction_history)?.setOnClickListener {
            (activity as? MainActivity)?.switchToFragment(R.id.nav_records)
        }

        // 查看全部汇率
        view.findViewById<TextView>(R.id.tv_view_all_rates)?.setOnClickListener {
            (activity as? MainActivity)?.switchToFragment(R.id.nav_exchange)
            Toast.makeText(requireContext(), "查看全部汇率", Toast.LENGTH_SHORT).show()
        }

        // 我的（个人中心）
        view.findViewById<LinearLayout>(R.id.ll_my)?.setOnClickListener {
            (activity as? MainActivity)?.switchToFragment(R.id.nav_profile)
        }

        // 汇率预警
        view.findViewById<LinearLayout>(R.id.ll_rate_alert)?.setOnClickListener {
            val intent = Intent(requireContext(), RateAlertActivity::class.java)
            startActivity(intent)
        }

        // 费率说明
        view.findViewById<LinearLayout>(R.id.ll_fee_info)?.setOnClickListener {
            showFeeInfoDialog()
        }

// 公告点击
        view.findViewById<LinearLayout>(R.id.ll_announcement_1)?.setOnClickListener {
            Toast.makeText(requireContext(), "新用户首笔汇款免手续费活动进行中", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<LinearLayout>(R.id.ll_announcement_2)?.setOnClickListener {
            Toast.makeText(requireContext(), "汇率波动提醒，建议关注实时汇率", Toast.LENGTH_SHORT).show()
        }

        // 汇率计算器入口
        view.findViewById<LinearLayout>(R.id.ll_calculator_entry)?.setOnClickListener {
            // 跳转到汇率计算器页面
            val intent = Intent(requireContext(), CalculatorActivity::class.java)
            startActivity(intent)
        }

        // 汇率走势
        view.findViewById<LinearLayout>(R.id.ll_rate_chart)?.setOnClickListener {
            val intent = Intent(requireContext(), ChartActivity::class.java)
            intent.putExtra("currency_pair", "USD/CNY")
            startActivity(intent)
        }

        // 查看更多走势
        view.findViewById<TextView>(R.id.tv_more_chart)?.setOnClickListener {
            val intent = Intent(requireContext(), ChartActivity::class.java)
            intent.putExtra("currency_pair", "USD/CNY")
            startActivity(intent)
        }
    }

    private fun loadRates() {
        apiClient.getRates { success, message, rates ->
            activity?.runOnUiThread {
                if (success && rates != null) {
                    allRatesList.clear()
                    allRatesList.addAll(rates)

                    // 只显示前4条
                    val top4 = if (rates.size > 4) rates.subList(0, 4) else rates
                    ratesList.clear()
                    ratesList.addAll(top4)
                    rateAdapter.updateData(ratesList)

                    // 更新快捷兑换区域的汇率
                    updateQuickExchangeRate()
                } else {
                    Toast.makeText(requireContext(), "获取汇率失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateQuickExchangeRate() {
        for (rate in allRatesList) {
            val fromCurrency = rate.optString("from_currency")
            val toCurrency = rate.optString("to_currency")
            if (fromCurrency == "USD" && toCurrency == "CNY") {
                val usdToCny = rate.optDouble("rate")
                val tvCurrentRate = view?.findViewById<TextView>(R.id.tv_current_rate)
                tvCurrentRate?.text = String.format("当前汇率: 1 USD = %.4f CNY", usdToCny)
                break
            }
        }
    }
    private fun setupChart() {
        val lineChart = view?.findViewById<LineChart>(R.id.line_chart)
        if (lineChart == null) {
            return
        }

        // 模拟近10天数据
        val entries = mutableListOf<Entry>()
        val mockRates = listOf(7.18, 7.19, 7.21, 7.20, 7.22, 7.23, 7.21, 7.20, 7.19, 7.18)
        val dates = listOf("5/25", "5/26", "5/27", "5/28", "5/29", "5/30", "5/31", "6/1", "6/2", "6/3")

        for (i in mockRates.indices) {
            entries.add(Entry(i.toFloat(), mockRates[i].toFloat()))
        }

        val dataSet = LineDataSet(entries, "USD/CNY")
        dataSet.color = Color.parseColor("#1E88E5")
        dataSet.setCircleColor(Color.parseColor("#1E88E5"))
        dataSet.lineWidth = 2f
        dataSet.circleRadius = 4f
        dataSet.setDrawCircleHole(false)
        dataSet.setDrawValues(false)
        dataSet.setDrawFilled(true)
        dataSet.fillColor = Color.parseColor("#1E88E5")
        dataSet.fillAlpha = 50

        // 设置X轴（日期）
        val xAxis = lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.textSize = 10f
        xAxis.textColor = android.graphics.Color.GRAY
        xAxis.labelCount = 5
        xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                val index = value.toInt()
                if (index >= 0 && index < dates.size) {
                    return dates[index]
                }
                return ""
            }
        }

        // 设置Y轴（汇率值）
        val leftAxis = lineChart.axisLeft
        leftAxis.textSize = 10f
        leftAxis.textColor = android.graphics.Color.GRAY
        leftAxis.setDrawGridLines(true)
        leftAxis.gridColor = android.graphics.Color.parseColor("#DDDDDD")
        leftAxis.labelCount = 4

        val rightAxis = lineChart.axisRight
        rightAxis.isEnabled = false

        // 设置图例
        val legend = lineChart.legend
        legend.isEnabled = true
        legend.textSize = 11f
        legend.form = Legend.LegendForm.CIRCLE
        legend.textColor = android.graphics.Color.GRAY

        // 图表其他配置
        lineChart.description.isEnabled = false
        lineChart.setTouchEnabled(false)
        lineChart.setScaleEnabled(false)
        lineChart.setDragEnabled(false)
        lineChart.extraBottomOffset = 10f
        lineChart.extraTopOffset = 10f

        // 设置数据
        lineChart.data = LineData(dataSet)
        lineChart.invalidate()
    }

    private fun showFeeInfoDialog() {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("💰 费率说明")
            .setMessage("""
            📊 兑换费率
            
            • 手续费：0.1%
            • 最低手续费：¥10
            • 汇率以交易时实时汇率为准
            
            ✈️ 汇款费率
            
            • 手续费：0.1%
            • 最低手续费：¥10
            • 到账时间：1-3个工作日
            • 支持50+国家和地区
            
            💡 温馨提示
            
            • 新用户首笔汇款免手续费
            • 大额汇款可享受优惠费率
            • 具体费率以实际交易为准
        """.trimIndent())
            .setPositiveButton("我知道了", null)
            .show()
    }
}