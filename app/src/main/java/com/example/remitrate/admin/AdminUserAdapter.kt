package com.example.remitrate.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.remitrate.R
import org.json.JSONObject

class AdminUserAdapter(
    private var users: List<JSONObject>,
    private val onDetailClick: (JSONObject) -> Unit,
    private val onResetPwdClick: (JSONObject) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.UserViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = users[position]

        val username = user.optString("username", "未知")
        val phone = user.optString("phone", "未绑定手机号")
        val role = user.optString("role", "user")
        val status = user.optString("status", "active")
        val createdAt = user.optString("created_at", "")

        holder.tvUsername.text = username
        holder.tvPhone.text = if (phone.isNotEmpty() && phone != "null") phone else "未绑定手机号"

        // 角色标签
        if (role == "admin") {
            holder.tvRole.text = "管理员"
            holder.tvRole.setBackgroundColor(holder.itemView.context.getColor(android.R.color.holo_orange_light))
            holder.tvRole.setTextColor(holder.itemView.context.getColor(android.R.color.white))
        } else {
            holder.tvRole.text = "用户"
            holder.tvRole.setBackgroundColor(holder.itemView.context.getColor(android.R.color.holo_blue_light))
            holder.tvRole.setTextColor(holder.itemView.context.getColor(android.R.color.white))
        }

        // 状态头像
        holder.tvAvatar.text = if (status == "active") "👤" else "🚫"

        // 注册时间
        val timeStr = if (createdAt.length > 16) {
            createdAt.substring(0, 16).replace("T", " ")
        } else {
            createdAt
        }
        holder.tvRegTime.text = timeStr

        holder.tvDetail.setOnClickListener {
            onDetailClick(user)
        }

        holder.tvResetPwd.setOnClickListener {
            onResetPwdClick(user)
        }
    }

    override fun getItemCount(): Int = users.size

    fun updateData(newUsers: List<JSONObject>) {
        users = newUsers
        notifyDataSetChanged()
    }

    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvAvatar: TextView = itemView.findViewById(R.id.tv_avatar)
        val tvUsername: TextView = itemView.findViewById(R.id.tv_username)
        val tvRole: TextView = itemView.findViewById(R.id.tv_role)
        val tvPhone: TextView = itemView.findViewById(R.id.tv_phone)
        val tvRegTime: TextView = itemView.findViewById(R.id.tv_reg_time)
        val tvDetail: TextView = itemView.findViewById(R.id.tv_detail)
        val tvResetPwd: TextView = itemView.findViewById(R.id.tv_reset_pwd)
    }
}