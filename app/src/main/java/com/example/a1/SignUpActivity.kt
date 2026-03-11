package com.example.a1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.a1.ui.theme._1Theme

import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.example.a1.databinding.ActivitySignUpBinding

class SignUpActivity : ComponentActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var firebaseAuth: FirebaseAuth

    private fun isValidEmail(email: String): Boolean {
        return email.matches(Regex("[a-zA-Z0-9._-]+@[a-z]+\\.+[a-z]+"))
    }
    private fun isPasswordStrong(password: String): Boolean {
        return password.length > 6
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        findViewById<EditText>(R.id.usernameInput).setHintTextColor(android.graphics.Color.parseColor("#8899AA"))
        findViewById<EditText>(R.id.passwordInput).setHintTextColor(android.graphics.Color.parseColor("#8899AA"))

        // Initialize Firebase Auth
        firebaseAuth = FirebaseAuth.getInstance()

        binding.continueButton.setOnClickListener {
            val email = binding.usernameInput.text.toString().trim()
            val password = binding.passwordInput.text.toString().trim()

            if (isValidEmail(email) && isPasswordStrong(password)) {
                // Check if email and password are not empty
                if (email.isNotEmpty() && password.isNotEmpty()) {
                    // Create a new user with Firebase Authentication
                    firebaseAuth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this) { task ->
                            if (task.isSuccessful) {
                                // Navigate to sign-in or main app screen
                                val intent = Intent(this, MainActivity::class.java)
                                startActivity(intent)
                            } else {
                                // If sign up fails, display a message to the user
                                Toast.makeText(baseContext, "Authentication failed: ${task.exception?.message}",
                                    Toast.LENGTH_SHORT).show()
                            }
                        }
                } else {
                    Toast.makeText(baseContext, "Email and Password cannot be empty.",
                        Toast.LENGTH_SHORT).show()
                }
            } else {
                // Show appropriate error messages
                if (!isValidEmail(email)) {
                    Toast.makeText(this, "Invalid Email Format", Toast.LENGTH_SHORT).show()
                }
                if (!isPasswordStrong(password)) {
                    Toast.makeText(this, "Password is not strong enough", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val navigateButton = findViewById<Button>(R.id.loginButton)
        navigateButton.setOnClickListener {

            finish()
        }
    }
}

@Composable
fun Greeting3(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview3() {
    _1Theme {
        Greeting3("Android")
    }
}