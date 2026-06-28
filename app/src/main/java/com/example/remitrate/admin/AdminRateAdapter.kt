package com.example.remitrate.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import org.json.JSONObject

class AdminRateAdapter(
    private var rates: List<JSONObject>,
    private val onEditClick: (JSONObject) -> Unit,
    private val onDeleteClick: (JSONObject) -> Unit
) : RecyclerView.Adapter<AdminRateAdapter.RateViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RateViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_rate, parent, false)
        return RateViewHolder(view)
    }

    override fun onBindViewHolder(holder: RateViewHolder, position: Int) {
        val rate = rates[position]

        val fromCurrency = rate.optString("from_currency")
        val toCurrency = rate.optString("to_currency")
        val exchangeRate = rate.optDouble("rate")
        val buyRate = rate.optDouble("buy_rate")
        val sellRate = rate.optDouble("sell_rate")
        val updateTime = rate.optString("update_time", "")

        holder.tvCurrencyPair.text = "$fromCurrency/$toCurrency"
        holder.tvRate.text = String.format("%.4f", exchangeRate)
        holder.tvBuy.text = String.format("买:%.4f", buyRate)
        holder.tvSell.text = String.format("卖:%.4f", sellRate)

        val timeStr = if (updateTime.length > 16) {
            updateTime.substring(0, 16).replace("T", " ")
        } else {
            updateTime
        }
        holder.tvUpdateTime.text = timeStr

        holder.tvEdit.setOnClickListener {
            onEditClick(rate)
        }

        holder.tvDelete.setOnClickListener {
            onDeleteClick(rate)
        }
    }

    override fun getItemCount(): Int = rates.size

    fun updateData(newRates: List<JSONObject>) {
        rates = newRates
        notifyDataSetChanged()
    }

    class RateViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCurrencyPair: TextView = itemView.findViewById(R.id.tv_currency_pair)
        val tvRate: TextView = itemView.findViewById(R.id.tv_rate)
        val tvBuy: TextView = itemView.findViewById(R.id.tv_buy)
        val tvSell: TextView = itemView.findViewById(R.id.tv_sell)
        val tvUpdateTime: TextView = itemView.findViewById(R.id.tv_update_time)
        val tvEdit: TextView = itemView.findViewById(R.id.tv_edit)
        val tvDelete: TextView = itemView.findViewById(R.id.tv_delete)
    }
}