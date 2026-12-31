package com.example.campusconnect.view

import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.campusconnect.R
import com.example.campusconnect.databinding.FragmentOtpVerificationBinding
import com.example.campusconnect.util.SmsSender
import kotlin.random.Random

class OtpVerificationFragment : Fragment() {
    private var _binding: FragmentOtpVerificationBinding? = null
    private val binding get() = _binding!!

    private var receivedOtp: String? = null
    private var phoneNumber: String? = null
    private var userId: String? = null
    private var email: String? = null
    private var timer: CountDownTimer? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOtpVerificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        receivedOtp = arguments?.getString("otp")
        phoneNumber = arguments?.getString("phoneNumber")
        userId = arguments?.getString("userId")
        email = arguments?.getString("email")

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        startTimer()

        binding.btnVerify.setOnClickListener {
            val enteredOtp = binding.etOtp.text.toString().trim()
            if (enteredOtp.length == 4 && enteredOtp == receivedOtp) {
                val bundle = Bundle().apply {
                    putString("userId", userId)
                    putString("email", email)
                }
                findNavController().navigate(R.id.action_otpVerificationFragment_to_resetPasswordFragment, bundle)
            } else {
                Toast.makeText(requireContext(), "Invalid 4-digit code", Toast.LENGTH_SHORT).show()
            }
        }

        binding.tvResend.setOnClickListener {
            resendOtp()
        }
    }

    private fun resendOtp() {
        val phone = phoneNumber ?: return
        
        binding.tvResend.isEnabled = false
        binding.tvResend.alpha = 0.5f
        
        val newOtp = String.format("%04d", Random.nextInt(10000))
        
        SmsSender.sendOtpSms(phone, newOtp) { success ->
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                if (success) {
                    receivedOtp = newOtp
                    Toast.makeText(requireContext(), "OTP resent to $phone", Toast.LENGTH_SHORT).show()
                    startTimer()
                } else {
                    Toast.makeText(requireContext(), "Failed to resend. Try again.", Toast.LENGTH_SHORT).show()
                    binding.tvResend.isEnabled = true
                    binding.tvResend.alpha = 1.0f
                }
            }
        }
    }

    private fun startTimer() {
        timer?.cancel()
        binding.tvResend.isEnabled = false
        binding.tvResend.alpha = 0.5f
        
        timer = object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                if (_binding == null) return
                val seconds = millisUntilFinished / 1000
                binding.tvTimer.text = String.format("00:%02d", seconds)
            }

            override fun onFinish() {
                if (_binding == null) return
                binding.tvResend.isEnabled = true
                binding.tvResend.alpha = 1.0f
                binding.tvTimer.text = "00:00"
            }
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        timer?.cancel()
        _binding = null
    }
}
