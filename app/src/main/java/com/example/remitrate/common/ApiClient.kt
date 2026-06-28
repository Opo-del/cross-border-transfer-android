package com.example.remitrate.common

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

class ApiClient(private val context: Context) {

    private val sharedPref: SharedPreferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    private val baseUrl = "http://10.133.1.186:5000"// 改成你的电脑IP

    fun getRates(callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/rates/list")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val ratesList = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        ratesList.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), ratesList)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getTransactions(
        userId: Int,
        type: String = "all",
        status: String = "all",
        days: Int = 30,
        callback: (Boolean, String, List<JSONObject>?) -> Unit
    ) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/transactions?user_id=$userId&type=$type&status=$status&days=$days")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val transactionsList = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        transactionsList.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), transactionsList)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun createTransaction(data: JSONObject, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/transactions")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONObject("data")
                    callback(true, jsonResponse.optString("message"), data)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getUserInfo(userId: Int, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/user/info?user_id=$userId")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.optJSONObject("data")
                    callback(true, jsonResponse.optString("message"), data)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getUserStats(userId: Int, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/user/stats?user_id=$userId")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.optJSONObject("data")
                    callback(true, jsonResponse.optString("message"), data)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }
    fun updateUserInfo(data: JSONObject, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/user/update")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "PUT"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"), jsonResponse.optJSONObject("data"))
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getNotifications(userId: Int, callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/notifications?user_id=$userId")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        list.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), list)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun markNotificationRead(notificationId: Int, userId: Int, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/notifications/mark_read")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000

                val data = JSONObject().apply {
                    put("notification_id", notificationId)
                    put("user_id", userId)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val jsonResponse = JSONObject(responseText)

                callback(responseCode == 200, jsonResponse.optString("message"), null)
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun markAllNotificationsRead(userId: Int, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/notifications/mark_all_read")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000

                val data = JSONObject().apply {
                    put("user_id", userId)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val jsonResponse = JSONObject(responseText)

                callback(responseCode == 200, jsonResponse.optString("message"), null)
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun deleteNotification(notificationId: Int, userId: Int, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/notifications/delete")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "DELETE"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000

                val data = JSONObject().apply {
                    put("notification_id", notificationId)
                    put("user_id", userId)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val jsonResponse = JSONObject(responseText)

                callback(responseCode == 200, jsonResponse.optString("message"), null)
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getRecentTransactions(userId: Int, limit: Int = 5, callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/transactions/recent?user_id=$userId&limit=$limit")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        list.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), list)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun uploadAvatar(userId: Int, imageFile: ByteArray, callback: (Boolean, String, String?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val boundary = "---${System.currentTimeMillis()}---"
                val lineEnd = "\r\n"
                val twoHyphens = "--"

                val url = URL("$baseUrl/api/user/avatar")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                connection.doOutput = true
                connection.connectTimeout = 30000
                connection.readTimeout = 30000

                val outputStream = connection.outputStream
                val writer = java.io.DataOutputStream(outputStream)

                // 写入 user_id 字段
                writer.writeBytes(twoHyphens + boundary + lineEnd)
                writer.writeBytes("Content-Disposition: form-data; name=\"user_id\"$lineEnd")
                writer.writeBytes(lineEnd)
                writer.writeBytes(userId.toString())
                writer.writeBytes(lineEnd)

                // 写入文件
                writer.writeBytes(twoHyphens + boundary + lineEnd)
                writer.writeBytes("Content-Disposition: form-data; name=\"avatar\"; filename=\"avatar.jpg\"$lineEnd")
                writer.writeBytes("Content-Type: image/jpeg$lineEnd")
                writer.writeBytes(lineEnd)
                writer.write(imageFile)
                writer.writeBytes(lineEnd)
                writer.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd)
                writer.flush()
                writer.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.optJSONObject("data")
                    val avatarUrl = data?.optString("avatar_url")
                    callback(true, jsonResponse.optString("message"), avatarUrl)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getAvatar(userId: Int, callback: (Boolean, String, String?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/user/avatar?user_id=$userId")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000

                val responseCode = connection.responseCode
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.optJSONObject("data")
                    val avatarUrl = data?.optString("avatar_url")
                    callback(true, jsonResponse.optString("message"), avatarUrl)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getAdminStats(callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/stats")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.optJSONObject("data")
                    callback(true, jsonResponse.optString("message"), data)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getAllUsers(callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/users")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        list.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), list)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getTransactionSummary(callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/transaction_summary")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.optJSONObject("data")
                    callback(true, jsonResponse.optString("message"), data)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun resetUserPassword(userId: Int, newPassword: String, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/reset_password")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val data = JSONObject().apply {
                    put("user_id", userId)
                    put("new_password", newPassword)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"), null)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun deleteRate(rateId: Int, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/rates/$rateId")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "DELETE"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)
                android.util.Log.d("AdminRate", "删除响应: code=$responseCode, text=$responseText")

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message", "删除失败"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun addRate(fromCurrency: String, toCurrency: String, rate: Double, buyRate: Double, sellRate: Double, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/rates")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val data = JSONObject().apply {
                    put("from_currency", fromCurrency)
                    put("to_currency", toCurrency)
                    put("rate", rate)
                    put("buy_rate", buyRate)
                    put("sell_rate", sellRate)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun updateRate(id: Int, fromCurrency: String, toCurrency: String, rate: Double, buyRate: Double, sellRate: Double, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/rates/$id")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "PUT"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val data = JSONObject().apply {
                    put("from_currency", fromCurrency)
                    put("to_currency", toCurrency)
                    put("rate", rate)
                    put("buy_rate", buyRate)
                    put("sell_rate", sellRate)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getAdminRates(callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/rates")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        list.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), list)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getAllTransactions(callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/transactions")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        list.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), list)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun updateTransactionStatus(transactionId: Int, status: String, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/transactions/$transactionId/status")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "PUT"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val data = JSONObject().apply {
                    put("status", status)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message", "更新失败"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun getAllNotifications(callback: (Boolean, String, List<JSONObject>?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/notifications")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    val data = jsonResponse.getJSONArray("data")
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until data.length()) {
                        list.add(data.getJSONObject(i))
                    }
                    callback(true, jsonResponse.optString("message"), list)
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun sendNotification(title: String, content: String, type: String, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/notifications")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val data = JSONObject().apply {
                    put("title", title)
                    put("content", content)
                    put("type", type)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message", "发送失败"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun markNotificationRead(notificationId: Int, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/notifications/$notificationId/read")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "PUT"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message", "操作失败"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun deleteNotification(notificationId: Int, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/admin/notifications/$notificationId")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "DELETE"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message", "删除失败"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun updateUserInfoWithPassword(data: JSONObject, callback: (Boolean, String, JSONObject?) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/user/update")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "PUT"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"), jsonResponse.optJSONObject("data"))
                } else {
                    callback(false, jsonResponse.optString("message"), null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误", null)
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    fun registerUser(username: String, password: String, phone: String, email: String, role: String, callback: (Boolean, String) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/register")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val token = sharedPref.getString("token", "")
                if (!token.isNullOrEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }

                val data = JSONObject().apply {
                    put("username", username)
                    put("password", password)
                    if (phone.isNotEmpty()) put("phone", phone)
                    if (email.isNotEmpty()) put("email", email)
                    put("role", role)
                }

                val outputStream = connection.outputStream
                outputStream.write(data.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
                outputStream.close()

                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "{}"
                }

                val jsonResponse = JSONObject(responseText)

                if (responseCode == 200 && jsonResponse.optInt("code") == 200) {
                    callback(true, jsonResponse.optString("message"))
                } else {
                    callback(false, jsonResponse.optString("message", "添加失败"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false, e.message ?: "网络错误")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }
}