package com.example.tweenpay

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.example.tweenpay.databinding.FragmentProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var binding: FragmentProfileBinding
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val userRef = FirebaseDatabase.getInstance().getReference("Users")
    private val storageRef = FirebaseStorage.getInstance().reference

    // Modern way to pick image from gallery
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            uploadProfileImage(it)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentProfileBinding.bind(view)

        val userId = auth.currentUser?.uid
        if (userId != null) {
            getUserData(userId)
        }

        binding.btnSignOut.setOnClickListener {
            signOutUser()
        }

        // Launch gallery picker
        binding.editProfilePic.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
    }

    private fun getUserData(userId: String) {
        userRef.child(userId).get().addOnSuccessListener { snapshot ->
            val tweenPayId = snapshot.child("tweenPayId").getValue(String::class.java)
            val email = snapshot.child("email").getValue(String::class.java) ?: "Not Available"
            val profileImageUrl = snapshot.child("profileImageUrl").getValue(String::class.java)

            binding.tvEmail.text = "Email: $email"
            if (!profileImageUrl.isNullOrBlank()) {
                loadProfileImage(userId)
            }

            if (tweenPayId != null) {
                binding.tvTweenPayIdValue.text = tweenPayId
                binding.ivQRCode.setImageBitmap(generateQRCode(tweenPayId))
            } else {
                Toast.makeText(requireContext(), "Failed to fetch user data.", Toast.LENGTH_SHORT).show()
            }
        }.addOnFailureListener {
            Toast.makeText(requireContext(), "Error fetching user data.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun uploadProfileImage(uri: Uri) {
        val uid = auth.currentUser?.uid ?: return
        val imageRef = storageRef.child("profile_images/$uid.jpg")
        imageRef.putFile(uri)
            .addOnSuccessListener {
                imageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                    userRef.child(uid).child("profileImageUrl").setValue(downloadUri.toString())
                    binding.profileImageView.setImageURI(uri)
                    Toast.makeText(requireContext(), "Profile image updated", Toast.LENGTH_SHORT).show()
                }.addOnFailureListener {
                    Toast.makeText(requireContext(), "Upload succeeded but URL fetch failed", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Image upload failed", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadProfileImage(uid: String) {
        storageRef.child("profile_images/$uid.jpg").getBytes(1024 * 1024)
            .addOnSuccessListener { bytes ->
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                binding.profileImageView.setImageBitmap(bitmap)
            }
            .addOnFailureListener {
                // Keep default avatar if image does not exist.
            }
    }

    private fun generateQRCode(tweenPayId: String): Bitmap {
        val writer = QRCodeWriter()
        val hints = hashMapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 1)
        val bitMatrix = writer.encode(tweenPayId, BarcodeFormat.QR_CODE, 500, 500, hints)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        return bitmap
    }

    private fun signOutUser() {
        auth.signOut()
        startActivity(Intent(requireContext(), SignInActivity::class.java))
        requireActivity().finish()
    }
}
