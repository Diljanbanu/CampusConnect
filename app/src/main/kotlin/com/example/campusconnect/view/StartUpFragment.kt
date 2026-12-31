package com.example.campusconnect.view

import android.app.AlertDialog
import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentStartupBinding
import com.example.campusconnect.model.Startup
import com.example.campusconnect.repository.DataRepository
import com.example.campusconnect.view.adapter.StartupAdapter
import com.example.campusconnect.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class StartUpFragment : Fragment() {

    private var _binding: FragmentStartupBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var startupAdapter: StartupAdapter
    private val startupList = mutableListOf<Startup>()
    private val fullStartupList = mutableListOf<Startup>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStartupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupUI()
        setupRecyclerView()
        fetchApprovedIdeas()
        setupSearch()

        binding.btnSearch.setOnClickListener {
            if (binding.cvSearch.visibility == View.VISIBLE) {
                binding.cvSearch.visibility = View.GONE
                filterStartups("")
            } else {
                binding.cvSearch.visibility = View.VISIBLE
                binding.etSearchStartups.requestFocus()
            }
        }

        binding.fabAddIdea.setOnClickListener {
            showAddStartupDialog()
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

        // Category clicks
        binding.catAll.setOnClickListener { filterByCategory("All") }
        binding.catActive.setOnClickListener { filterByCategory("Active") }
        binding.catAiTech.setOnClickListener { filterByCategory("AI/Tech") }
    }

    private fun filterByCategory(category: String) {
        resetCategoryTints()
        when (category) {
            "All" -> {
                binding.catAll.setBackgroundResource(R.drawable.bg_category_selected)
                binding.catAll.setTextColor(resources.getColor(R.color.white))
            }
            "Active" -> {
                binding.catActive.setBackgroundResource(R.drawable.bg_category_selected)
                binding.catActive.setTextColor(resources.getColor(R.color.white))
            }
            "AI/Tech" -> {
                binding.catAiTech.setBackgroundResource(R.drawable.bg_category_selected)
                binding.catAiTech.setTextColor(resources.getColor(R.color.white))
            }
        }
        
        val filtered = if (category == "All") {
            fullStartupList
        } else {
            fullStartupList.filter { it.projectStatus?.equals(category, true) == true || it.category?.equals(category, true) == true }
        }
        
        startupList.clear()
        startupList.addAll(filtered)
        startupAdapter.notifyDataSetChanged()
    }

    private fun resetCategoryTints() {
        val views = listOf(binding.catAll, binding.catActive, binding.catAiTech)
        views.forEach { 
            it.setBackgroundResource(R.drawable.bg_category_item)
            it.setTextColor(resources.getColor(R.color.gray_700))
        }
    }

    private fun setupRecyclerView() {
        startupAdapter = StartupAdapter(startupList)
        binding.rvStartups.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStartups.adapter = startupAdapter
    }

    private fun fetchApprovedIdeas() {
        val ideasRef = database.reference.child("Ideas")
        ideasRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                fullStartupList.clear()
                for (ideaSnapshot in snapshot.children) {
                    val idea = ideaSnapshot.getValue(Startup::class.java)
                    if (idea != null && idea.status == "approved") {
                        fullStartupList.add(idea)
                    }
                }
                
                binding.tvProjectCount.text = "${fullStartupList.size} Approved Projects"
                
                // Bind Featured Startup
                val trending = fullStartupList.find { it.isTrending } ?: fullStartupList.firstOrNull()
                trending?.let {
                    binding.tvFeaturedTitle.text = it.title
                    binding.tvFeaturedFounder.text = "Founded by ${it.studentName} • Progress: ${it.progress}%"
                }

                filterByCategory("All")
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun setupSearch() {
        binding.etSearchStartups.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterStartups(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterStartups(query: String) {
        val filtered = if (query.isEmpty()) {
            fullStartupList
        } else {
            fullStartupList.filter {
                it.title?.contains(query, ignoreCase = true) == true ||
                it.studentName?.contains(query, ignoreCase = true) == true ||
                it.description?.contains(query, ignoreCase = true) == true
            }
        }
        startupList.clear()
        startupList.addAll(filtered)
        startupAdapter.notifyDataSetChanged()
    }

    private fun showAddStartupDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Post New Idea")
        val layout = LinearLayout(requireContext()).apply { 
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
        }
        val etTitle = EditText(requireContext()).apply { hint = "Startup Title" }
        val etDesc = EditText(requireContext()).apply { hint = "Description" }
        
        layout.addView(etTitle)
        layout.addView(etDesc)
        
        builder.setView(layout)
        builder.setPositiveButton("Submit") { _, _ ->
            val title = etTitle.text.toString().trim()
            val desc = etDesc.text.toString().trim()
            if (title.isNotEmpty()) {
                val userId = auth.currentUser?.uid ?: return@setPositiveButton
                val user = DataRepository.currentUser
                val ideaId = database.reference.child("Ideas").push().key ?: return@setPositiveButton
                val startup = Startup(
                    id = ideaId,
                    title = title,
                    description = desc,
                    studentName = user?.fullName,
                    studentId = userId,
                    status = "pending",
                    progress = 0,
                    projectStatus = "APPROVED"
                )
                database.reference.child("Ideas").child(ideaId).setValue(startup)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Idea submitted for approval", Toast.LENGTH_SHORT).show()
                        NotificationHelper.sendNotification(
                            userId = userId,
                            title = "Startup Submitted",
                            body = "Your idea '$title' has been submitted for approval.",
                            type = "startup"
                        )
                    }
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
