package com.example.remitrate.user.trade

class Record(
    val id: String,
    val type: String,        // "exchange" 或 "remit"
    val title: String,
    val detail: String,
    val amount: String,
    val result: String,
    val status: String,      // "success", "processing", "failed"
    val time: String,
    val icon: String
)