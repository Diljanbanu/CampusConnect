package com.example.campusconnect.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentChatTabBinding
import com.example.campusconnect.model.User
import com.example.campusconnect.view.adapter.UserAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class ChatTabFragment : Fragment() {

    private var _binding: FragmentChatTabBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var userAdapter: UserAdapter
    private val activeUserList = mutableListOf<User>()
    private val filteredUserList = mutableListOf<User>()
    
    private var chatsListener: ValueEventListener? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupRecyclerView()
        fetchActiveChats()
    }

    fun filter(query: String) {
        filteredUserList.clear()
        if (query.isEmpty()) {
            filteredUserList.addAll(activeUserList)
        } else {
            val lowerQuery = query.lowercase()
            for (user in activeUserList) {
                if (user.fullName?.lowercase()?.contains(lowerQuery) == true) {
                    filteredUserList.add(user)
                }
            }
        }
        if (_binding != null) {
            userAdapter.notifyDataSetChanged()
        }
    }

    private fun setupRecyclerView() {
        userAdapter = UserAdapter(filteredUserList) { user ->
            val bundle = Bundle().apply {
                putString("receiverId", user.uid)
                putString("receiverName", user.fullName)
            }
            
            try {
                // More robust navigation for nested fragments in ViewPager
                val navController = findNavController()
                if (navController.currentDestination?.id == R.id.chatListFragment) {
                    navController.navigate(R.id.action_chatListFragment_to_chatFragment, bundle)
                } else {
                    // Fallback to global host if needed
                    activity?.findNavController(R.id.nav_host_fragment)?.navigate(R.id.chatFragment, bundle)
                }
            } catch (e: Exception) {
                // Secondary fallback
                try {
                    parentFragment?.findNavController()?.navigate(R.id.action_chatListFragment_to_chatFragment, bundle)
                } catch (e2: Exception) {}
            }
        }
        binding.rvChatList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvChatList.adapter = userAdapter
    }

    private fun fetchActiveChats() {
        val currentUserId = auth.currentUser?.uid ?: return
        
        chatsListener = database.reference.child("Chats")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (_binding == null) return
                    
                    val activeIds = mutableSetOf<String>()

                    for (roomSnapshot in snapshot.children) {
                        val roomId = roomSnapshot.key ?: continue
                        
                        if (roomId.startsWith("group_")) {
                            if (roomSnapshot.childrenCount > 0) {
                                activeIds.add(roomId)
                            }
                        } else if (roomId.contains(currentUserId)) {
                            val otherId = roomId.replace(currentUserId, "")
                            if (otherId.isNotEmpty()) activeIds.add(otherId)
                        }
                    }
                    
                    fetchUsersAndGroupsDetails(activeIds)
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun fetchUsersAndGroupsDetails(activeIds: Set<String>) {
        database.reference.child("Users").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                activeUserList.clear()
                
                for (userSnapshot in snapshot.children) {
                    val user = userSnapshot.getValue(User::class.java)
                    if (user != null && activeIds.contains(user.uid)) {
                        activeUserList.add(user)
                    }
                }
                
                for (id in activeIds) {
                    if (id.startsWith("group_")) {
                        val name = if (id == "group_community_rku") "RKU Global Community" else "Startup Team"
                        if (!activeUserList.any { it.uid == id }) {
                            activeUserList.add(0, User(uid = id, fullName = name))
                        }
                    }
                }
                
                // Ensure default community always appears
                if (!activeUserList.any { it.uid == "group_community_rku" }) {
                    activeUserList.add(0, User(uid = "group_community_rku", fullName = "RKU Global Community"))
                }
                
                filter("")
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        chatsListener?.let { database.reference.child("Chats").removeEventListener(it) }
        _binding = null
    }
}
