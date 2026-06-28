package com.example.remitrate.user.mine

data class Notification(
    val id: Int,
    val title: String,
    val content: String,
    val type: String,
    val isRead: Boolean,
    val time: String
)