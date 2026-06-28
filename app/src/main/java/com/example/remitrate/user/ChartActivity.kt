package com.example.remitrate.user

import android.graphics.Color
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.remitrate.R
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet

class ChartActivity : AppCompatActivity() {

    private lateinit var lineChart: LineChart
    private lateinit var tvCurrencyPair: TextView
    private lateinit var tvCurrentRate: TextView
    private lateinit var tvChange: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chart)

        val currencyPair = intent.getStringExtra("currency_pair") ?: "USD/CNY"

        lineChart = findViewById(R.id.line_chart)
        tvCurrencyPair = findViewById(R.id.tv_currency_pair)
        tvCurrentRate = findViewById(R.id.tv_current_rate)
        tvChange = findViewById(R.id.tv_change)

        findViewById<ImageView>(R.id.iv_back).setOnClickListener {
            finish()
        }

        tvCurrencyPair.text = currencyPair

        // 模拟数据（实际应从后端获取历史汇率）
        setupChart()
        setupChartData()
    }

    private fun setupChart() {
        // 图表基础配置
        lineChart.setTouchEnabled(true)
        lineChart.isDragEnabled = true
        lineChart.setScaleEnabled(true)
        lineChart.setPinchZoom(true)
        lineChart.description.isEnabled = false
        lineChart.setBackgroundColor(Color.WHITE)

        // X轴配置
        val xAxis = lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.textSize = 10f
        xAxis.textColor = Color.GRAY

        // Y轴配置
        val leftAxis = lineChart.axisLeft
        leftAxis.setDrawGridLines(true)
        leftAxis.textSize = 10f
        leftAxis.textColor = Color.GRAY

        val rightAxis = lineChart.axisRight
        rightAxis.isEnabled = false

        // 图例
        val legend = lineChart.legend
        legend.isEnabled = true
        legend.textSize = 12f
    }

    private fun setupChartData() {
        // 模拟近30天的汇率数据（实际应从API获取）
        val entries = mutableListOf<Entry>()

        // 模拟 USD/CNY 近30天数据（在7.18-7.25之间波动）
        val mockRates = listOf(
            7.18, 7.19, 7.21, 7.20, 7.22, 7.23, 7.21,
            7.20, 7.19, 7.18, 7.20, 7.22, 7.23, 7.24,
            7.25, 7.24, 7.22, 7.21, 7.23, 7.24, 7.22,
            7.21, 7.20, 7.19, 7.21, 7.22, 7.23, 7.22, 7.21, 7.20
        )

        for (i in mockRates.indices) {
            entries.add(Entry(i.toFloat(), mockRates[i].toFloat()))
        }

        // 当前汇率
        val currentRate = mockRates.last()
        tvCurrentRate.text = String.format("%.4f", currentRate)

        // 涨跌幅
        val firstRate = mockRates.first()
        val change = currentRate - firstRate
        val changePercent = (change / firstRate) * 100

        if (change >= 0) {
            tvChange.text = String.format("+%.2f (+%.2f%%)", change, changePercent)
            tvChange.setTextColor(Color.parseColor("#4CAF50"))
        } else {
            tvChange.text = String.format("%.2f (%.2f%%)", change, changePercent)
            tvChange.setTextColor(Color.parseColor("#F44336"))
        }

        // 创建数据集
        val dataSet = LineDataSet(entries, "USD/CNY 汇率")
        dataSet.color = Color.parseColor("#1E88E5")
        dataSet.setCircleColor(Color.parseColor("#1E88E5"))
        dataSet.lineWidth = 2f
        dataSet.circleRadius = 4f
        dataSet.setDrawCircleHole(false)
        dataSet.valueTextSize = 9f
        dataSet.setDrawValues(false)
        dataSet.setDrawFilled(true)
        dataSet.fillColor = Color.parseColor("#1E88E5")
        dataSet.fillAlpha = 50

        // 设置X轴标签
        val xAxis = lineChart.xAxis
        xAxis.valueFormatter = object : ValueFormatter() {
            private val days = listOf("5/1", "5/5", "5/10", "5/15", "5/20", "5/25", "5/30")
            override fun getFormattedValue(value: Float): String {
                val index = value.toInt()
                return if (index % 5 == 0 && index < days.size) days[index / 5] else ""
            }
        }

        val dataSets: List<ILineDataSet> = listOf(dataSet)
        val lineData = LineData(dataSets)
        lineChart.data = lineData
        lineChart.invalidate()
    }
}