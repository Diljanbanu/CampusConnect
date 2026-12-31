package com.example.campusconnect.view.adapter

import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.campusconnect.R
import com.example.campusconnect.databinding.ItemUserBinding
import com.example.campusconnect.model.User
import java.text.SimpleDateFormat
import java.util.*

class UserAdapter(
    private var userList: List<User>,
    private val onUserClick: (User) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    class UserViewHolder(val binding: ItemUserBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        holder.binding.tvUserName.text = user.fullName ?: "RKU Student"
        holder.binding.tvUserInitial.text = user.fullName?.take(1)?.uppercase() ?: "U"
        
        // WhatsApp style default avatars
        if (user.fullName?.contains("Community", ignoreCase = true) == true) {
            holder.binding.tvUserInitial.visibility = View.GONE
            holder.binding.ivGroupIcon.visibility = View.VISIBLE
            holder.binding.cvAvatar.backgroundTintList = ColorStateList.valueOf(holder.itemView.context.getColor(R.color.primaryRedLight))
        } else {
            holder.binding.tvUserInitial.visibility = View.VISIBLE
            holder.binding.ivGroupIcon.visibility = View.GONE
            holder.binding.cvAvatar.backgroundTintList = ColorStateList.valueOf(0xFFFFEAEA.toInt())
        }

        if (!user.profileImageUrl.isNullOrEmpty()) {
            try {
                val decodedByte = Base64.decode(user.profileImageUrl, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedByte, 0, decodedByte.size)
                holder.binding.ivUserImage.setImageBitmap(bitmap)
                holder.binding.ivUserImage.visibility = View.VISIBLE
                holder.binding.tvUserInitial.visibility = View.GONE
                holder.binding.ivGroupIcon.visibility = View.GONE
            } catch (e: Exception) {
                holder.binding.ivUserImage.visibility = View.GONE
                holder.binding.tvUserInitial.visibility = View.VISIBLE
            }
        } else {
            holder.binding.ivUserImage.visibility = View.GONE
        }

        // Online status indicator logic (simulated for UI)
        holder.binding.viewOnlineStatus.visibility = if (position % 3 == 0) View.VISIBLE else View.GONE

        // Removed the heavy database listener from here to prevent crashes.
        holder.binding.tvLastMessage.text = "Tap to start conversation"
        holder.binding.tvMessageTime.text = ""
        holder.binding.tvUnreadCount.visibility = View.GONE

        holder.itemView.setOnClickListener { onUserClick(user) }
    }

    override fun getItemCount(): Int = userList.size
}
