package com.example.remitrate.user.mine

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.remitrate.R
import com.example.remitrate.MainActivity
import com.example.remitrate.common.ApiClient
import com.example.remitrate.common.LoginActivity
import org.json.JSONObject

class ProfileFragment : Fragment() {

    private lateinit var apiClient: ApiClient

    private lateinit var tvUsername: TextView
    private lateinit var tvPhone: TextView
    private lateinit var tvTotalAsset: TextView
    private lateinit var tvTotalProfit: TextView
    private lateinit var tvTradeCount: TextView
    private lateinit var btnLogout: Button
    private lateinit var tvTotalRemit: TextView
    private lateinit var tvTotalExchange: TextView

    private var userId = 0
    private var username = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        val sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        userId = sharedPref.getInt("userId", 0)
        username = sharedPref.getString("username", "用户") ?: "用户"

        initViews(view)
        setupListeners()
        loadUserData()
        loadStatistics()
    }

    private fun initViews(view: View) {
        tvUsername = view.findViewById(R.id.tv_username)
        tvPhone = view.findViewById(R.id.tv_phone)
        tvTotalRemit = view.findViewById(R.id.tv_total_remit)
        tvTotalExchange = view.findViewById(R.id.tv_total_exchange)
        tvTradeCount = view.findViewById(R.id.tv_trade_count)
        btnLogout = view.findViewById(R.id.btn_logout)

        tvUsername.text = username
    }

    private fun setupListeners() {
        // 顶部编辑资料按钮
        view?.findViewById<TextView>(R.id.tv_edit_profile)?.setOnClickListener {
            val intent = Intent(requireContext(), PersonalInfoActivity::class.java)
            startActivity(intent)
        }

        // 编辑资料
        view?.findViewById<LinearLayout>(R.id.ll_personal_info)?.setOnClickListener {
            val intent = Intent(requireContext(), PersonalInfoActivity::class.java)
            startActivity(intent)
        }

        // 交易记录
        view?.findViewById<LinearLayout>(R.id.ll_my_records)?.setOnClickListener {
            (activity as? MainActivity)?.switchToFragment(R.id.nav_records)
        }

        // 我的通知
        view?.findViewById<LinearLayout>(R.id.ll_notifications)?.setOnClickListener {
            val intent = Intent(requireContext(), NotificationsActivity::class.java)
            startActivity(intent)
        }

        // 安全设置
        view?.findViewById<LinearLayout>(R.id.ll_security)?.setOnClickListener {
            Toast.makeText(requireContext(), "安全设置开发中", Toast.LENGTH_SHORT).show()
        }

        // 帮助中心
        view?.findViewById<LinearLayout>(R.id.ll_help)?.setOnClickListener {
            Toast.makeText(requireContext(), "帮助中心开发中", Toast.LENGTH_SHORT).show()
        }

        // 退出登录
        btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun loadUserData() {
        apiClient.getUserInfo(userId) { success, message, userData ->
            requireActivity().runOnUiThread {
                if (success && userData != null) {
                    val phone = userData.optString("phone")
                    if (phone.isNotEmpty() && phone != "null") {
                        tvPhone.text = phone
                    } else {
                        tvPhone.text = "未绑定手机号"
                    }
                } else {
                    tvPhone.text = "未绑定手机号"
                }
            }
        }
    }

    private fun loadStatistics() {
        apiClient.getUserStats(userId) { success, message, stats ->
            requireActivity().runOnUiThread {
                if (success && stats != null) {
                    val totalRemit = stats.optDouble("total_remit", 0.0)
                    val totalExchange = stats.optDouble("total_exchange", 0.0)
                    val tradeCount = stats.optInt("trade_count", 0)

                    tvTotalRemit.text = String.format("¥%.2f", totalRemit)
                    tvTotalExchange.text = String.format("¥%.2f", totalExchange)
                    tvTradeCount.text = tradeCount.toString()
                } else {
                    // 使用模拟数据
                    tvTotalRemit.text = "¥8,500.00"
                    tvTotalExchange.text = "¥4,080.00"
                    tvTradeCount.text = "8"
                }
            }
        }
    }

    private fun showLogoutDialog() {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("退出登录")
            .setMessage("确定要退出登录吗？")
            .setPositiveButton("确定") { _, _ ->
                logout()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun logout() {
        // 清除本地存储
        val sharedPref = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        sharedPref.edit().clear().apply()

        // 跳转到登录页
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        Toast.makeText(requireContext(), "已退出登录", Toast.LENGTH_SHORT).show()
    }
}