package com.example.remitrate.user.mine

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.remitrate.R
import com.example.remitrate.common.ApiClient
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream

class PersonalInfoActivity : AppCompatActivity() {

    private lateinit var apiClient: ApiClient

    private lateinit var ivAvatar: ImageView
    private lateinit var tvUserId: TextView
    private lateinit var etUsername: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText
    private lateinit var rgGender: RadioGroup
    private lateinit var rbMale: RadioButton
    private lateinit var rbFemale: RadioButton
    private lateinit var tvRegTime: TextView
    private lateinit var btnSave: Button
    private lateinit var tvChangeAvatar: TextView

    private var userId = 0
    private var originalData = JSONObject()
    private var baseUrl = "http://10.133.1.186:5000"

    private val CAMERA_PERMISSION_CODE = 100
    private val STORAGE_PERMISSION_CODE = 101
    private val REQUEST_CAMERA = 102
    private val REQUEST_GALLERY = 103

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_personal_info)

        apiClient = ApiClient(this)

        val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
        userId = sharedPref.getInt("userId", 0)

        initViews()
        loadUserInfo()
        loadAvatar()
    }

    private fun initViews() {
        ivAvatar = findViewById(R.id.iv_avatar)
        tvUserId = findViewById(R.id.tv_user_id)
        etUsername = findViewById(R.id.et_username)
        etPhone = findViewById(R.id.et_phone)
        etEmail = findViewById(R.id.et_email)
        rgGender = findViewById(R.id.rg_gender)
        rbMale = findViewById(R.id.rb_male)
        rbFemale = findViewById(R.id.rb_female)
        tvRegTime = findViewById(R.id.tv_reg_time)
        btnSave = findViewById(R.id.btn_save)
        tvChangeAvatar = findViewById(R.id.tv_change_avatar)

        findViewById<TextView>(R.id.iv_back).setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            showConfirmDialog()
        }

        tvChangeAvatar.setOnClickListener {
            showAvatarChooser()
        }

        ivAvatar.setOnClickListener {
            showAvatarChooser()
        }
    }

    private fun loadAvatar() {
        apiClient.getAvatar(userId) { success, message, avatarUrl ->
            runOnUiThread {
                if (success && avatarUrl != null && avatarUrl.isNotEmpty()) {
                    val fullUrl = baseUrl + avatarUrl
                    Glide.with(this)
                        .load(fullUrl)
                        .circleCrop()
                        .placeholder(R.drawable.ic_avatar_default)
                        .error(R.drawable.ic_avatar_default)
                        .into(ivAvatar)
                } else {
                    ivAvatar.setImageResource(R.drawable.ic_avatar_default)
                }
            }
        }
    }

    private fun showAvatarChooser() {
        val options = arrayOf("📷 拍照", "📁 从相册选择", "取消")
        AlertDialog.Builder(this)
            .setTitle("选择头像")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> checkCameraPermission()
                    1 -> checkStoragePermission()
                }
            }
            .show()
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_CODE
            )
        } else {
            openCamera()
        }
    }

    private fun checkStoragePermission() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        if (ContextCompat.checkSelfPermission(this, permissions[0])
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, permissions, STORAGE_PERMISSION_CODE)
        } else {
            openGallery()
        }
    }

    private fun openCamera() {
        try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            if (intent.resolveActivity(packageManager) != null) {
                startActivityForResult(intent, REQUEST_CAMERA)
            } else {
                Toast.makeText(this, "没有可用的相机应用", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "打开相机失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openGallery() {
        try {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, REQUEST_GALLERY)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "打开相册失败", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == RESULT_OK) {
            when (requestCode) {
                REQUEST_CAMERA -> {
                    try {
                        val imageBitmap = data?.extras?.get("data") as? Bitmap
                        imageBitmap?.let {
                            uploadBitmap(it)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this, "处理照片失败", Toast.LENGTH_SHORT).show()
                    }
                }
                REQUEST_GALLERY -> {
                    try {
                        val selectedImageUri = data?.data
                        selectedImageUri?.let {
                            uploadImageFromUri(it)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this, "处理图片失败", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun uploadBitmap(bitmap: Bitmap) {
        try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
            val imageBytes = stream.toByteArray()

            if (imageBytes.isEmpty()) {
                Toast.makeText(this, "图片处理失败", Toast.LENGTH_SHORT).show()
                return
            }

            ivAvatar.setImageResource(R.drawable.ic_avatar_default)

            apiClient.uploadAvatar(userId, imageBytes) { success, message, avatarUrl ->
                runOnUiThread {
                    if (success) {
                        Toast.makeText(this, "✅ 头像上传成功", Toast.LENGTH_SHORT).show()
                        loadAvatar()
                    } else {
                        Toast.makeText(this, "上传失败: $message", Toast.LENGTH_SHORT).show()
                        loadAvatar()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "图片处理失败", Toast.LENGTH_SHORT).show()
            loadAvatar()
        }
    }

    private fun uploadImageFromUri(uri: Uri) {
        try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Toast.makeText(this, "无法读取图片", Toast.LENGTH_SHORT).show()
                return
            }
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (bitmap == null) {
                Toast.makeText(this, "图片解码失败", Toast.LENGTH_SHORT).show()
                return
            }

            uploadBitmap(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "图片处理失败", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            CAMERA_PERMISSION_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openCamera()
                } else {
                    Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
                }
            }
            STORAGE_PERMISSION_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openGallery()
                } else {
                    Toast.makeText(this, "需要存储权限才能选择图片", Toast.LENGTH_SHORT).show()
                }
            }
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
                    val gender = userData.optString("gender", "")
                    val regTime = userData.optString("created_at", "")

                    // 显示用户ID
                    tvUserId.text = "ID: ${userData.optInt("id")}"

                    etUsername.setText(username)
                    etPhone.setText(if (phone.isNotEmpty() && phone != "null") phone else "")
                    etEmail.setText(if (email.isNotEmpty() && email != "null") email else "")

                    if (gender == "男") {
                        rbMale.isChecked = true
                    } else if (gender == "女") {
                        rbFemale.isChecked = true
                    }

                    val formattedTime = if (regTime.length > 16) {
                        regTime.substring(0, 16).replace("T", " ")
                    } else {
                        regTime
                    }
                    tvRegTime.text = formattedTime
                } else {
                    Toast.makeText(this, "获取用户信息失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showConfirmDialog() {
        val username = etUsername.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val gender = if (rbMale.isChecked) "男" else if (rbFemale.isChecked) "女" else ""

        if (username.isEmpty()) {
            Toast.makeText(this, "请输入用户名", Toast.LENGTH_SHORT).show()
            return
        }

        // 构建修改预览
        val changes = StringBuilder()
        var hasChange = false

        if (username != originalData.optString("username")) {
            changes.append("• 用户名: ${originalData.optString("username")} → $username\n")
            hasChange = true
        }
        if (phone != originalData.optString("phone")) {
            changes.append("• 手机号: ${originalData.optString("phone")} → $phone\n")
            hasChange = true
        }
        if (email != originalData.optString("email")) {
            changes.append("• 邮箱: ${originalData.optString("email")} → $email\n")
            hasChange = true
        }
        val originalGender = originalData.optString("gender", "")
        if (gender != originalGender) {
            changes.append("• 性别: ${if (originalGender.isEmpty()) "未设置" else originalGender} → $gender\n")
            hasChange = true
        }

        if (!hasChange) {
            Toast.makeText(this, "未检测到修改", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("确认修改")
            .setMessage("您确定要修改以下信息吗？\n\n$changes")
            .setPositiveButton("确认修改") { _, _ ->
                saveUserInfo(username, phone, email, gender)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun saveUserInfo(username: String, phone: String, email: String, gender: String) {
        val updateData = JSONObject().apply {
            put("user_id", userId)
            put("username", username)
            put("phone", phone)
            put("email", email)
            put("gender", gender)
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
}