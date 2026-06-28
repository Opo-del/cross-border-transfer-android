package com.example.remitrate.user

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import org.json.JSONObject

class RateAdapter(
    private var rates: List<JSONObject>,
    private val onItemClick: (JSONObject) -> Unit
) : RecyclerView.Adapter<RateAdapter.RateViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RateViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rate, parent, false)
        return RateViewHolder(view)
    }

    override fun onBindViewHolder(holder: RateViewHolder, position: Int) {
        val rate = rates[position]

        val fromCurrency = rate.optString("from_currency")
        val toCurrency = rate.optString("to_currency")
        val exchangeRate = rate.optDouble("rate")

        // 货币图标
        val currencyIcons = mapOf(
            "USD" to "💵",
            "EUR" to "💶",
            "GBP" to "💷",
            "JPY" to "💴",
            "CNY" to "💰",
            "HKD" to "🇭🇰",
            "CAD" to "🍁",
            "AUD" to "🦘"
        )
        val icon = currencyIcons[fromCurrency] ?: "💵"
        holder.tvIcon.text = icon

        holder.tvCurrencyPair.text = "$fromCurrency/$toCurrency"
        holder.tvRate.text = String.format("%.4f", exchangeRate)
        holder.tvUpdateTime.text = "实时汇率"

        holder.itemView.setOnClickListener {
            onItemClick(rate)
        }
    }

    override fun getItemCount(): Int = rates.size

    fun updateData(newRates: List<JSONObject>) {
        rates = newRates
        notifyDataSetChanged()
    }

    class RateViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
        val tvCurrencyPair: TextView = itemView.findViewById(R.id.tv_currency_pair)
        val tvRate: TextView = itemView.findViewById(R.id.tv_rate)
        val tvUpdateTime: TextView = itemView.findViewById(R.id.tv_update_time)
    }
}