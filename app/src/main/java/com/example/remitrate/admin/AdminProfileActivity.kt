package com.example.remitrate.admin

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import com.example.remitrate.common.LoginActivity
import org.json.JSONObject

class AdminProfileActivity : AppCompatActivity() {

    private lateinit var apiClient: ApiClient

    private lateinit var tvAdminName: TextView
    private lateinit var tvAdminRole: TextView
    private lateinit var etUsername: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText
    private lateinit var etCurrentPwd: EditText
    private lateinit var etNewPwd: EditText
    private lateinit var etConfirmPwd: EditText
    private lateinit var btnSave: Button
    private lateinit var btnLogout: Button

    private var userId = 0
    private var originalData = JSONObject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_profile)

        apiClient = ApiClient(this)

        val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
        userId = sharedPref.getInt("userId", 0)

        initViews()
        loadUserInfo()
    }

    private fun initViews() {
        tvAdminName = findViewById(R.id.tv_admin_name)
        tvAdminRole = findViewById(R.id.tv_admin_role)
        etUsername = findViewById(R.id.et_username)
        etPhone = findViewById(R.id.et_phone)
        etEmail = findViewById(R.id.et_email)
        etCurrentPwd = findViewById(R.id.et_current_pwd)
        etNewPwd = findViewById(R.id.et_new_pwd)
        etConfirmPwd = findViewById(R.id.et_confirm_pwd)
        btnSave = findViewById(R.id.btn_save)
        btnLogout = findViewById(R.id.btn_logout)

        findViewById<TextView>(R.id.iv_back).setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveProfile()
        }

        btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun loadUserInfo() {
        apiClient.getUserInfo(userId) { success, message, userData ->
            runOnUiThread {
                if (success && userData != null) {
                    originalData = userData

                    val username = userData.optString("username", "")
                    val phone = userData.optString("phone", "")
                    val email = userData.optString("email", "")
                    val role = userData.optString("role", "admin")

                    tvAdminName.text = username
                    tvAdminRole.text = if (role == "admin") "管理员" else "用户"
                    etUsername.setText(username)
                    etPhone.setText(phone)
                    etEmail.setText(email)
                } else {
                    Toast.makeText(this, "获取用户信息失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveProfile() {
        val username = etUsername.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val currentPwd = etCurrentPwd.text.toString().trim()
        val newPwd = etNewPwd.text.toString().trim()
        val confirmPwd = etConfirmPwd.text.toString().trim()

        if (username.isEmpty()) {
            Toast.makeText(this, "请输入用户名", Toast.LENGTH_SHORT).show()
            return
        }

        // 检查是否修改了密码
        val isChangingPassword = currentPwd.isNotEmpty() || newPwd.isNotEmpty() || confirmPwd.isNotEmpty()

        if (isChangingPassword) {
            if (currentPwd.isEmpty() || newPwd.isEmpty() || confirmPwd.isEmpty()) {
                Toast.makeText(this, "修改密码请填写所有密码字段", Toast.LENGTH_SHORT).show()
                return
            }
            if (newPwd.length < 6) {
                Toast.makeText(this, "新密码至少6位", Toast.LENGTH_SHORT).show()
                return
            }
            if (newPwd != confirmPwd) {
                Toast.makeText(this, "两次输入的新密码不一致", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // 构建修改内容预览
        val changes = StringBuilder()
        if (username != originalData.optString("username")) {
            changes.append("用户名: ${originalData.optString("username")} → $username\n")
        }
        if (phone != originalData.optString("phone")) {
            changes.append("手机号: ${originalData.optString("phone")} → $phone\n")
        }
        if (email != originalData.optString("email")) {
            changes.append("邮箱: ${originalData.optString("email")} → $email\n")
        }
        if (isChangingPassword) {
            changes.append("密码: 已修改\n")
        }

        if (changes.isEmpty()) {
            Toast.makeText(this, "未检测到修改", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("确认修改")
            .setMessage("您确定要修改以下信息吗？\n\n$changes")
            .setPositiveButton("确认修改") { _, _ ->
                if (isChangingPassword) {
                    updateProfileWithPassword(username, phone, email, currentPwd, newPwd)
                } else {
                    updateProfile(username, phone, email)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun updateProfile(username: String, phone: String, email: String) {
        val updateData = JSONObject().apply {
            put("user_id", userId)
            put("username", username)
            put("phone", phone)
            put("email", email)
        }

        apiClient.updateUserInfo(updateData) { success, message, data ->
            runOnUiThread {
                if (success) {
                    Toast.makeText(this, "✅ 保存成功", Toast.LENGTH_SHORT).show()

                    val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
                    sharedPref.edit().putString("username", username).apply()

                    finish()
                } else {
                    Toast.makeText(this, "保存失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateProfileWithPassword(username: String, phone: String, email: String, currentPwd: String, newPwd: String) {
        val updateData = JSONObject().apply {
            put("user_id", userId)
            put("username", username)
            put("phone", phone)
            put("email", email)
            put("current_password", currentPwd)
            put("new_password", newPwd)
        }

        apiClient.updateUserInfoWithPassword(updateData) { success, message, data ->
            runOnUiThread {
                if (success) {
                    Toast.makeText(this, "✅ 保存成功，密码已更新", Toast.LENGTH_SHORT).show()

                    val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
                    sharedPref.edit().putString("username", username).apply()

                    finish()
                } else {
                    Toast.makeText(this, "保存失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("退出登录")
            .setMessage("确定要退出登录吗？")
            .setPositiveButton("确定") { _, _ ->
                logout()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun logout() {
        val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
        sharedPref.edit().clear().apply()

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        Toast.makeText(this, "已退出登录", Toast.LENGTH_SHORT).show()
        finish()
    }
}