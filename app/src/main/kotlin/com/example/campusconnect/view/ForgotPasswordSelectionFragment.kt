package com.example.campusconnect.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentForgotPasswordSelectionBinding
import com.example.campusconnect.model.User
import com.example.campusconnect.util.SmsSender
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlin.random.Random

class ForgotPasswordSelectionFragment : Fragment() {
    private var _binding: FragmentForgotPasswordSelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentForgotPasswordSelectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        binding.btnSendOtp.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()

            if (validate(email, phone)) {
                verifyStudentAndSendOtp(email, phone)
            }
        }
    }

    private fun validate(email: String, phone: String): Boolean {
        if (email.isEmpty()) {
            binding.etEmail.error = "Email is required"
            return false
        }
        if (!email.endsWith("@rku.ac.in")) {
            binding.etEmail.error = "Only RK University emails allowed"
            return false
        }
        if (phone.isEmpty()) {
            binding.etPhone.error = "Mobile number is required"
            return false
        }
        if (phone.length < 10) {
            binding.etPhone.error = "Invalid mobile number"
            return false
        }
        return true
    }

    private fun verifyStudentAndSendOtp(email: String, phone: String) {
        binding.btnSendOtp.isEnabled = false
        binding.btnSendOtp.text = "Verifying..."

        val usersRef = FirebaseDatabase.getInstance().reference.child("Users")
        usersRef.orderByChild("email").equalTo(email).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return

                var found = false
                var userId: String? = null
                
                for (userSnapshot in snapshot.children) {
                    val user = userSnapshot.getValue(User::class.java)
                    if (user != null && user.mobile == phone) {
                        found = true
                        userId = user.uid
                        break
                    }
                }

                if (found) {
                    val otp = String.format("%04d", Random.nextInt(10000))
                    SmsSender.sendOtpSms(phone, otp) { success ->
                        activity?.runOnUiThread {
                            if (success) {
                                val bundle = Bundle().apply {
                                    putString("phoneNumber", phone)
                                    putString("otp", otp)
                                    putString("userId", userId)
                                    putString("email", email)
                                }
                                findNavController().navigate(R.id.action_forgotPasswordSelectionFragment_to_otpVerificationFragment, bundle)
                            } else {
                                Toast.makeText(requireContext(), "Failed to send SMS", Toast.LENGTH_SHORT).show()
                                resetBtn()
                            }
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Details do not match our records", Toast.LENGTH_LONG).show()
                    resetBtn()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                if (_binding == null) return
                Toast.makeText(requireContext(), "Database error: ${error.message}", Toast.LENGTH_SHORT).show()
                resetBtn()
            }
        })
    }

    private fun resetBtn() {
        binding.btnSendOtp.isEnabled = true
        binding.btnSendOtp.text = "Send 4-Digit OTP"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
