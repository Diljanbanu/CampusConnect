package com.example.campusconnect.view

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentStartupDetailsBinding
import com.example.campusconnect.model.Startup
import com.example.campusconnect.repository.DataRepository
import com.example.campusconnect.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue

class StartUpDetailsFragment : Fragment() {

    private var _binding: FragmentStartupDetailsBinding? = null
    private val binding get() = _binding!!
    private var startup: Startup? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStartupDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        startup = arguments?.getSerializable("startup") as? Startup

        if (startup == null) {
            findNavController().navigateUp()
            return
        }

        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        startup?.let { s ->
            binding.tvHeaderTitle.text = "${s.title} Detail"
            binding.tvStartupTitle.text = s.title
            binding.tvStartupInitial.text = s.title?.take(1)?.uppercase() ?: "S"
            binding.tvStartupSubtitle.text = "${s.category ?: "Business"} • ${s.projectStatus?.uppercase() ?: "APPROVED"}"
            
            binding.tvConceptSummary.text = s.conceptSummary ?: s.description ?: "Summary not provided."
            binding.tvProblemStatement.text = s.problemStatement ?: "No problem statement provided."
            
            updateProgressTracker(s.currentStep)
            
            binding.tvFounderName.text = s.studentName ?: "RKU Student"
            binding.tvFounderInitial.text = s.studentName?.take(2)?.uppercase() ?: "FD"
            binding.tvFounderDept.text = s.founderDept ?: "COMPUTER SCIENCE DEPT"
            binding.tvFacultyAdvisor.text = s.facultyAdvisor ?: "Not Assigned"
            
            binding.tvOpenPositions.text = s.openPositions ?: s.requiredSkills ?: "No open positions"
            binding.tvHiringBadge.visibility = if (s.isUrgentHiring) View.VISIBLE else View.GONE
            
            binding.tvPitchDeckName.text = s.pitchDeckName ?: "Pitch_Deck.pdf"
            binding.tvDemoVideoName.text = s.demoVideoName ?: "Demo_Video.mp4"
            
            s.validationPoll?.let { poll ->
                binding.tvPollQuestion.text = poll.question
                if (poll.options.size >= 2) {
                    binding.tvOption1Title.text = "A: ${poll.options[0].title}"
                    binding.tvOption1Percent.text = "${poll.options[0].votes}%"
                    binding.tvOption2Title.text = "B: ${poll.options[1].title}"
                    binding.tvOption2Percent.text = "${poll.options[1].votes}%"
                }
            }
        }
    }

    private fun updateProgressTracker(step: Int) {
        val steps = listOf(binding.step1, binding.step2, binding.step3, binding.step4, binding.step5)
        val labels = listOf("Idea", "Prototype", "Dev", "Testing", "Launch")
        
        steps.forEachIndexed { index, include ->
            val num = index + 1
            include.tvStepCircle.text = num.toString()
            include.tvStepLabel.text = labels[index]
            
            if (num <= step) {
                include.tvStepCircle.backgroundTintList = android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.primaryRed))
                include.tvStepLabel.setTextColor(requireContext().getColor(R.color.black))
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        
        binding.btnChatFounder.setOnClickListener {
            val bundle = Bundle().apply {
                putString("receiverId", startup?.studentId)
                putString("receiverName", startup?.studentName)
            }
            findNavController().navigate(R.id.chatFragment, bundle)
        }

        binding.btnJoinRequest.setOnClickListener {
            sendJoinRequest()
        }

        binding.btnPitchDeck.setOnClickListener {
            startup?.pitchDeckUrl?.let { url -> openLink(url) } ?: Toast.makeText(context, "No deck available", Toast.LENGTH_SHORT).show()
        }
        
        binding.btnDemoVideo.setOnClickListener {
            startup?.demoVideoUrl?.let { url -> openLink(url) } ?: Toast.makeText(context, "No video available", Toast.LENGTH_SHORT).show()
        }
        
        binding.btnGroupChat.setOnClickListener {
            val bundle = Bundle().apply {
                putString("receiverId", "group_${startup?.id}")
                putString("receiverName", "${startup?.title} Group")
            }
            findNavController().navigate(R.id.chatFragment, bundle)
        }
    }

    private fun sendJoinRequest() {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val founderId = startup?.studentId ?: return
        
        if (currentUserId == founderId) {
            Toast.makeText(requireContext(), "You are the founder!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnJoinRequest.isEnabled = false
        binding.btnJoinRequest.text = "Sending..."

        val requestId = FirebaseDatabase.getInstance().reference.child("StartupRequests").push().key ?: return
        val request = mapOf(
            "id" to requestId,
            "startupId" to startup?.id,
            "startupTitle" to startup?.title,
            "senderId" to currentUserId,
            "senderName" to DataRepository.currentUser?.fullName,
            "timestamp" to ServerValue.TIMESTAMP,
            "status" to "pending"
        )

        FirebaseDatabase.getInstance().reference.child("StartupRequests").child(requestId).setValue(request)
            .addOnSuccessListener {
                NotificationHelper.sendNotification(founderId, "New Team Request", "${DataRepository.currentUser?.fullName} wants to join ${startup?.title}", "startup")
                Toast.makeText(requireContext(), "Request Sent Successfully!", Toast.LENGTH_SHORT).show()
                binding.btnJoinRequest.text = "Request Sent"
            }
            .addOnFailureListener {
                binding.btnJoinRequest.isEnabled = true
                binding.btnJoinRequest.text = "Send Join Request"
                Toast.makeText(requireContext(), "Failed to send request", Toast.LENGTH_SHORT).show()
            }
    }

    private fun openLink(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
