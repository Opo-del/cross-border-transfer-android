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
import com.example.remitrate.R
import org.json.JSONObject
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

class RegisterActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // 绑定控件
        val etUsername: EditText = findViewById(R.id.et_username)
        val etPassword: EditText = findViewById(R.id.et_password)
        val etConfirmPassword: EditText = findViewById(R.id.et_confirm_password)
        val etEmail: EditText = findViewById(R.id.et_email)
        val etPhone: EditText = findViewById(R.id.et_phone)
        val rgRole: RadioGroup = findViewById(R.id.rg_role)
        val btnDoRegister: Button = findViewById(R.id.btn_do_register)
        val btnBackLogin: TextView = findViewById(R.id.btn_back_login)  // 改为 TextView

        // 注册按钮点击事件
        btnDoRegister.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val confirmPassword = etConfirmPassword.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val phone = etPhone.text.toString().trim()

            // 表单验证
            when {
                username.isEmpty() -> {
                    Toast.makeText(this, "请输入用户名", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                username.length < 3 -> {
                    Toast.makeText(this, "用户名至少3位", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                password.isEmpty() -> {
                    Toast.makeText(this, "请输入密码", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                password.length < 6 -> {
                    Toast.makeText(this, "密码至少6位", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                password != confirmPassword -> {
                    Toast.makeText(this, "两次密码不一致", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            // 判断注册身份
            val isAdmin = rgRole.checkedRadioButtonId == R.id.rb_admin
            val role = if (isAdmin) "admin" else "user"

            // 禁用按钮
            btnDoRegister.isEnabled = false
            btnDoRegister.text = "注册中..."

            // 发送注册请求
            Thread {
                registerToServer(username, password, email, phone, role, btnDoRegister)
            }.start()
        }

        // 返回登录按钮
        btnBackLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerToServer(
        username: String,
        password: String,
        email: String,
        phone: String,
        role: String,
        btnDoRegister: Button
    ) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("http://10.133.1.186:5000/api/register")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            val jsonBody = JSONObject().apply {
                put("username", username)
                put("password", password)
                if (email.isNotEmpty()) put("email", email)
                if (phone.isNotEmpty()) put("phone", phone)
                put("role", role)
            }

            val outputStream: OutputStream = connection.outputStream
            outputStream.write(jsonBody.toString().toByteArray(Charsets.UTF_8))
            outputStream.flush()
            outputStream.close()

            val responseCode = connection.responseCode
            val responseText = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
            } else {
                connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
            }

            val jsonResponse = JSONObject(responseText)

            Handler(Looper.getMainLooper()).post {
                btnDoRegister.isEnabled = true
                btnDoRegister.text = "立即注册"

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    Toast.makeText(this, "🎉 注册成功！请登录", Toast.LENGTH_LONG).show()

                    val intent = Intent(this, LoginActivity::class.java)
                    intent.putExtra("registered_username", username)
                    startActivity(intent)
                    finish()
                } else {
                    val message = jsonResponse.optString("message", "注册失败")
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Handler(Looper.getMainLooper()).post {
                btnDoRegister.isEnabled = true
                btnDoRegister.text = "立即注册"
                Toast.makeText(this, "网络错误：${e.message}", Toast.LENGTH_LONG).show()
            }
        } finally {
            connection?.disconnect()
        }
    }
}