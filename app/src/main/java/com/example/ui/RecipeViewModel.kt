package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

class RecipeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = RecipeRepository(db.recipeDao())
    private val geminiRepository = GeminiRepository()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // Database Flows
    val allRecipes: StateFlow<List<RecipeEntity>> = repository.allRecipes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteRecipes: StateFlow<List<RecipeEntity>> = repository.favoriteRecipes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserEntity?> = repository.getUserProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val fridgeIngredients: StateFlow<List<FridgeIngredientEntity>> = repository.getFridgeIngredients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search query state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // Filters and Categories for cari resep
    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory = _selectedCategory.asStateFlow()

    val filteredRecipes: StateFlow<List<RecipeEntity>> = combine(
        allRecipes,
        _searchQuery,
        _selectedCategory
    ) { recipes, query, category ->
        recipes.filter { recipe ->
            val matchesQuery = recipe.title.lowercase(Locale.getDefault()).contains(query.lowercase(Locale.getDefault())) ||
                    recipe.ingredients.lowercase(Locale.getDefault()).contains(query.lowercase(Locale.getDefault()))
            
            val matchesCategory = category == "Semua" || recipe.category.equals(category, ignoreCase = true)
            
            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // "Lagi Pengen Apa?" Taste Preference State
    private val _selectedTaste = MutableStateFlow<String?>(null)
    val selectedTaste = _selectedTaste.asStateFlow()

    val tasteFilteredRecipes: StateFlow<List<RecipeEntity>> = combine(
        allRecipes,
        _selectedTaste
    ) { recipes, taste ->
        if (taste == null) recipes else {
            recipes.filter { recipe ->
                recipe.taste.lowercase(Locale.getDefault()).contains(taste.lowercase(Locale.getDefault()))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // "Isi Kulkasku" Matches Flow
    val fridgeMatchedRecipes: StateFlow<List<MatchedRecipe>> = combine(
        allRecipes,
        fridgeIngredients
    ) { recipes, items ->
        val ingredientNames = items.map { it.name }
        repository.calculateFridgeMatches(recipes, ingredientNames)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    // --- AI Chef Conversation State ---
    private val _chatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(emptyList()) // Pair(Text, isUser)
    val chatMessages = _chatMessages.asStateFlow()

    private val _aiChefIsTyping = MutableStateFlow(false)
    val aiChefIsTyping = _aiChefIsTyping.asStateFlow()

    // Holds any parsed parsable recipe suggested by AI in the current turn
    private val _extractedRecipeFromAi = MutableStateFlow<RecipeEntity?>(null)
    val extractedRecipeFromAi = _extractedRecipeFromAi.asStateFlow()


    init {
        // Run database seeding on startup to ensure high quality Indonesian recipes exist
        viewModelScope.launch {
            repository.seedRecipesIfEmpty()
        }
    }

    // Search functions
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    // Toggle Favorite
    fun getRecipeById(id: Int): Flow<RecipeEntity?> {
        return repository.getRecipeById(id)
    }

    fun toggleFavorite(id: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(id)
        }
    }

    // Delete Recipe
    fun deleteRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            repository.deleteRecipe(recipe)
        }
    }

    // Taste filter toggle
    fun selectTastePreference(taste: String?) {
        _selectedTaste.value = taste
    }

    // Fridge Ingredient functions
    fun addFridgeIngredient(name: String) {
        viewModelScope.launch {
            repository.addFridgeIngredient(name)
        }
    }

    fun removeFridgeIngredient(id: Int) {
        viewModelScope.launch {
            repository.deleteFridgeIngredient(id)
        }
    }

    fun removeFridgeIngredientByName(name: String) {
        viewModelScope.launch {
            repository.deleteFridgeIngredientByName(name)
        }
    }

    fun clearFridge() {
        viewModelScope.launch {
            repository.clearFridge()
        }
    }

    // User Profile Action
    fun updateProfile(name: String, email: String, profilePic: String) {
        viewModelScope.launch {
            repository.saveUserProfile(name, email, profilePic)
        }
    }


    // AI Chef messaging action
    fun sendChefMessage(text: String) {
        if (text.trim().isEmpty()) return
        val currentHistory = _chatMessages.value.toMutableList()
        currentHistory.add(Pair(text, true)) // Add user message
        _chatMessages.value = currentHistory
        _aiChefIsTyping.value = true
        _extractedRecipeFromAi.value = null // Clear previous recommendation card

        viewModelScope.launch {
            // Drop custom JSON payloads from chat history so we don't pollute subsequent turns context
            val cleanHistoryForModel = currentHistory.map { (msgText, isUser) ->
                val cleanedMsg = if (!isUser && msgText.contains("[JSON_RECIPE]")) {
                    msgText.substringBefore("[JSON_RECIPE]")
                } else {
                    msgText
                }
                Pair(cleanedMsg, isUser)
            }

            val response = geminiRepository.generateRecipeChat(
                chatHistory = cleanHistoryForModel.dropLast(1),
                userPrompt = text
            )

            _aiChefIsTyping.value = false

            // Check if response contains a JSON recipe
            if (response.contains("[JSON_RECIPE]")) {
                val rawResponseClean = response.substringBefore("[JSON_RECIPE]").trim()
                val jsonBlock = response.substringAfter("[JSON_RECIPE]").trim()

                // Display the textual part to the user
                val historyWithAi = _chatMessages.value.toMutableList()
                historyWithAi.add(Pair(rawResponseClean, false))
                _chatMessages.value = historyWithAi

                // Parse the JSON block and cache it as a parseable recipe card
                try {
                    val adapter = moshi.adapter(RecipeEntity::class.java)
                    val parsed = adapter.fromJson(jsonBlock)
                    if (parsed != null) {
                        _extractedRecipeFromAi.value = parsed.copy(isCustom = true)
                    }
                } catch (e: Exception) {
                    // Let's log if there was an error parsing
                }
            } else {
                val historyWithAi = _chatMessages.value.toMutableList()
                historyWithAi.add(Pair(response, false))
                _chatMessages.value = historyWithAi
            }
        }
    }

    fun saveExtractedRecipe() {
        val recipe = _extractedRecipeFromAi.value ?: return
        viewModelScope.launch {
            repository.insertRecipe(recipe)
            _extractedRecipeFromAi.value = null // clear from overlay cards
            
            // Add a confirmation feedback message into chat logs
            val current = _chatMessages.value.toMutableList()
            current.add(Pair("Resep \"${recipe.title}\" berhasil disimpan ke Buku Resep Anda! 🎉 Anda dapat mengetuknya di menu utama atau Favorit untuk membacanya kapan saja.", false))
            _chatMessages.value = current
        }
    }

    fun insertCustomRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            repository.insertRecipe(recipe)
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
        _extractedRecipeFromAi.value = null
    }

    // Factory Class
    companion object {
        class Factory(private val application: Application) : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(RecipeViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return RecipeViewModel(application) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
    }
}
