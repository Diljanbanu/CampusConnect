package com.example.campusconnect.view

import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentEventsBinding
import com.example.campusconnect.model.Event
import com.example.campusconnect.model.Poll
import com.example.campusconnect.repository.DataRepository
import com.example.campusconnect.util.NotificationHelper
import com.example.campusconnect.view.adapter.EventAdapter
import com.example.campusconnect.view.adapter.FeaturedEventAdapter
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class EventsFragment : Fragment() {

    private var _binding: FragmentEventsBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    
    private lateinit var upcomingAdapter: EventAdapter
    private val upcomingList = mutableListOf<Event>()
    
    private lateinit var registeredAdapter: EventAdapter
    private val myRegisteredEvents = mutableListOf<Event>()
    private val currentRegisteredDisplayList = mutableListOf<Event>()
    
    private lateinit var featuredAdapter: FeaturedEventAdapter
    private val featuredList = mutableListOf<Event>()
    
    private val allApprovedEvents = mutableListOf<Event>()
    private var activeTabStatus = "UPCOMING"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupUI()
        setupRecyclerViews()
        fetchEvents()
        fetchPolls()
        updateNotificationBadge()
        setupSearch()
        
        binding.btnNotifications.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_notificationsFragment)
        }
        
        binding.btnSearch.setOnClickListener {
            if (binding.cvSearch.visibility == View.VISIBLE) {
                binding.cvSearch.visibility = View.GONE
                binding.etSearchEvents.setText("")
                filterEvents("")
            } else {
                binding.cvSearch.visibility = View.VISIBLE
                binding.etSearchEvents.requestFocus()
            }
        }
    }

    private fun setupUI() {
        val user = DataRepository.currentUser
        binding.tvUserName.text = user?.fullName?.split(" ")?.get(0) ?: "Student"
        
        if (!user?.profileImageUrl.isNullOrEmpty()) {
            try {
                val b = Base64.decode(user?.profileImageUrl, Base64.DEFAULT)
                binding.ivUserHeaderImage.setImageBitmap(BitmapFactory.decodeByteArray(b, 0, b.size))
            } catch (e: Exception) {}
        }
    }

    private fun selectTab(selected: TextView) {
        activeTabStatus = when (selected.id) {
            binding.tabUpcoming.id -> "UPCOMING"
            binding.tabLive.id -> "LIVE"
            else -> "COMPLETED"
        }
    }

    private fun setupRecyclerViews() {
        featuredAdapter = FeaturedEventAdapter(featuredList)
        binding.vpFeaturedEvents.adapter = featuredAdapter
        TabLayoutMediator(binding.tlIndicator, binding.vpFeaturedEvents) { _, _ -> }.attach()

        upcomingAdapter = EventAdapter(
            upcomingList,
            onRegisterClick = { registerForEvent(it) }
        )
        binding.rvEvents.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEvents.adapter = upcomingAdapter

        registeredAdapter = EventAdapter(currentRegisteredDisplayList)
        // Hidden in standard view but required by logic
    }

    private fun fetchEvents() {
        val uid = auth.currentUser?.uid ?: return
        
        database.reference.child("Events").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                allApprovedEvents.clear()
                upcomingList.clear()
                featuredList.clear()
                
                for (ds in snapshot.children) {
                    val event = ds.getValue(Event::class.java)
                    if (event != null && event.status == "approved") {
                        allApprovedEvents.add(event)
                        if (event.eventStatus == "UPCOMING") upcomingList.add(event)
                        if (event.isFeatured) featuredList.add(event)
                    }
                }
                
                if (featuredList.isEmpty() && allApprovedEvents.isNotEmpty()) {
                    featuredList.add(allApprovedEvents.first())
                }
                
                featuredAdapter.notifyDataSetChanged()
                upcomingAdapter.notifyDataSetChanged()
                fetchUserRegistrations(uid)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun fetchUserRegistrations(uid: String) {
        database.reference.child("Registrations").orderByChild("studentId").equalTo(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (_binding == null) return
                    val registeredIds = snapshot.children.mapNotNull { it.child("eventId").value.toString() }
                    
                    myRegisteredEvents.clear()
                    myRegisteredEvents.addAll(allApprovedEvents.filter { registeredIds.contains(it.id) })
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchPolls() {
        database.reference.child("Polls").orderByChild("active").equalTo(true).limitToLast(1)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (_binding == null || !snapshot.exists()) return
                    val poll = snapshot.children.first().getValue(Poll::class.java)
                    poll?.let { bindPoll(it) }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun bindPoll(poll: Poll) {
        binding.tvPollQuestion.text = poll.question
        
        if (poll.options.size >= 2) {
            val opt1 = poll.options[0]
            val opt2 = poll.options[1]
            val total = poll.totalVotes.coerceAtLeast(1)
            
            val p1 = (opt1.votes * 100) / total
            val p2 = (opt2.votes * 100) / total
            
            binding.tvPollOption1Title.text = opt1.title
            binding.pbPollOption1.progress = p1
            
            binding.tvPollOption2Title.text = opt2.title
            binding.pbPollOption2.progress = p2
            
            binding.cvPollOption1.setOnClickListener { vote(poll, 0) }
            binding.cvPollOption2.setOnClickListener { vote(poll, 1) }
        }
    }

    private fun vote(poll: Poll, index: Int) {
        val uid = auth.currentUser?.uid ?: return
        val pollId = poll.id ?: return
        
        if (DataRepository.currentUser?.votedPolls?.containsKey(pollId) == true) {
            Toast.makeText(requireContext(), "You already voted!", Toast.LENGTH_SHORT).show()
            return
        }

        val updates = mutableMapOf<String, Any>()
        updates["Polls/$pollId/options/$index/votes"] = poll.options[index].votes + 1
        updates["Polls/$pollId/totalVotes"] = poll.totalVotes + 1
        updates["Users/$uid/votedPolls/$pollId"] = index
        
        database.reference.updateChildren(updates).addOnSuccessListener {
            Toast.makeText(requireContext(), "Vote recorded", Toast.LENGTH_SHORT).show()
        }
    }

    private fun registerForEvent(event: Event) {
        val uid = auth.currentUser?.uid ?: return
        
        database.reference.child("Registrations").orderByChild("studentId").equalTo(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val alreadyRegistered = snapshot.children.any { it.child("eventId").value == event.id }
                    if (alreadyRegistered) {
                        Toast.makeText(requireContext(), "Already registered!", Toast.LENGTH_SHORT).show()
                    } else {
                        performRegistration(uid, event)
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun performRegistration(uid: String, event: Event) {
        val regId = database.reference.child("Registrations").push().key ?: return
        val registration = mapOf(
            "id" to regId,
            "eventId" to event.id,
            "studentId" to uid,
            "timestamp" to ServerValue.TIMESTAMP
        )
        
        database.reference.child("Registrations").child(regId).setValue(registration)
            .addOnSuccessListener {
                event.id?.let { id ->
                    database.reference.child("Events").child(id).child("registeredCount")
                        .setValue(event.registeredCount + 1)
                }
                Toast.makeText(requireContext(), "Successfully registered for ${event.title}", Toast.LENGTH_SHORT).show()
                NotificationHelper.sendNotification(uid, "Event Registered", "See you at ${event.title}!", "event")
            }
    }

    private fun setupSearch() {
        binding.etSearchEvents.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterEvents(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterEvents(query: String) {
        val filtered = allApprovedEvents.filter {
            it.title?.contains(query, ignoreCase = true) == true ||
            it.location?.contains(query, ignoreCase = true) == true ||
            it.description?.contains(query, ignoreCase = true) == true
        }
        
        upcomingList.clear()
        upcomingList.addAll(filtered.filter { it.eventStatus == "UPCOMING" })
        upcomingAdapter.notifyDataSetChanged()
    }

    private fun updateNotificationBadge() {
        val uid = auth.currentUser?.uid ?: return
        database.reference.child("Notifications").child(uid).orderByChild("isRead").equalTo(false)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (_binding == null) return
                    binding.viewNotificationBadge.visibility = 
                        if (snapshot.childrenCount > 0) View.VISIBLE else View.GONE
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
