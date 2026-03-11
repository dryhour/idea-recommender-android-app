package com.example.a1

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.UUID

class UploadActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var postsContainer: LinearLayout
    private var currentUsername: String = ""
    private var currentProfilePicUrl: String = ""

    private val favoritedPostIds = mutableSetOf<String>()

    private var sortMode = 0

    private data class PostData(
        val postId: String,
        val text: String,
        val username: String,
        val profilePicUrl: String,
        val likeCount: Int = 0
    )
    private val allPosts = mutableListOf<PostData>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_upload)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.upload)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        firebaseAuth = FirebaseAuth.getInstance()

        val postInput = findViewById<EditText>(R.id.postEditText)
        postInput.setTextColor(android.graphics.Color.WHITE)
        postInput.setHintTextColor(android.graphics.Color.parseColor("#445566"))
        val submitButton = findViewById<Button>(R.id.submitButton)
        postsContainer = findViewById(R.id.postsContainer)

        val filterFavoritesButton = findViewById<Button>(R.id.filterFavoritesButton)
        filterFavoritesButton.text = sortModeLabel()
        filterFavoritesButton.setOnClickListener {
            sortMode = (sortMode + 1) % 3
            filterFavoritesButton.text = sortModeLabel()
            renderPosts()
        }

        val currentUserId = firebaseAuth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance().reference

        database.child("users").child(currentUserId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    currentUsername = snapshot.child("userName").getValue(String::class.java) ?: ""
                    currentProfilePicUrl = snapshot.child("profilePicUrl").getValue(String::class.java) ?: ""
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        database.child("favorites").child(currentUserId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    favoritedPostIds.clear()
                    snapshot.children.forEach { child ->
                        if (child.getValue(Boolean::class.java) == true) {
                            favoritedPostIds.add(child.key ?: return@forEach)
                        }
                    }
                    renderPosts()
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        submitButton.setOnClickListener {
            val postText = postInput.text.toString()
            if (postText.isNotEmpty()) {
                val postId = UUID.randomUUID().toString()
                val postMap = hashMapOf<String, Any>(
                    "text" to postText,
                    "username" to currentUsername,
                    "profilePicUrl" to currentProfilePicUrl,
                    "likeCount" to 0
                )
                database.child("posts").child(postId).setValue(postMap)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Post submitted!", Toast.LENGTH_SHORT).show()
                    }
                postInput.text.clear()
            } else {
                Toast.makeText(this, "Post cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }

        fetchAllPosts()
    }

    private fun sortModeLabel(): String = when (sortMode) {
        0 -> "⇅ Sort"
        1 -> "↑ Most Liked"
        2 -> "↓ Least Liked"
        else -> "⇅ Sort"
    }

    private fun toggleFavorite(postId: String) {
        val currentUserId = firebaseAuth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance().reference
        val favRef = database.child("favorites").child(currentUserId).child(postId)
        val likeCountRef = database.child("posts").child(postId).child("likeCount")

        if (favoritedPostIds.contains(postId)) {
            favoritedPostIds.remove(postId)
            favRef.removeValue()
            likeCountRef.get().addOnSuccessListener { snapshot ->
                val current = snapshot.getValue(Int::class.java) ?: 0
                likeCountRef.setValue(maxOf(0, current - 1))
            }
        } else {
            favoritedPostIds.add(postId)
            favRef.setValue(true)
            likeCountRef.get().addOnSuccessListener { snapshot ->
                val current = snapshot.getValue(Int::class.java) ?: 0
                likeCountRef.setValue(current + 1)
            }
        }
        renderPosts()
    }

    private fun renderPosts() {
        postsContainer.removeAllViews()

        val postsToShow: List<PostData> = when (sortMode) {
            1 -> allPosts.sortedByDescending { it.likeCount }
            2 -> allPosts.filter { favoritedPostIds.contains(it.postId) }
                .sortedBy { it.likeCount }
            else -> allPosts
        }

        val dp = resources.displayMetrics.density

        postsToShow.forEach { post ->
            val isFavorited = favoritedPostIds.contains(post.postId)

            val postCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(android.graphics.Color.parseColor("#0A0A0F"))
                setPadding((16*dp).toInt(), (12*dp).toInt(), (16*dp).toInt(), (12*dp).toInt())
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 0, 0, (8*dp).toInt())
            }

            val profilePic = ImageView(this).apply {
                val size = (44 * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (12 * dp).toInt()
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(android.graphics.Color.parseColor("#1A1A2E"))
            }

            if (post.profilePicUrl.isNotEmpty()) {
                Glide.with(this).load(post.profilePicUrl).circleCrop().into(profilePic)
            }

            val textContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val usernameView = TextView(this).apply {
                text = post.username
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(android.graphics.Color.WHITE)
            }

            val postTextView = TextView(this).apply {
                text = post.text
                textSize = 15f
                setTextColor(android.graphics.Color.parseColor("#CCDDEE"))
                setPadding(0, (4*dp).toInt(), 0, 0)
            }

            textContainer.addView(usernameView)
            textContainer.addView(postTextView)
            topRow.addView(profilePic)
            topRow.addView(textContainer)

            val actionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, (4*dp).toInt(), 0, 0)
                gravity = android.view.Gravity.CENTER_VERTICAL
            }

            val replyButton = Button(this).apply {
                text = "↩ Reply"
                textSize = 12f
                setTextColor(android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#8899AA")))
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.TRANSPARENT)
                setPadding(0, 0, (16*dp).toInt(), 0)
                setOnClickListener {
                    Log.d("ContentUpload", "Reply clicked on post by ${post.username}")
                }
            }

            val favoriteButton = Button(this).apply {
                text = if (isFavorited) "❤" else "♡"
                textSize = 14f
                setTextColor(android.content.res.ColorStateList.valueOf(
                    if (isFavorited) android.graphics.Color.parseColor("#1E90FF")
                    else android.graphics.Color.parseColor("#8899AA")
                ))
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.TRANSPARENT)
                setOnClickListener { toggleFavorite(post.postId) }
            }

            val likeCountView = TextView(this).apply {
                text = post.likeCount.toString()
                textSize = 13f
                setTextColor(android.graphics.Color.parseColor(
                    if (isFavorited) "#1E90FF" else "#8899AA"
                ))
                setPadding((4*dp).toInt(), 0, 0, 0)
            }

            actionRow.addView(replyButton)
            actionRow.addView(favoriteButton)
            actionRow.addView(likeCountView)

            val divider = android.view.View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1)
                setBackgroundColor(android.graphics.Color.parseColor("#1A1A2E"))
            }

            postCard.addView(topRow)
            postCard.addView(actionRow)
            postCard.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL })
            postsContainer.addView(postCard)
            postsContainer.addView(divider)
        }
    }

    private fun fetchAllPosts() {
        val database = FirebaseDatabase.getInstance().reference
        database.child("posts").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allPosts.clear()
                snapshot.children.forEach { postSnapshot ->
                    val postId = postSnapshot.key ?: return@forEach
                    val text = postSnapshot.child("text").getValue(String::class.java) ?: ""
                    val username = postSnapshot.child("username").getValue(String::class.java) ?: "Anonymous"
                    val profilePicUrl = postSnapshot.child("profilePicUrl").getValue(String::class.java) ?: ""
                    val likeCount = postSnapshot.child("likeCount").getValue(Int::class.java) ?: 0
                    allPosts.add(PostData(postId, text, username, profilePicUrl, likeCount))
                }
                renderPosts()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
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