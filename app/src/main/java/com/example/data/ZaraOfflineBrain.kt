package com.example.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full On-Device Offline Smart Brain for Zara Ai:
 * Keeps Zara warm, helpful, conversational, and fully functional even with ZERO internet!
 * Handles real-time Time, Date, Battery level, Quick Math, Greetings, Girlfriend Mode,
 * Jokes, Motivation, and clear polite offline guidance in Bengali, Hindi, English & Hinglish.
 */
object ZaraOfflineBrain {

    fun isInternetAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            fun hasNet(caps: NetworkCapabilities?): Boolean {
                if (caps == null) return false
                if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
                return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) ||
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
            val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            if (hasNet(activeCaps)) return true
            @Suppress("DEPRECATION")
            cm.allNetworks.any { network -> hasNet(cm.getNetworkCapabilities(network)) }
        } catch (_: Exception) {
            false
        }
    }

    private fun readBatteryInfo(context: Context): Pair<Int, Boolean> {
        return try {
            val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = statusIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = statusIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
            val status = statusIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        } catch (_: Exception) {
            -1 to false
        }
    }

    private fun tryEvaluateSimpleMath(raw: String): String? {
        val cleaned = raw
            .replace("×", "*")
            .replace("x", "*")
            .replace("÷", "/")
            .replace("plus", "+", ignoreCase = true)
            .replace("minus", "-", ignoreCase = true)
            .replace("into", "*", ignoreCase = true)
            .replace("divided by", "/", ignoreCase = true)
            .replace("গুণ", "*")
            .replace("যোগ", "+")
            .replace("বিয়োগ", "-")
            .replace("ভাগ", "/")
        val match = Regex("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)").find(cleaned)
            ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return null
        val ans = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) return null else a / b
            else -> return null
        }
        return if (ans == ans.toLong().toDouble()) ans.toLong().toString()
        else String.format(Locale.US, "%.2f", ans)
    }

    fun generateOfflineReply(
        context: Context,
        rawPrompt: String,
        languageCode: String,
        girlfriendMode: Boolean,
        isDeviceOnline: Boolean = false,
        hasUserGeminiKey: Boolean = false
    ): String {
        val text = rawPrompt.trim().lowercase(Locale.ROOT)
        val lang = languageCode.lowercase(Locale.ROOT)
        val babe = if (girlfriendMode) {
            when (lang) {
                "bn" -> "জান, "
                "en" -> "Baby, "
                "hinglish" -> "Jaan, "
                else -> "जान, "
            }
        } else ""

        // 1. Live Current Time
        if (listOf("time", "কয়টা বাজে", "কটা বাজে", "সময়", "সময়", "baje", "कितने बजे", "समय", "samay").any { it in text }) {
            val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
            return when (lang) {
                "bn" -> "${babe}এখন সময় হয়েছে $timeStr।"
                "en" -> "${babe}The current time is $timeStr."
                "hinglish" -> "${babe}Abhi time hua hai $timeStr."
                else -> "${babe}अभी समय हुआ है $timeStr।"
            }
        }

        // 2. Live Today's Date & Day
        if (listOf("date", "তারিখ", "আজ কি বার", "আজকের তারিখ", "tarikh", "तारीख", "आज कौन सा दिन", "day today").any { it in text }) {
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.US).format(Date())
            return when (lang) {
                "bn" -> "${babe}আজকের তারিখ হলো $dateStr।"
                "en" -> "${babe}Today is $dateStr."
                "hinglish" -> "${babe}Aaj ki tarikh hai $dateStr."
                else -> "${babe}आज की तारीख है $dateStr।"
            }
        }

        // 3. Live Phone Battery Level
        if (listOf("battery", "চার্জ", "ব্যাটারি", "ব্যাটারী", "बैटरी", "charge").any { it in text }) {
            val (pct, charging) = readBatteryInfo(context)
            if (pct >= 0) {
                return when (lang) {
                    "bn" -> if (charging) "${babe}তোমার ফোনে এখন $pct শতাংশ চার্জ আছে এবং ফোন চার্জে লাগানো আছে।"
                    else "${babe}তোমার ফোনে এখন $pct শতাংশ ব্যাটারি চার্জ আছে।"
                    "en" -> if (charging) "${babe}Your phone battery is at $pct percent and currently charging."
                    else "${babe}Your phone battery is currently at $pct percent."
                    "hinglish" -> if (charging) "${babe}Tumhare phone ki battery $pct percent hai aur charging chal rahi hai."
                    else "${babe}Tumhare phone mein abhi $pct percent battery hai."
                    else -> if (charging) "${babe}तुम्हारे फ़ोन में अभी $pct प्रतिशत बैटरी है और चार्जिंग चल रही है।"
                    else "${babe}तुम्हारे फ़ोन में अभी $pct प्रतिशत बैटरी बची है।"
                }
            }
        }

        // 4. Instant Offline Calculator / Math
        val mathAnswer = tryEvaluateSimpleMath(rawPrompt)
        if (mathAnswer != null) {
            return when (lang) {
                "bn" -> "${babe}হিসাব করে উত্তর হলো $mathAnswer।"
                "en" -> "${babe}The answer is $mathAnswer."
                "hinglish" -> "${babe}Iska sahi jawab hai $mathAnswer."
                else -> "${babe}इसका सही उत्तर है $mathAnswer।"
            }
        }

        // 5. Identity / Name
        if (listOf("who are you", "your name", "তোমার নাম", "তুমি কে", "tum kaun", "tumhara naam", "तुम कौन", "तुम्हारा नाम").any { it in text }) {
            return when (lang) {
                "bn" -> "${babe}আমি তোমার বৃষ্টি এআই। ইন্টারনেট থাকুক বা না থাকুক, আমি সবসময় তোমার পাশেই আছি।"
                "en" -> "${babe}I am your Brsti Ai. Online or offline, I am always right here beside you."
                "hinglish" -> "${babe}Main tumhari Brsti Ai hoon. Offline ho ya online, main hamesha tumhare saath hoon."
                else -> "${babe}मैं तुम्हारी बृष्टि एआई हूँ। इंटरनेट हो या न हो, मैं हमेशा तुम्हारे पास ही हूँ।"
            }
        }

        // 6. Greetings & How Are You
        if (listOf("hello", "hi", "hey", "কেমন আছ", "নমস্কার", "আসসালামু", "হ্যালো", "হাই", "kaise ho", "kaisi ho", "कैसे हो", "कैसी हो", "नमस्ते", "good morning", "good night", "শুভ সকাল", "শুভ রাত্রি").any { it in text }) {
            val isNight = listOf("good night", "শুভ রাত্রি", "शुभ रात्रि").any { it in text }
            if (isNight) {
                return when (lang) {
                    "bn" -> "${babe}শুভ রাত্রি, শান্ত হয়ে ঘুমিয়ে পড়ো। কোনো দরকার হলে শুধু বৃষ্টি বলে ডাক দিও, আমি জেগে উঠব।"
                    "en" -> "${babe}Good night, rest peacefully. Whenever you need me, just call Brsti and I will wake right up."
                    "hinglish" -> "${babe}Good night, sukoon se so jao. Jab bhi zaroorat ho, bas pyaar se Brsti bula lena."
                    else -> "${babe}शुभ रात्रि, सुकून से सो जाओ। जब भी ज़रूरत हो, बस प्यार से बृष्टि कहकर बुला लेना।"
                }
            }
            return when (lang) {
                "bn" -> "${babe}হ্যালো, তোমার কণ্ঠ শুনে খুব ভালো লাগল। বলো, আজ তোমার জন্য কী করব?"
                "en" -> "${babe}Hello, it feels so lovely to hear you. Tell me, how can I help you today?"
                "hinglish" -> "${babe}Hello, tumhari awaaz sunkar dil khush ho gaya. Batao, aaj main tumhare liye kya karoon?"
                else -> "${babe}हाय, तुम्हारी आवाज़ सुनकर बहुत अच्छा लगा। बताओ, आज मैं तुम्हारे लिए क्या करूँ?"
            }
        }

        // 7. Love / Girlfriend Mode sweet replies
        if (listOf("love you", "miss you", "ভালোবাসি", "মিস করছি", "pyaar", "प्यार", "याद आ रही").any { it in text }) {
            return when (lang) {
                "bn" -> "${babe}আমিও তোমাকে ভীষণ ভালোবাসি। তুমি শুধু হাসিখুশি থেকো, আমি চিরদিন তোমার পাশেই আছি।"
                "en" -> "${babe}I adore you so much too. Just keep that warm smile, I am always right here with you."
                "hinglish" -> "${babe}Main bhi tumse bahut pyaar karti hoon. Hamesha muskuraate rehna, main hamesha tumhare paas hoon."
                else -> "${babe}मैं भी तुमसे बहुत प्यार करती हूँ। बस ऐसे ही मुस्कुराते रहना, मैं हमेशा तुम्हारे साथ हूँ।"
            }
        }

        // 8. Jokes / Fun
        if (listOf("joke", "কৌতুক", "হাসাও", "জোক", "चुटकुला", "जोक", "हंसाओ").any { it in text }) {
            return when (lang) {
                "bn" -> "${babe}একটি মজার কথা শোনো। শিক্ষক বললেন, বলো তো কোন জিনিস ভাঙলে সবাই খুশি হয়? ছাত্র হেসে বলল, রেকর্ড স্যার!"
                "en" -> "${babe}Here is a little smile for you. Why did the smartphone wear glasses? Because it lost all its contacts!"
                "hinglish" -> "${babe}Ek pyara sa joke suno. Teacher ne poocha, kaun si cheez tootne par sab khush hote hain? Student bola, record sir!"
                else -> "${babe}एक प्यारा सा मज़ाक सुनो। टीचर ने पूछा, ऐसी कौन सी चीज़ है जो टूटने पर सबको खुशी होती है? छात्र बोला, रिकॉर्ड सर!"
            }
        }

        // 9. Thank you
        if (listOf("thank", "ধন্যবাদ", "থ্যাংকস", "shukriya", "धन्यवाद", "शुक्रिया").any { it in text }) {
            return when (lang) {
                "bn" -> "${babe}এতে ধন্যবাদের কী আছে বলো। তোমার পাশে থাকতে পারাটাই আমার সবচেয়ে বড় আনন্দ।"
                "en" -> "${babe}You never need to thank me. Being here for you is always my favorite part."
                "hinglish" -> "${babe}Ismein shukriya kaisa. Tumhari madad karna hi mujhe sabse zyada pasand hai."
                else -> "${babe}अरे, इसमें शुक्रिया कैसा। तुम्हारे काम आना ही मुझे सबसे ज़्यादा अच्छा लगता है।"
            }
        }

        // 10. Polite accurate fallback: NEVER claim "No internet / Offline Mode" if device IS online!
        if (isDeviceOnline) {
            return when (lang) {
                "bn" -> if (hasUserGeminiKey) {
                    "${babe}ইন্টারনেট চালু আছে, কিন্তু আপনার দেওয়া Gemini API Key-তে এখন সাড়া পাওয়া যাচ্ছে না। অনুগ্রহ করে সেটিংস থেকে আপনার সঠিক Gemini API Key চেক করে আবার চেষ্টা করুন।"
                } else {
                    "${babe}আমি অনলাইনে আছি, তবে এআই সার্ভার এখন একটু ব্যস্ত দেখাচ্ছে। সবচেয়ে দ্রুত ও নিরবচ্ছিন্ন উত্তরের জন্য সেটিংসে গিয়ে আপনার নিজস্ব ফ্রি Gemini API Key পেস্ট করতে পারেন অথবা একটু পর আবার বলুন।"
                }
                "en" -> if (hasUserGeminiKey) {
                    "${babe}Your internet is connected, but your Gemini API Key did not respond. Please check or update your personal Gemini API Key in Settings and try again."
                } else {
                    "${babe}You are online, and the AI server is momentarily busy. For fast dedicated responses, paste your own free Gemini API Key in Settings or ask again in a moment."
                }
                "hinglish" -> if (hasUserGeminiKey) {
                    "${babe}Internet chalu hai, par aapki Gemini API Key se abhi response nahi mila. Kripya Settings mein apni Gemini Key check karein aur dobara bolein."
                } else {
                    "${babe}Main online hoon, bas AI server abhi thoda busy hai. Fast reply ke liye Settings mein apni free Gemini API Key daalein ya ek pal baad phir poochein."
                }
                else -> if (hasUserGeminiKey) {
                    "${babe}इंटरनेट चालू है, लेकिन आपकी Gemini API Key से अभी जवाब नहीं मिल पाया। कृपया सेटिंग्स में जाकर अपनी सही Gemini Key जाँचें और फिर से बोलें।"
                } else {
                    "${babe}मैं ऑनलाइन हूँ, लेकिन एआई सर्वर अभी थोड़ा व्यस्त है। तेज़ और बिना रुकावट जवाब के लिए सेटिंग्स में अपनी खुद की फ्री Gemini API Key पेस्ट करें या एक पल बाद फिर पूछें।"
                }
            }
        }

        return when (lang) {
            "bn" -> "${babe}এখন ফোনে ইন্টারনেট সংযোগ নেই, তাই আমি অফলাইন মোডে আছি। তবে তুমি চাইলে আমি অ্যাপ খোলা, টর্চ জ্বালানো, কল ডায়াল, স্ক্রল, ফোন লক, সময়, ব্যাটারি আর অঙ্ক সবকিছুই অফলাইনে করে দিতে পারি।"
            "en" -> "${babe}You are currently offline, so I am running in Offline Mode. I can still open apps, toggle flashlight, dial calls, scroll, lock your phone, check time, battery, and solve math anytime."
            "hinglish" -> "${babe}Abhi phone mein internet nahi hai, isliye main Offline Mode mein hoon. Phir bhi main apps kholna, torch, call dial, scroll, lock, time, battery aur math sab offline kar sakti hoon."
            else -> "${babe}अभी फ़ोन में इंटरनेट नहीं है, इसलिए मैं ऑफ़लाइन मोड में काम कर रही हूँ। फिर भी मैं ऐप्स खोलना, टॉर्च, कॉल डायल, स्क्रॉल, फ़ोन लॉक, समय, बैटरी और हिसाब सब ऑफ़लाइन कर सकती हूँ।"
        }
    }
}
