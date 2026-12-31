package com.example.campusconnect.view

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentPublicProfileBinding
import com.example.campusconnect.model.Event
import com.example.campusconnect.model.Skill
import com.example.campusconnect.model.Startup
import com.example.campusconnect.model.User
import com.example.campusconnect.view.adapter.EventAdapter
import com.example.campusconnect.view.adapter.StartupAdapter
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class PublicProfileFragment : Fragment() {

    private var _binding: FragmentPublicProfileBinding? = null
    private val binding get() = _binding!!
    private val database = FirebaseDatabase.getInstance()
    private var userId: String? = null
    private var userMobile: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPublicProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        userId = arguments?.getString("userId")
        
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        
        binding.btnCall.setOnClickListener { 
            userMobile?.let { mobile ->
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$mobile"))
                startActivity(intent)
            } ?: Toast.makeText(requireContext(), "Phone number not available", Toast.LENGTH_SHORT).show()
        }
        
        setupTabs()
        loadUserData()
        loadStats()
        loadSkills()
        loadStartups()
        loadEvents()
        
        binding.btnMessage.setOnClickListener { startChat() }
    }

    private fun setupTabs() {
        binding.profileTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> {
                        binding.publicSkillChipGroup.visibility = View.VISIBLE
                        binding.rvPublicStartups.visibility = View.GONE
                        binding.rvPublicEvents.visibility = View.GONE
                    }
                    1 -> {
                        binding.publicSkillChipGroup.visibility = View.GONE
                        binding.rvPublicStartups.visibility = View.VISIBLE
                        binding.rvPublicEvents.visibility = View.GONE
                    }
                    2 -> {
                        binding.publicSkillChipGroup.visibility = View.GONE
                        binding.rvPublicStartups.visibility = View.GONE
                        binding.rvPublicEvents.visibility = View.VISIBLE
                    }
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun loadUserData() {
        val uid = userId ?: return
        database.reference.child("Users").child(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                val user = snapshot.getValue(User::class.java)
                user?.let {
                    userMobile = it.mobile
                    binding.tvPublicName.text = it.fullName
                    binding.tvPublicRole.text = it.branch ?: "Student"
                    binding.tvPublicDept.text = it.branch ?: "General"
                    binding.tvPublicBio.text = it.bio ?: "RK University Student"
                    
                    if (!it.profileImageUrl.isNullOrEmpty()) {
                        try {
                            val decodedByte = Base64.decode(it.profileImageUrl, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(decodedByte, 0, decodedByte.size)
                            binding.ivPublicProfileImage.setImageBitmap(bitmap)
                        } catch (e: Exception) {}
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadStats() {
        val uid = userId ?: return
        database.reference.child("Skills").orderByChild("studentId").equalTo(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding != null) binding.tvStatSkills.text = String.format("%02d", snapshot.childrenCount)
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        database.reference.child("Ideas").orderByChild("studentId").equalTo(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding != null) binding.tvStatProjects.text = String.format("%02d", snapshot.childrenCount)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
        
        database.reference.child("Registrations").orderByChild("studentId").equalTo(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding != null) binding.tvStatCertificates.text = String.format("%02d", snapshot.childrenCount)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadSkills() {
        val uid = userId ?: return
        database.reference.child("Skills").orderByChild("studentId").equalTo(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                binding.publicSkillChipGroup.removeAllViews()
                for (ds in snapshot.children) {
                    val skill = ds.getValue(Skill::class.java)
                    if (skill != null && skill.status == "approved") {
                        val chip = Chip(requireContext()).apply {
                            text = skill.skillName
                            setChipBackgroundColorResource(R.color.primaryRedLight)
                            setTextColor(requireContext().getColor(R.color.primaryRed))
                            chipStrokeWidth = 1f
                            setChipStrokeColorResource(R.color.primaryRed)
                        }
                        binding.publicSkillChipGroup.addView(chip)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadStartups() {
        val uid = userId ?: return
        database.reference.child("Ideas").orderByChild("studentId").equalTo(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                val startups = mutableListOf<Startup>()
                for (ds in snapshot.children) {
                    val startup = ds.getValue(Startup::class.java)
                    if (startup != null && startup.status == "approved") {
                        startups.add(startup)
                    }
                }
                if (startups.isNotEmpty()) {
                    binding.rvPublicStartups.layoutManager = LinearLayoutManager(requireContext())
                    binding.rvPublicStartups.adapter = StartupAdapter(startups)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadEvents() {
        val uid = userId ?: return
        database.reference.child("Registrations").orderByChild("studentId").equalTo(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                val eventIds = snapshot.children.mapNotNull { it.child("eventId").value.toString() }
                if (eventIds.isNotEmpty()) {
                    fetchEventsByIds(eventIds)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun fetchEventsByIds(ids: List<String>) {
        database.reference.child("Events").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                val events = mutableListOf<Event>()
                for (ds in snapshot.children) {
                    val event = ds.getValue(Event::class.java)
                    if (event != null && ids.contains(event.id)) {
                        events.add(event)
                    }
                }
                if (events.isNotEmpty()) {
                    binding.rvPublicEvents.layoutManager = LinearLayoutManager(requireContext())
                    binding.rvPublicEvents.adapter = EventAdapter(events)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun startChat() {
        val uid = userId ?: return
        val name = binding.tvPublicName.text.toString()
        val bundle = Bundle().apply {
            putString("receiverId", uid)
            putString("receiverName", name)
        }
        findNavController().navigate(R.id.chatFragment, bundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
