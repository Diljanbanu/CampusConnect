package com.example.campusconnect.model

data class User(
    val uid: String? = null,
    val fullName: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val branch: String? = null,
    val skills: String? = null,
    val bio: String? = null,
    val linkedin: String? = null,
    val github: String? = null,
    val website: String? = null,
    val profileImageUrl: String? = null,
    val fcmToken: String? = null,
    val notificationsEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val votedPolls: Map<String, Int>? = null, // Map<PollId, OptionIndex>
    val attendanceRate: String? = "0%",
    val certificatesEarned: Int = 0
)
