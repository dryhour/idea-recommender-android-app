package com.example.a1

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class ProfileActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)

        findViewById<EditText>(R.id.fullNameInput).setHintTextColor(android.graphics.Color.parseColor("#8899AA"))
        findViewById<EditText>(R.id.usernameInput).setHintTextColor(android.graphics.Color.parseColor("#8899AA"))
        findViewById<EditText>(R.id.emailInput).setHintTextColor(android.graphics.Color.parseColor("#8899AA"))

        firebaseAuth = FirebaseAuth.getInstance()

        // Profile fields
        val fullNameInput = findViewById<EditText>(R.id.fullNameInput)
        val usernameInput = findViewById<EditText>(R.id.usernameInput)
        val emailInput = findViewById<EditText>(R.id.emailInput)
        val profileImage = findViewById<ImageView>(R.id.profileImage)
        val saveButton = findViewById<Button>(R.id.saveButton)

        // Auto-fill email from Firebase Auth if available
        val user = firebaseAuth.currentUser
        if (user != null) {
            emailInput.setText(user.email)
        }

        // Get the current user's ID
        val currentUserId = firebaseAuth.currentUser?.uid ?: return

        // Save button click listener
        saveButton.setOnClickListener {
            // Get a reference to the Firebase Realtime Database
            val database = FirebaseDatabase.getInstance().reference

            // Capture the user's input from the EditText fields
            val fullName = fullNameInput.text.toString()
            val userName = usernameInput.text.toString()

            // Update the database with the new values
            val userRef = database.child("users").child(currentUserId)
            userRef.child("fullName").setValue(fullName)
            userRef.child("userName").setValue(userName)
                .addOnSuccessListener {
                    Toast.makeText(baseContext, "Profile updated successfully.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_profile -> {
                startActivity(Intent(this, ProfileActivity::class.java))
                true
            }
            R.id.menu_content_upload -> {
                startActivity(Intent(this, UploadActivity::class.java))
                true
            }
            R.id.menu_content_main -> {
                startActivity(Intent(this, MainActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}