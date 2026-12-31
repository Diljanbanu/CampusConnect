package com.example.campusconnect.view.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.example.campusconnect.R
import com.example.campusconnect.databinding.ItemStartupBinding
import com.example.campusconnect.model.Startup

class StartupAdapter(private val startupList: List<Startup>) : RecyclerView.Adapter<StartupAdapter.StartupViewHolder>() {

    class StartupViewHolder(val binding: ItemStartupBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StartupViewHolder {
        val binding = ItemStartupBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StartupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StartupViewHolder, position: Int) {
        val startup = startupList[position]
        holder.binding.tvTitle.text = startup.title
        holder.binding.tvFounderName.text = "Founded by ${startup.studentName}"
        
        holder.binding.tvProgressPercent.text = "${startup.progress}%"
        holder.binding.pbProjectProgress.progress = startup.progress
        
        holder.binding.tvStatusBadge.text = startup.projectStatus?.uppercase()
        
        if (startup.projectStatus?.uppercase() == "ACTIVE") {
            holder.binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F0FDF4"))
            holder.binding.tvStatusBadge.setTextColor(Color.parseColor("#16A34A"))
        } else {
            holder.binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
            holder.binding.tvStatusBadge.setTextColor(Color.parseColor("#3B82F6"))
        }

        holder.binding.btnJoinTeam.setOnClickListener {
            val bundle = Bundle().apply {
                putSerializable("startup", startup)
            }
            it.findNavController().navigate(R.id.action_startupFragment_to_startupDetailsFragment, bundle)
        }
    }

    override fun getItemCount(): Int = startupList.size
}
