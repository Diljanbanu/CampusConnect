package com.example.campusconnect.util

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Properties
import javax.mail.*
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

object EmailSender {

    private const val SENDER_EMAIL = "campusconnect2801@gmail.com"
    private const val SENDER_PASSWORD = "gbyu jnug qwws tmvw"

    fun sendWelcomeEmail(
        recipientEmail: String,
        studentName: String
    ) {
        val subject = "Welcome to CampusConnect - Your Account is Activated!"
        val body = """
            Dear $studentName,

            Welcome to CampusConnect.

            Your RK University student account has been successfully activated, and you now have access to the official student collaboration platform designed to connect students, skills, startups, and campus opportunities in one place.

            Through CampusConnect, you can:

            • Showcase your professional skills and projects
            • Connect and collaborate with fellow students
            • Participate in university events and workshops
            • Explore startup opportunities and innovation communities
            • Build your academic and professional network
            • Communicate through real-time messaging and collaboration tools

            Registered Account Information
            --------------------------------------------------
            Name        : $studentName
            Email       : $recipientEmail
            --------------------------------------------------

            We encourage you to complete your profile and actively participate in the CampusConnect community.

            Thank you for being a part of CampusConnect.

            Warm Regards,  
            CampusConnect Team  
            RK University

            Connect • Collaborate • Innovate
        """.trimIndent()

        send(recipientEmail, subject, body)
    }

    fun sendOtpEmail(recipientEmail: String, otp: String, callback: (Boolean) -> Unit) {
        val subject = "Password Reset - Your OTP for CampusConnect"
        val body = """
            Hello,

            We received a request to reset your CampusConnect password.
            Use the following One-Time Password (OTP) to proceed:

            OTP: $otp

            This code is valid for 10 minutes. If you did not request a password reset, please ignore this email.

            Warm Regards,
            CampusConnect Team
            RK University
        """.trimIndent()

        send(recipientEmail, subject, body, callback)
    }

    private fun send(recipientEmail: String, subject: String, body: String, callback: ((Boolean) -> Unit)? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val props = Properties().apply {
                    put("mail.smtp.host", "smtp.gmail.com")
                    put("mail.smtp.socketFactory.port", "465")
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.port", "465")
                }

                val session = Session.getInstance(props, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD)
                    }
                })

                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(SENDER_EMAIL, "CampusConnect Team"))
                    setRecipient(javax.mail.Message.RecipientType.TO, InternetAddress(recipientEmail))
                    setSubject(subject)
                    setText(body)
                }

                Transport.send(message)
                Log.d("EmailSender", "Email sent successfully to $recipientEmail")
                callback?.invoke(true)
            } catch (e: Exception) {
                Log.e("EmailSender", "Failed to send email: ${e.message}")
                e.printStackTrace()
                callback?.invoke(false)
            }
        }
    }
}
