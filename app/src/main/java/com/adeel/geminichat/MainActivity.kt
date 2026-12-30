package com.adeel.geminichat

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.app.Activity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Gemini Chat — a simple AI chat app.
 *
 * Model: gemini-2.5-flash (Google's stable Flash model, via the
 * Gemini API at generativelanguage.googleapis.com). To change it,
 * edit MODEL below — no other code changes are needed.
 *
 * The user's API key is stored only in SharedPreferences on this
 * phone and is sent only to Google's Gemini API. No key is
 * hard-coded anywhere in this app.
 */
class MainActivity : Activity() {

    companion object {
        private const val MODEL = "gemini-2.5-flash"
        private const val PREFS = "gemini_chat"
        private const val KEY_API = "api_key"
        private const val KEY_HISTORY = "history"
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var messagesLayout: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var etMessage: EditText
    private lateinit var tvTyping: TextView
    private lateinit var settingsPanel: LinearLayout
    private lateinit var etApiKey: EditText
    private lateinit var tvKeyStatus: TextView
    private lateinit var promptRow: LinearLayout

    // role = "user" or "model"
    private val history = mutableListOf<Pair<String, String>>()

    private val prompts: LinkedHashMap<String, List<String>> = linkedMapOf(
        "Everyday" to listOf(
            "What are the 3 most important things I should do today, and in what order?",
            "Summarise this in simple words: [paste text]",
            "Help me make a decision — list the pros and cons of [choice]",
            "Explain this like I'm 10 years old: [topic]",
            "What questions should I ask before I agree to this?"
        ),
        "Health" to listOf(
            "What are the warning signs I should not ignore for [symptom]?",
            "Help me plan a simple healthy week of meals on a budget",
            "What should I ask my doctor at my next appointment about [condition]?"
        ),
        "Money" to listOf(
            "Explain this investment in simple words — what are the risks?",
            "Help me make a monthly budget for [income] and my usual bills",
            "Is this a good deal, or am I missing a hidden cost? [paste details]"
        ),
        "Work" to listOf(
            "Help me write a short, polite email to my manager about [topic]",
            "How do I explain a mistake at work and fix it?",
            "Help me prepare for a job interview for [role]"
        ),
        "Pakistan / travel" to listOf(
            "What documents do I need to travel from the UK to Pakistan?",
            "Help me plan a trip to Multan — flights, what to pack, what to expect",
            "Translate this to Urdu, in simple everyday words: [text]"
        ),
        "Learning / ideas" to listOf(
            "Teach me one useful thing about [topic] in 2 minutes",
            "Give me 5 ideas for [project / story / business]",
            "Quiz me with 5 questions about [topic], one at a time"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        messagesLayout = findViewById(R.id.messagesLayout)
        scrollView = findViewById(R.id.scrollView)
        etMessage = findViewById(R.id.etMessage)
        tvTyping = findViewById(R.id.tvTyping)
        settingsPanel = findViewById(R.id.settingsPanel)
        etApiKey = findViewById(R.id.etApiKey)
        tvKeyStatus = findViewById(R.id.tvKeyStatus)
        promptRow = findViewById(R.id.promptRow)

        // Settings
        etApiKey.setText(prefs.getString(KEY_API, "") ?: "")
        updateKeyStatus()
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            settingsPanel.visibility =
                if (settingsPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        findViewById<Button>(R.id.btnSaveKey).setOnClickListener {
            val key = etApiKey.text.toString().trim()
            prefs.edit().putString(KEY_API, key).apply()
            updateKeyStatus()
            if (key.isNotEmpty()) {
                settingsPanel.visibility = View.GONE
                Toast.makeText(this, "API key saved on this phone", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Please paste your API key first", Toast.LENGTH_SHORT).show()
            }
        }

        // Show the settings panel on first run, when no key is saved yet.
        if (prefs.getString(KEY_API, "").isNullOrBlank()) {
            settingsPanel.visibility = View.VISIBLE
        }

        // Clear chat
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            history.clear()
            prefs.edit().remove(KEY_HISTORY).apply()
            messagesLayout.removeAllViews()
            addWelcomeMessage()
        }

        // Prompt categories
        val spinner = findViewById<Spinner>(R.id.spCategory)
        val categories = prompts.keys.toList()
        spinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, categories
        )
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {
                showPrompts(categories[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
        showPrompts(categories[0])

        // Send
        findViewById<Button>(R.id.btnSend).setOnClickListener { sendMessage() }

        // Restore saved chat history, or show a welcome message.
        loadHistory()
        if (history.isEmpty()) {
            addWelcomeMessage()
        } else {
            for ((role, text) in history) addBubble(role, text)
        }
    }

    private fun updateKeyStatus() {
        val hasKey = !prefs.getString(KEY_API, "").isNullOrBlank()
        tvKeyStatus.text = if (hasKey) {
            "✓ API key saved on this phone."
        } else {
            "No API key saved yet."
        }
    }

    private fun addWelcomeMessage() {
        addBubble(
            "model",
            "Hello! I'm Gemini. Tap a quick prompt below, edit it if you need to, " +
                "then press Send — or just type your own question."
        )
    }

    private fun showPrompts(category: String) {
        promptRow.removeAllViews()
        for (prompt in prompts[category] ?: emptyList()) {
            val button = Button(this).apply {
                text = prompt
                textSize = 15f
                setOnClickListener {
                    // Put the prompt in the input box so the user can
                    // edit the [placeholder] before sending it.
                    etMessage.setText(prompt)
                    etMessage.setSelection(prompt.length)
                    etMessage.requestFocus()
                }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 16, 0)
            promptRow.addView(button, params)
        }
    }

    private fun addBubble(role: String, text: String) {
        val view = TextView(this).apply {
            this.text = if (role == "user") "You: $text" else "Gemini: $text"
            textSize = 17f
            setPadding(24, 16, 24, 16)
            setBackgroundColor(
                if (role == "user") Color.parseColor("#D6EAF8") else Color.parseColor("#F2F2F2")
            )
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 16)
        messagesLayout.addView(view, params)
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return

        val apiKey = prefs.getString(KEY_API, "") ?: ""
        if (apiKey.isBlank()) {
            addBubble("model", "Please add your Gemini API key first — tap “API key” at the top. You can get a free key from Google AI Studio (aistudio.google.com).")
            settingsPanel.visibility = View.VISIBLE
            return
        }

        etMessage.setText("")
        history.add("user" to text)
        addBubble("user", text)
        saveHistory()
        tvTyping.visibility = View.VISIBLE

        thread {
            val reply = callGemini(apiKey)
            runOnUiThread {
                tvTyping.visibility = View.GONE
                history.add("model" to reply)
                addBubble("model", reply)
                saveHistory()
            }
        }
    }

    private fun callGemini(apiKey: String): String {
        return try {
            val url = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/" +
                    "$MODEL:generateContent?key=$apiKey"
            )
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 30_000
                readTimeout = 60_000
                doOutput = true
            }

            // Send the last 12 messages as conversation history.
            val contents = JSONArray()
            for ((role, text) in history.takeLast(12)) {
                val part = JSONObject().put("text", text)
                val content = JSONObject()
                    .put("role", if (role == "user") "user" else "model")
                    .put("parts", JSONArray().put(part))
                contents.put(content)
            }
            val body = JSONObject().put("contents", contents).toString()

            OutputStreamWriter(connection.outputStream).use { it.write(body) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            connection.disconnect()

            if (code !in 200..299) {
                val message = try {
                    JSONObject(response).getJSONObject("error").optString("message", "")
                } catch (e: Exception) {
                    ""
                }
                return when (code) {
                    400, 403 -> "That API key didn't work (error $code). Please check the key you pasted — tap “API key” at the top to re-enter it. $message"
                    else -> "Sorry, Gemini returned an error ($code). Please try again. $message"
                }
            }

            val text = JSONObject(response)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
            text
        } catch (e: java.net.UnknownHostException) {
            "No internet connection. Please check your Wi-Fi or mobile data and try again."
        } catch (e: java.net.SocketTimeoutException) {
            "Gemini took too long to reply. Please try again."
        } catch (e: Exception) {
            "Sorry, something went wrong: ${e.message ?: "unknown error"}. Please try again."
        }
    }

    private fun saveHistory() {
        val array = JSONArray()
        for ((role, text) in history) {
            array.put(JSONObject().put("role", role).put("text", text))
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    private fun loadHistory() {
        val saved = prefs.getString(KEY_HISTORY, null) ?: return
        try {
            val array = JSONArray(saved)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                history.add(item.getString("role") to item.getString("text"))
            }
        } catch (e: Exception) {
            // Corrupt saved history — start fresh.
            history.clear()
        }
    }
}
