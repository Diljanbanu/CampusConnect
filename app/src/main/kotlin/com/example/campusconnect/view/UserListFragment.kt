package com.example.campusconnect.view

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentUserListBinding
import com.example.campusconnect.model.User
import com.example.campusconnect.view.adapter.ContactAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.*

class UserListFragment : Fragment() {

    private var _binding: FragmentUserListBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var contactAdapter: ContactAdapter
    private val allUsers = mutableListOf<User>()
    private val filteredList = mutableListOf<User>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupRecyclerView()
        fetchAllUsers()
        setupSearch()
        setupStaticOptions()

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupStaticOptions() {
        binding.btnNewGroup.setOnClickListener {
            showNewGroupDialog()
        }

        binding.btnNewContact.setOnClickListener {
            Toast.makeText(requireContext(), "Share invite link with your friends!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showNewGroupDialog() {
        if (allUsers.isEmpty()) {
            Toast.makeText(requireContext(), "Fetching contacts, please wait...", Toast.LENGTH_SHORT).show()
            return
        }

        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Create New Group")
        
        val input = EditText(requireContext())
        input.hint = "Enter group name"
        input.setPadding(40, 40, 40, 40)
        builder.setView(input)

        builder.setPositiveButton("Select Members") { _, _ ->
            val groupName = input.text.toString().trim()
            if (groupName.isNotEmpty()) {
                showMemberSelectionDialog(groupName)
            } else {
                Toast.makeText(requireContext(), "Group name cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun showMemberSelectionDialog(groupName: String) {
        val userNames = allUsers.map { it.fullName ?: "RKU Student" }.toTypedArray()
        val checkedItems = BooleanArray(allUsers.size) { false }
        val selectedUserIds = mutableListOf<String>()

        AlertDialog.Builder(requireContext())
            .setTitle("Add Members to $groupName")
            .setMultiChoiceItems(userNames, checkedItems) { _, which, isChecked ->
                checkedItems[which] = isChecked
            }
            .setPositiveButton("Create") { _, _ ->
                for (i in checkedItems.indices) {
                    if (checkedItems[i]) {
                        allUsers[i].uid?.let { selectedUserIds.add(it) }
                    }
                }
                
                if (selectedUserIds.isNotEmpty()) {
                    createGroup(groupName, selectedUserIds)
                } else {
                    Toast.makeText(requireContext(), "Select at least one member", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Back", null)
            .show()
    }

    private fun createGroup(name: String, members: List<String>) {
        val groupId = "group_" + System.currentTimeMillis()
        val currentUserId = auth.currentUser?.uid ?: return
        
        // Add current user to members
        val allMembers = members.toMutableList()
        allMembers.add(currentUserId)
        
        // In RTDB, we can store group info
        val groupData = mapOf(
            "groupId" to groupId,
            "name" to name,
            "createdBy" to currentUserId,
            "members" to allMembers
        )
        
        database.reference.child("Groups").child(groupId).setValue(groupData)
            .addOnSuccessListener {
                val bundle = Bundle().apply {
                    putString("receiverId", groupId)
                    putString("receiverName", name)
                }
                findNavController().navigate(R.id.chatFragment, bundle)
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to create group", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupRecyclerView() {
        contactAdapter = ContactAdapter(filteredList) { user ->
            val bundle = Bundle().apply {
                putString("receiverId", user.uid)
                putString("receiverName", user.fullName)
            }
            findNavController().navigate(R.id.chatFragment, bundle)
        }
        binding.rvUsers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUsers.adapter = contactAdapter
    }

    private fun fetchAllUsers() {
        val currentUserId = auth.currentUser?.uid ?: return
        database.reference.child("Users").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                allUsers.clear()
                for (userSnapshot in snapshot.children) {
                    val user = userSnapshot.getValue(User::class.java)
                    if (user != null && user.uid != currentUserId) {
                        allUsers.add(user)
                    }
                }
                allUsers.sortBy { it.fullName?.lowercase() ?: "" }
                filter(binding.etSearchUsers.text.toString())
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun setupSearch() {
        binding.etSearchUsers.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filter(query: String) {
        filteredList.clear()
        if (query.isEmpty()) {
            filteredList.addAll(allUsers)
        } else {
            val lowerQuery = query.lowercase(Locale.getDefault())
            for (user in allUsers) {
                if (user.fullName?.lowercase(Locale.getDefault())?.contains(lowerQuery) == true) {
                    filteredList.add(user)
                }
            }
        }
        binding.tvContactCount.text = "${filteredList.size} contacts"
        if (_binding != null) {
            contactAdapter.notifyDataSetChanged()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
