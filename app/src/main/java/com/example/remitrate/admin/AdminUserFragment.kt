package com.example.remitrate.admin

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
import com.google.android.material.tabs.TabLayout
import org.json.JSONObject

class AdminUserFragment : Fragment() {

    private lateinit var apiClient: ApiClient
    private lateinit var rvUsers: RecyclerView
    private lateinit var llEmpty: LinearLayout
    private lateinit var tvTotalUsers: TextView
    private lateinit var tvActiveUsers: TextView
    private lateinit var tvNewUsers: TextView
    private lateinit var etSearch: EditText
    private lateinit var tvSearch: TextView
    private lateinit var tabLayout: TabLayout
    private lateinit var tvAddUser: TextView

    private lateinit var adapter: AdminUserAdapter
    private var allUsers = mutableListOf<JSONObject>()
    private var filteredUsers = mutableListOf<JSONObject>()

    private var currentTab = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_admin_user, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient(requireContext())

        initViews(view)
        setupListeners(view)
        setupTabLayout(view)
        loadUsers()
    }

    private fun initViews(view: View) {
        rvUsers = view.findViewById(R.id.rv_users)
        llEmpty = view.findViewById(R.id.ll_empty)
        tvTotalUsers = view.findViewById(R.id.tv_total_users)
        tvActiveUsers = view.findViewById(R.id.tv_active_users)
        tvNewUsers = view.findViewById(R.id.tv_new_users)
        etSearch = view.findViewById(R.id.et_search)
        tvSearch = view.findViewById(R.id.tv_search)
        tabLayout = view.findViewById(R.id.tab_layout)
        tvAddUser = view.findViewById(R.id.tv_add_user)

        rvUsers.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminUserAdapter(
            filteredUsers,
            { user -> showUserDetail(user) },
            { user -> showResetPwdDialog(user) }
        )
        rvUsers.adapter = adapter
    }

    private fun setupTabLayout(view: View) {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                filterUsers()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupListeners(view: View) {
        // 添加用户
        tvAddUser.setOnClickListener {
            showAddUserDialog()
        }

        // 搜索
        tvSearch.setOnClickListener {
            filterUsers()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterUsers()
            }
        })
    }

    private fun loadUsers() {
        apiClient.getAllUsers { success, message, users ->
            requireActivity().runOnUiThread {
                if (success && users != null) {
                    allUsers.clear()
                    allUsers.addAll(users)
                    filterUsers()
                    updateStatistics()
                } else {
                    Toast.makeText(requireContext(), "获取用户列表失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun filterUsers() {
        val keyword = etSearch.text.toString().trim().lowercase()

        filteredUsers.clear()

        val roleFilter = when (currentTab) {
            1 -> "user"
            2 -> "admin"
            else -> null
        }

        filteredUsers.addAll(allUsers.filter { user ->
            val role = user.optString("role", "user")
            val roleMatch = roleFilter == null || role == roleFilter

            val username = user.optString("username", "").lowercase()
            val phone = user.optString("phone", "")
            val keywordMatch = keyword.isEmpty() || username.contains(keyword) || phone.contains(keyword)

            roleMatch && keywordMatch
        })

        adapter.updateData(filteredUsers)
        updateEmptyState()
    }

    private fun updateStatistics() {
        val total = allUsers.size
        val active = allUsers.count { it.optString("status") == "active" }
        val newCount = allUsers.count { user ->
            val createdAt = user.optString("created_at", "")
            createdAt.startsWith(java.time.LocalDate.now().toString().substring(0, 7))
        }

        tvTotalUsers.text = total.toString()
        tvActiveUsers.text = active.toString()
        tvNewUsers.text = newCount.toString()
    }

    private fun updateEmptyState() {
        if (filteredUsers.isEmpty()) {
            rvUsers.visibility = View.GONE
            llEmpty.visibility = View.VISIBLE
        } else {
            rvUsers.visibility = View.VISIBLE
            llEmpty.visibility = View.GONE
        }
    }

    /**
     * 显示添加用户对话框
     */
    private fun showAddUserDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_user, null)

        val etUsername = dialogView.findViewById<EditText>(R.id.et_username)
        val etPassword = dialogView.findViewById<EditText>(R.id.et_password)
        val etPhone = dialogView.findViewById<EditText>(R.id.et_phone)
        val etEmail = dialogView.findViewById<EditText>(R.id.et_email)
        val rgRole = dialogView.findViewById<RadioGroup>(R.id.rg_role)
        val btnConfirm = dialogView.findViewById<TextView>(R.id.btn_confirm)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btn_cancel)

        val dialog = android.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnConfirm.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val role = if (rgRole.checkedRadioButtonId == R.id.rb_admin) "admin" else "user"

            // 验证
            if (username.isEmpty()) {
                Toast.makeText(requireContext(), "请输入用户名", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (username.length < 3) {
                Toast.makeText(requireContext(), "用户名至少3位", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                Toast.makeText(requireContext(), "请输入密码", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(requireContext(), "密码至少6位", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            addUser(username, password, phone, email, role, dialog)
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    /**
     * 添加用户到服务器
     */
    private fun addUser(username: String, password: String, phone: String, email: String, role: String, dialog: android.app.AlertDialog) {
        apiClient.registerUser(username, password, phone, email, role) { success, message ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "✅ 用户添加成功", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadUsers()
                } else {
                    Toast.makeText(requireContext(), "添加失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showUserDetail(user: JSONObject) {
        val username = user.optString("username", "未知")
        val phone = user.optString("phone", "未绑定")
        val email = user.optString("email", "未设置")
        val role = if (user.optString("role") == "admin") "管理员" else "普通用户"
        val status = user.optString("status", "active")
        val statusText = when (status) {
            "active" -> "✅ 正常"
            "inactive" -> "⛔ 已停用"
            "banned" -> "🚫 已封禁"
            else -> status
        }
        val createdAt = user.optString("created_at", "")
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("👤 用户详情")
            .setMessage("""
                用户名：$username
                角色：$role
                状态：$statusText
                手机号：$phone
                邮箱：$email
                注册时间：$timeStr
            """.trimIndent())
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun showResetPwdDialog(user: JSONObject) {
        val username = user.optString("username", "未知")

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("重置密码")
            .setMessage("确定要重置用户 '$username' 的密码吗？\n重置后密码为：123456")
            .setPositiveButton("确定") { _, _ ->
                resetPassword(user)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun resetPassword(user: JSONObject) {
        val userId = user.optInt("id")
        val username = user.optString("username", "未知")

        apiClient.resetUserPassword(userId, "123456") { success, message, _ ->
            requireActivity().runOnUiThread {
                if (success) {
                    Toast.makeText(requireContext(), "用户 $username 密码已重置为 123456", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(requireContext(), "重置失败: $message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}