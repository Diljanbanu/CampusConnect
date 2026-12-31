package com.example.campusconnect.view

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.campusconnect.databinding.FragmentResumeBuilderBinding
import com.example.campusconnect.model.Resume
import com.example.campusconnect.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.io.ByteArrayOutputStream
import java.io.OutputStream

class ResumeBuilderFragment : Fragment() {

    private var _binding: FragmentResumeBuilderBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private var selectedImageBitmap: Bitmap? = null
    private var existingProfileImageUrl: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResumeBuilderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupSpinners()
        loadExistingResumeData()
        
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnUploadPhoto.setOnClickListener {
            openGallery()
        }

        binding.btnGeneratePDF.setOnClickListener {
            if (validateForm()) {
                saveResumeDataAndGeneratePDF()
            }
        }
    }

    private fun setupSpinners() {
        val courses = arrayOf("BCA", "MCA", "B.Tech CE", "B.Tech IT", "BBA", "MBA")
        val courseAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, courses)
        binding.spinnerCourse.setAdapter(courseAdapter)

        val types = arrayOf("Internship", "Full-time", "Part-time", "Freelance")
        val typeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, types)
        binding.spinnerType.setAdapter(typeAdapter)
    }

    private fun validateForm(): Boolean {
        var isValid = true
        
        val requiredFields = mapOf(
            binding.etFullName to "Name",
            binding.etEmail to "Email",
            binding.etPhone to "Phone",
            binding.spinnerCourse to "Course",
            binding.etSemester to "Semester",
            binding.etDepartment to "Department",
            binding.etObjective to "Objective",
            binding.etSkills to "Skills",
            binding.etLanguages to "Languages",
            binding.etProjects to "Projects",
            binding.etCertificates to "Certificates",
            binding.etLinkedIn to "LinkedIn",
            binding.etGitHub to "GitHub"
        )

        for ((view, label) in requiredFields) {
            val value = view.text.toString().trim()
            if (value.isEmpty()) {
                view.error = "$label is required"
                isValid = false
            }
        }

        if (!isValid) {
            Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show()
        }

        return isValid
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        pickImageLauncher.launch(intent)
    }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val inputStream = requireContext().contentResolver.openInputStream(uri)
                selectedImageBitmap = BitmapFactory.decodeStream(inputStream)
                binding.ivProfessionalPhoto.setImageBitmap(selectedImageBitmap)
                binding.ivProfessionalPhoto.setPadding(0, 0, 0, 0)
            }
        }
    }

    private fun loadExistingResumeData() {
        val userId = auth.currentUser?.uid ?: return
        database.reference.child("Resumes").child(userId).get().addOnSuccessListener { snapshot ->
            if (_binding == null) return@addOnSuccessListener
            if (snapshot.exists()) {
                val resume = snapshot.getValue(Resume::class.java)
                resume?.let {
                    binding.etFullName.setText(it.fullName)
                    binding.etEmail.setText(it.email)
                    binding.etPhone.setText(it.phone)
                    binding.spinnerCourse.setText(it.course, false)
                    binding.etSemester.setText(it.semester)
                    binding.etDepartment.setText(it.department)
                    binding.etObjective.setText(it.objective)
                    binding.etSkills.setText(it.skills)
                    binding.etLanguages.setText(it.languages)
                    binding.etCompany.setText(it.company)
                    binding.etRole.setText(it.role)
                    binding.etDuration.setText(it.duration)
                    binding.spinnerType.setText(it.jobType, false)
                    binding.etWorkDesc.setText(it.workDescription)
                    binding.etProjects.setText(it.projects)
                    binding.etCertificates.setText(it.certificates)
                    binding.etLinkedIn.setText(it.linkedin)
                    binding.etGitHub.setText(it.github)

                    existingProfileImageUrl = it.profileImageUrl
                    if (!it.profileImageUrl.isNullOrEmpty()) {
                        try {
                            val decodedByte = Base64.decode(it.profileImageUrl, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(decodedByte, 0, decodedByte.size)
                            binding.ivProfessionalPhoto.setImageBitmap(bitmap)
                            binding.ivProfessionalPhoto.setPadding(0, 0, 0, 0)
                        } catch (e: Exception) {}
                    }
                }
            } else {
                loadBasicInfoFromUser()
            }
        }
    }

    private fun loadBasicInfoFromUser() {
        val userId = auth.currentUser?.uid ?: return
        database.reference.child("Users").child(userId).get().addOnSuccessListener { snapshot ->
            if (_binding == null) return@addOnSuccessListener
            val user = snapshot.getValue(User::class.java)
            user?.let {
                binding.etFullName.setText(it.fullName)
                binding.etEmail.setText(it.email)
                binding.etPhone.setText(it.mobile)
                binding.spinnerCourse.setText(it.branch, false)
                binding.etLinkedIn.setText(it.linkedin)
                binding.etGitHub.setText(it.github)
                
                if (!it.profileImageUrl.isNullOrEmpty()) {
                    existingProfileImageUrl = it.profileImageUrl
                    try {
                        val decodedByte = Base64.decode(it.profileImageUrl, Base64.DEFAULT)
                        val bitmap = BitmapFactory.decodeByteArray(decodedByte, 0, decodedByte.size)
                        binding.ivProfessionalPhoto.setImageBitmap(bitmap)
                        binding.ivProfessionalPhoto.setPadding(0, 0, 0, 0)
                    } catch (e: Exception) {}
                }
            }
        }
    }

    private fun saveResumeDataAndGeneratePDF() {
        val userId = auth.currentUser?.uid ?: return
        
        val profileImage = if (selectedImageBitmap != null) {
            encodeImage(selectedImageBitmap!!)
        } else {
            existingProfileImageUrl
        }

        val resume = Resume(
            userId = userId,
            profileImageUrl = profileImage,
            fullName = binding.etFullName.text.toString().trim(),
            email = binding.etEmail.text.toString().trim(),
            phone = binding.etPhone.text.toString().trim(),
            course = binding.spinnerCourse.text.toString().trim(),
            semester = binding.etSemester.text.toString().trim(),
            department = binding.etDepartment.text.toString().trim(),
            objective = binding.etObjective.text.toString().trim(),
            skills = binding.etSkills.text.toString().trim(),
            languages = binding.etLanguages.text.toString().trim(),
            company = binding.etCompany.text.toString().trim(),
            role = binding.etRole.text.toString().trim(),
            duration = binding.etDuration.text.toString().trim(),
            jobType = binding.spinnerType.text.toString().trim(),
            workDescription = binding.etWorkDesc.text.toString().trim(),
            projects = binding.etProjects.text.toString().trim(),
            certificates = binding.etCertificates.text.toString().trim(),
            linkedin = binding.etLinkedIn.text.toString().trim(),
            github = binding.etGitHub.text.toString().trim()
        )

        binding.btnGeneratePDF.isEnabled = false
        binding.btnGeneratePDF.text = "Saving..."

        database.reference.child("Resumes").child(userId).setValue(resume)
            .addOnSuccessListener {
                if (_binding == null) return@addOnSuccessListener
                Toast.makeText(requireContext(), "Data saved. Generating PDF...", Toast.LENGTH_SHORT).show()
                generateResumePDF(resume)
                binding.btnGeneratePDF.isEnabled = true
                binding.btnGeneratePDF.text = "Generate Professional PDF"
            }
            .addOnFailureListener {
                if (_binding == null) return@addOnFailureListener
                Toast.makeText(requireContext(), "Failed to save: ${it.message}", Toast.LENGTH_SHORT).show()
                binding.btnGeneratePDF.isEnabled = true
                binding.btnGeneratePDF.text = "Generate Professional PDF"
            }
    }

    private fun generateResumePDF(resume: Resume) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()
        
        var yPos = 50f
        val margin = 50f
        val pageWidth = 595f
        val contentWidth = pageWidth - (2 * margin)

        // --- Colors ---
        val colorPrimary = Color.parseColor("#2C3E50") // Professional Navy Blue
        val colorSecondary = Color.parseColor("#34495E") // Lighter Navy
        val colorGray = Color.parseColor("#7F8C8D")
        val colorBlack = Color.BLACK

        // --- Header Section ---
        paint.color = colorPrimary
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 26f
        canvas.drawText(resume.fullName?.uppercase() ?: "NAME", margin, yPos, paint)
        yPos += 20f

        paint.color = colorGray
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 10f
        val contactInfo = "${resume.email}  |  ${resume.phone}"
        canvas.drawText(contactInfo, margin, yPos, paint)
        yPos += 14f
        
        val socialInfo = "LinkedIn: ${resume.linkedin}  |  GitHub: ${resume.github}"
        canvas.drawText(socialInfo, margin, yPos, paint)
        yPos += 30f

        // --- Helper Functions ---
        fun drawLine() {
            paint.color = Color.parseColor("#DCDDE1")
            paint.strokeWidth = 1f
            canvas.drawLine(margin, yPos - 12f, pageWidth - margin, yPos - 12f, paint)
        }

        fun drawSectionHeader(title: String) {
            yPos += 10f
            paint.color = colorPrimary
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(title.uppercase(), margin, yPos, paint)
            yPos += 5f
            drawLine()
            yPos += 15f
        }

        fun drawText(text: String, isBold: Boolean = false, textSize: Float = 11f, extraMargin: Float = 0f, color: Int = colorBlack) {
            paint.color = color
            paint.textSize = textSize
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, if (isBold) Typeface.BOLD else Typeface.NORMAL)
            
            // Text Wrapping
            val words = text.split(" ")
            var line = ""
            for (word in words) {
                val testLine = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(testLine) > contentWidth - extraMargin) {
                    canvas.drawText(line, margin + extraMargin, yPos, paint)
                    yPos += textSize + 5f
                    line = word
                    
                    // Check for page overflow
                    if (yPos > 800f) break 
                } else {
                    line = testLine
                }
            }
            canvas.drawText(line, margin + extraMargin, yPos, paint)
            yPos += textSize + 10f
        }

        fun drawBulletPoint(text: String) {
            paint.color = colorPrimary
            canvas.drawCircle(margin + 5f, yPos - 5f, 2f, paint)
            drawText(text, extraMargin = 15f)
        }

        // --- 1. Professional Summary ---
        drawSectionHeader("Professional Summary")
        drawText(resume.objective ?: "Enthusiastic student at RK University seeking opportunities to apply technical skills in a professional environment.")

        // --- 2. Experience (Conditional) ---
        if (!resume.company.isNullOrEmpty()) {
            drawSectionHeader("Professional Experience")
            drawText("${resume.role} | ${resume.company}", true, 12f, color = colorSecondary)
            drawText("${resume.duration}  •  ${resume.jobType}", false, 10f, color = colorGray)
            
            // Draw work description as bullet points if it contains newlines or is long
            val desc = resume.workDescription ?: ""
            if (desc.contains("\n")) {
                desc.split("\n").forEach { if (it.trim().isNotEmpty()) drawBulletPoint(it.trim()) }
            } else {
                drawBulletPoint(desc)
            }
        }

        // --- 3. Key Projects ---
        if (!resume.projects.isNullOrEmpty()) {
            drawSectionHeader("Academic & Personal Projects")
            val projs = resume.projects ?: ""
            if (projs.contains("\n")) {
                projs.split("\n").forEach { if (it.trim().isNotEmpty()) drawBulletPoint(it.trim()) }
            } else {
                drawText(projs)
            }
        }

        // --- 4. Technical Skills ---
        drawSectionHeader("Core Competencies")
        drawText("Skills: ${resume.skills}", true, 11f)
        drawText("Languages: ${resume.languages}", false, 11f)

        // --- 5. Education ---
        drawSectionHeader("Education")
        drawText("${resume.course} in ${resume.department}", true, 12f, color = colorSecondary)
        drawText("RK University  •  Semester: ${resume.semester}", false, 11f)

        // --- 6. Certifications ---
        if (!resume.certificates.isNullOrEmpty()) {
            drawSectionHeader("Certifications")
            val certs = resume.certificates ?: ""
            if (certs.contains("\n")) {
                certs.split("\n").forEach { if (it.trim().isNotEmpty()) drawBulletPoint(it.trim()) }
            } else {
                drawText(certs)
            }
        }

        pdfDocument.finishPage(page)

        // Save to External Storage (Downloads)
        val fileName = "Resume_${resume.fullName?.replace(" ", "_")}.pdf"
        
        try {
            val resolver = requireContext().contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }

            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
            if (uri != null) {
                val outputStream = resolver.openOutputStream(uri)
                if (outputStream != null) {
                    pdfDocument.writeTo(outputStream)
                    outputStream.close()
                    Toast.makeText(requireContext(), "PDF saved to Downloads folder", Toast.LENGTH_LONG).show()
                    openPDF(uri)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Error saving PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun openPDF(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "No PDF viewer app found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun encodeImage(bm: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bm.compress(Bitmap.CompressFormat.JPEG, 50, baos)
        val b = baos.toByteArray()
        return Base64.encodeToString(b, Base64.DEFAULT)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
