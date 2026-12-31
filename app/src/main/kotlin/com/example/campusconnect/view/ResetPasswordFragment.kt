package com.example.campusconnect.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentResetPasswordBinding
import com.google.firebase.auth.FirebaseAuth

class ResetPasswordFragment : Fragment() {
    private var _binding: FragmentResetPasswordBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentResetPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val email = arguments?.getString("email")

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        binding.btnResetPassword.setOnClickListener {
            val pass = binding.etNewPassword.text.toString()
            val confirm = binding.etConfirmPassword.text.toString()

            if (pass.length < 8) {
                binding.etNewPassword.error = "Password must be at least 8 characters"
                return@setOnClickListener
            }

            if (pass != confirm) {
                binding.etConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }

            binding.btnResetPassword.isEnabled = false
            binding.btnResetPassword.text = "Updating..."

            // Note: Firebase does not allow updating password without a current session 
            // for security reasons. For the "Forgot Password" flow while logged out:
            // We use sendPasswordResetEmail which is the secure Firebase industry standard.
            
            email?.let { e ->
                FirebaseAuth.getInstance().sendPasswordResetEmail(e).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        showSuccessScreen()
                    } else {
                        Toast.makeText(requireContext(), "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                        binding.btnResetPassword.isEnabled = true
                        binding.btnResetPassword.text = "Update Password"
                    }
                }
            } ?: run {
                Toast.makeText(requireContext(), "Invalid account session", Toast.LENGTH_SHORT).show()
                findNavController().navigate(R.id.loginFragment)
            }
        }

        binding.btnLoginBack.setOnClickListener {
            findNavController().navigate(R.id.loginFragment)
        }
    }

    private fun showSuccessScreen() {
        binding.layoutSuccess.visibility = View.VISIBLE
        // Optionally animate
        binding.layoutSuccess.alpha = 0f
        binding.layoutSuccess.animate().alpha(1f).setDuration(500).start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
