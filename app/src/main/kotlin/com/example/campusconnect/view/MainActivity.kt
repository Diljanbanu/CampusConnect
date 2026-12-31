package com.example.campusconnect.view

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.example.campusconnect.R
import com.example.campusconnect.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        val sharedPref = getSharedPreferences("CampusConnectPrefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("darkModeEnabled", false)
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        super.onCreate(savedInstanceState)
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        listenForCalls()
        setupCustomBottomNav()

        navController.addOnDestinationChangedListener { _, destination, _ ->
            updateBottomNavSelection(destination.id)
            when (destination.id) {
                R.id.splashFragment, 
                R.id.loginFragment, 
                R.id.chatFragment,
                R.id.publicProfileFragment,
                R.id.resumeBuilderFragment,
                R.id.forgotPasswordSelectionFragment,
                R.id.otpVerificationFragment,
                R.id.resetPasswordFragment,
                R.id.callFragment -> {
                    binding.customBottomNav.root.visibility = View.GONE
                }
                else -> {
                    binding.customBottomNav.root.visibility = View.VISIBLE
                }
            }
        }

        binding.navView.setupWithNavController(navController)
        
        binding.navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_logout -> {
                    FirebaseAuth.getInstance().signOut()
                    navController.navigate(R.id.loginFragment)
                }
                else -> {
                    NavigationUI.onNavDestinationSelected(menuItem, navController)
                }
            }
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun setupCustomBottomNav() {
        binding.customBottomNav.btnNavHome.setOnClickListener {
            navController.navigate(R.id.homeFragment)
        }
        binding.customBottomNav.btnNavSkills.setOnClickListener {
            navController.navigate(R.id.skillsFragment)
        }
        binding.customBottomNav.btnNavStartup.setOnClickListener {
            navController.navigate(R.id.startupFragment)
        }
        binding.customBottomNav.btnNavEvents.setOnClickListener {
            navController.navigate(R.id.eventsFragment)
        }
        binding.customBottomNav.btnNavProfile.setOnClickListener {
            navController.navigate(R.id.profileFragment)
        }
    }

    private fun updateBottomNavSelection(destinationId: Int) {
        resetBottomNavIcons()
        
        val primaryRed = ContextCompat.getColor(this, R.color.primaryRed)
        
        when (destinationId) {
            R.id.homeFragment -> {
                highlightItem(binding.customBottomNav.ivNavHome, binding.customBottomNav.tvNavHome, primaryRed)
            }
            R.id.skillsFragment -> {
                highlightItem(binding.customBottomNav.ivNavSkills, binding.customBottomNav.tvNavSkills, primaryRed)
            }
            R.id.startupFragment -> {
                highlightItem(binding.customBottomNav.ivNavStartup, binding.customBottomNav.tvNavStartup, primaryRed)
            }
            R.id.eventsFragment -> {
                highlightItem(binding.customBottomNav.ivNavEvents, binding.customBottomNav.tvNavEvents, primaryRed)
            }
            R.id.profileFragment -> {
                highlightItem(binding.customBottomNav.ivNavProfile, binding.customBottomNav.tvNavProfile, primaryRed)
            }
        }
    }

    private fun highlightItem(iv: ImageView, tv: TextView, color: Int) {
        iv.imageTintList = ColorStateList.valueOf(color)
        tv.setTextColor(color)
    }

    private fun resetBottomNavIcons() {
        val gray = ContextCompat.getColor(this, R.color.gray_text)
        
        val icons = listOf(
            binding.customBottomNav.ivNavHome,
            binding.customBottomNav.ivNavSkills,
            binding.customBottomNav.ivNavStartup,
            binding.customBottomNav.ivNavEvents,
            binding.customBottomNav.ivNavProfile
        )
        
        val texts = listOf(
            binding.customBottomNav.tvNavHome,
            binding.customBottomNav.tvNavSkills,
            binding.customBottomNav.tvNavStartup,
            binding.customBottomNav.tvNavEvents,
            binding.customBottomNav.tvNavProfile
        )
        
        icons.forEach { it.imageTintList = ColorStateList.valueOf(gray) }
        texts.forEach { it.setTextColor(gray) }
    }

    private fun listenForCalls() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseDatabase.getInstance().reference.child("Calls")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (ds in snapshot.children) {
                        val receiverId = ds.child("receiverId").value?.toString()
                        val status = ds.child("status").value?.toString()
                        if (receiverId == uid && status == "ringing") {
                            val callerId = ds.child("callerId").value?.toString()
                            val bundle = Bundle().apply {
                                putString("userId", callerId)
                                putString("callId", ds.key)
                                putBoolean("isIncoming", true)
                            }
                            navController.navigate(R.id.callFragment, bundle)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    override fun onSupportNavigateUp(): Boolean {
        return NavigationUI.navigateUp(navController, binding.drawerLayout) || super.onSupportNavigateUp()
    }
}
