package com.example.campusconnect.model

import java.io.Serializable

data class Startup(
    val id: String? = null,
    val title: String? = null,
    val category: String? = null,
    val studentName: String? = null,
    val studentId: String? = null,
    val description: String? = null,
    val status: String? = "pending", // "pending" or "approved"
    val projectStatus: String? = "APPROVED", // "ACTIVE", "APPROVED", "COMPLETED"
    val requiredSkills: String? = null,
    val teamSize: String? = null,
    val stage: String? = null,
    val progress: Int = 0,
    val isTrending: Boolean = false,
    val teamMembers: Map<String, TeamMember>? = null,
    
    // Detailed fields for the dynamic screen
    val conceptSummary: String? = null,
    val problemStatement: String? = null,
    val currentStep: Int = 1, // 1 to 5
    val founderDept: String? = null,
    val facultyAdvisor: String? = null,
    val openPositions: String? = null,
    val isUrgentHiring: Boolean = false,
    val pitchDeckName: String? = null,
    val pitchDeckUrl: String? = null,
    val demoVideoName: String? = null,
    val demoVideoUrl: String? = null,
    val validationPoll: StartupPoll? = null
) : Serializable

data class TeamMember(
    val name: String? = null,
    val role: String? = null,
    val uid: String? = null,
    val imageUrl: String? = null
) : Serializable

data class StartupPoll(
    val question: String? = null,
    val options: List<PollOption> = emptyList()
) : Serializable
