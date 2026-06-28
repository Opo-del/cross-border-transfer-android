package com.example.remitrate.common

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import com.example.remitrate.MainActivity
import com.example.remitrate.R
import com.example.remitrate.admin.AdminMainActivity
import org.json.JSONObject
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

class LoginActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etAccount: EditText = findViewById(R.id.et_account)
        val etPwd: EditText = findViewById(R.id.et_pwd)
        val rgRole: RadioGroup = findViewById(R.id.rg_role)
        val btnLogin: Button = findViewById(R.id.btn_login)
        val btnRegister: TextView = findViewById(R.id.btn_register)

        btnLogin.setOnClickListener {
            val username = etAccount.text.toString().trim()
            val password = etPwd.text.toString().trim()
            val isAdmin = rgRole.checkedRadioButtonId == R.id.rb_admin

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "请输入用户名和密码", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 在子线程中请求后端
            Thread {
                loginToServer(username, password, isAdmin)
            }.start()
        }

        btnRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loginToServer(username: String, password: String, selectedIsAdmin: Boolean) {
        var connection: HttpURLConnection? = null
        try {
            // 后端地址（Android模拟器用10.0.2.2访问本机localhost）
            // 把原来的地址改成
            val url = URL("http://10.133.1.186:5000/api/login")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            // 构建请求体
            val jsonBody = JSONObject().apply {
                put("username", username)
                put("password", password)
            }
            val outputStream: OutputStream = connection.outputStream
            outputStream.write(jsonBody.toString().toByteArray())
            outputStream.flush()
            outputStream.close()

            // 读取响应
            val responseCode = connection.responseCode
            val responseText = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().readText()
            } else {
                connection.errorStream?.bufferedReader()?.readText() ?: "{}"
            }

            val jsonResponse = JSONObject(responseText)

            Handler(Looper.getMainLooper()).post {
                if (responseCode == 200) {
                    val data = jsonResponse.getJSONObject("data")
                    val token = data.getString("token")
                    val user = data.getJSONObject("user")
                    val role = user.getString("role")
                    val isAdminFromServer = role == "admin"

                    // 验证前端选择的身份是否与后端一致
                    if (selectedIsAdmin != isAdminFromServer) {
                        val correctRole = if (isAdminFromServer) "管理员" else "普通用户"
                        Toast.makeText(
                            this,
                            "身份错误！此账号是${correctRole}，请重新选择",
                            Toast.LENGTH_LONG
                        ).show()
                        return@post
                    }

                    // 保存Token和用户信息到SharedPreferences
                    val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
                    sharedPref.edit().apply {
                        putString("token", token)
                        putString("username", username)
                        putBoolean("isAdmin", isAdminFromServer)
                        putInt("userId", user.getInt("id"))
                        apply()
                    }

                    Toast.makeText(this, "登录成功！", Toast.LENGTH_SHORT).show()

                    // 登录成功后的跳转逻辑
                    val intent = if (isAdminFromServer) {
                        Intent(this, AdminMainActivity::class.java)  // 管理员主页
                    } else {
                        Intent(this, MainActivity::class.java)       // 用户主页
                    }
                    intent.putExtra("isAdmin", isAdminFromServer)
                    intent.putExtra("username", username)
                    startActivity(intent)
                    finish()
                } else {
                    val message = jsonResponse.optString("message", "登录失败")
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(this, "网络错误：${e.message}", Toast.LENGTH_LONG).show()
            }
        } finally {
            connection?.disconnect()
        }
    }
}