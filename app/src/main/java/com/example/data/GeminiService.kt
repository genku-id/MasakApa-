package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Models for Gemini REST API ---

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<ContentJson>,
    val generationConfig: GenerationConfigJson? = null,
    val systemInstruction: ContentJson? = null
)

@JsonClass(generateAdapter = true)
data class ContentJson(
    val parts: List<PartJson>
)

@JsonClass(generateAdapter = true)
data class PartJson(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfigJson(
    val temperature: Float? = null,
    val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<CandidateJson>? = null
)

@JsonClass(generateAdapter = true)
data class CandidateJson(
    val content: ContentJson? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

class GeminiRepository {
    private val apiService = RetrofitClient.service

    suspend fun generateRecipeChat(
        chatHistory: List<Pair<String, Boolean>>, // Pair of Content with Boolean (isUser)
        userPrompt: String
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Maaf, kunci API (GEMINI_API_KEY) belum dikonfigurasi melalui Secrets Panel di AI Studio. Silakan konfigurasi terlebih dahulu agar Chef AI dapat memasak rekomendasi Anda!"
        }

        // Build the contents history for contextual chats
        val contents = mutableListOf<ContentJson>()
        
        for (turn in chatHistory) {
            val roleText = if (turn.second) {
                "user: ${turn.first}"
            } else {
                "model: ${turn.first}"
            }
            contents.add(ContentJson(listOf(PartJson(text = roleText))))
        }
        
        // Add the current user prompt
        contents.add(ContentJson(listOf(PartJson(text = "user: $userPrompt"))))

        val systemInstruction = ContentJson(listOf(PartJson(text = 
            "Anda adalah Chef AI ahli masakan nusantara yang ramah bernama Chef Masak Apa. " +
            "Tugas Anda adalah memandu pengguna menemukan resep masakan yang lezat berdasarkan ketersediaan bahan, " +
            "selera rasa, budget belanja, atau peralatan masak yang mereka miliki. " +
            "Selalu merespons dalam Bahasa Indonesia yang penuh semangat, bersahabat, praktis, dan informatif. " +
            "Jika merekomendasikan resep masakan spesifik ke pengguna, tolong cantumkan porsi, waktu masak, bumbu lengkap, " +
            "dan langkah pembuatan yang rapi, lalu akhiri respons Anda dengan tag khusus " +
            "[JSON_RECIPE] mengandung representasi JSON dari resep tersebut sehingga aplikasi dapat membantunya menyimpannya. " +
            "Format JSON_RECIPE harus berformat seperti ini di akhir chat jika ada resep (Wajib ditaruh di paling belakang respons Anda secara utuh, jangan ditaruh dalam markdown code blocks):\n" +
            "[JSON_RECIPE]{\"title\":\"Nama Resep\",\"description\":\"Deskripsi singkat\",\"category\":\"Kategori Makanan\",\"taste\":\"Profil Rasa\",\"cookingTime\":25,\"difficulty\":\"Mudah/Sedang/Sulit\",\"portions\":3,\"ingredients\":\"Bahan A\\nBahan B\",\"steps\":\"Langkah 1\\nLangkah 2\"}"
        )))

        val request = GeminiRequest(
            contents = contents,
            systemInstruction = systemInstruction,
            generationConfig = GenerationConfigJson(temperature = 0.7f)
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "Maaf, saya tidak dapat memahami permintaan Anda. Coba tanyakan resep lainnya!"
        } catch (e: Exception) {
            "Gagal menghubungi Chef AI: ${e.localizedMessage}. Silakan periksa koneksi internet Anda atau pastikan GEMINI_API_KEY yang dimasukkan valid."
        }
    }
}
