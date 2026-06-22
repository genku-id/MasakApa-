package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MatchedRecipe(
    val recipe: RecipeEntity,
    val matchPercentage: Int, // e.g. 90%
    val missingIngredients: List<String>
)

class RecipeRepository(private val recipeDao: RecipeDao) {

    val allRecipes: Flow<List<RecipeEntity>> = recipeDao.getAllRecipes()
    val favoriteRecipes: Flow<List<RecipeEntity>> = recipeDao.getFavoriteRecipes()

    fun getRecipeById(id: Int): Flow<RecipeEntity?> = recipeDao.getRecipeById(id)

    fun getUserProfile(): Flow<UserEntity?> = recipeDao.getUserById("currentUser")

    fun getFridgeIngredients(): Flow<List<FridgeIngredientEntity>> = recipeDao.getFridgeIngredients()

    suspend fun insertRecipe(recipe: RecipeEntity) {
        recipeDao.insertRecipe(recipe)
    }

    suspend fun updateRecipe(recipe: RecipeEntity) {
        recipeDao.updateRecipe(recipe)
    }

    suspend fun deleteRecipe(recipe: RecipeEntity) {
        recipeDao.deleteRecipe(recipe)
    }

    suspend fun toggleFavorite(id: Int) {
        val current = recipeDao.getRecipeById(id).first()
        if (current != null) {
            recipeDao.updateRecipe(current.copy(isFavorite = !current.isFavorite))
        }
    }

    suspend fun saveUserProfile(name: String, email: String, profilePic: String) {
        val dateString = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        recipeDao.insertUser(UserEntity("currentUser", name, email, profilePic, dateString))
    }

    suspend fun addFridgeIngredient(name: String) {
        if (name.trim().isNotEmpty()) {
            recipeDao.insertFridgeIngredient(FridgeIngredientEntity(name = name.trim().lowercase(Locale.getDefault())))
        }
    }

    suspend fun deleteFridgeIngredient(id: Int) {
        recipeDao.deleteFridgeIngredient(id)
    }

    suspend fun deleteFridgeIngredientByName(name: String) {
        recipeDao.deleteFridgeIngredientByName(name.trim().lowercase(Locale.getDefault()))
    }

    suspend fun clearFridge() {
        recipeDao.clearFridge()
    }

    /**
     * Seed initial curated Indonesian recipes if none exist.
     */
    suspend fun seedRecipesIfEmpty() {
        val list = recipeDao.getAllRecipes().first()
        if (list.isEmpty()) {
            val presets = listOf(
                RecipeEntity(
                    title = "Nasi Goreng Kampung",
                    description = "Menu sarapan andalan keluarga yang simpel, wangi, gurih, dan lezat dengan bumbu minimalis khas nusantara.",
                    imageUrl = "https://images.unsplash.com/photo-1512058564366-18510be2db19?q=80&w=600&auto=format&fit=crop",
                    category = "Nasi",
                    taste = "Pedas, Gurih",
                    cookingTime = 15,
                    difficulty = "Mudah",
                    portions = 2,
                    ingredients = "Nasi dingin\nTelur\nCabai rawit\nBawang merah\nBawang putih\nKecap manis\nGaram\nMinyak goreng",
                    steps = "Haluskan bawang merah, bawang putih, dan cabai rawit.\nPanaskan minyak, tumis bumbu halus hingga harum.\nMasukkan telur ke wajan, kemudian buatlah orak-arik.\nMasukkan nasi dingin, aduk rata dengan bumbu tumisan.\nTambahkan kecap manis dan garam secukupnya. Masak hingga bumbu meresap sempurna.\nAngkat dan sajikan selagi hangat.",
                    isCustom = false
                ),
                RecipeEntity(
                    title = "Soto Ayam",
                    description = "Kuah soto bumbu kuning yang gurih kaya rempah dipadu suwiran daging ayam empuk, soun, kol, dan siraman jeruk nipis segar.",
                    imageUrl = "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?q=80&w=600&auto=format&fit=crop",
                    category = "Kuah",
                    taste = "Gurih, Segar, Hangat",
                    cookingTime = 45,
                    difficulty = "Sedang",
                    portions = 4,
                    ingredients = "Daging ayam\nAir\nBawang merah\nBawang putih\nSerai\nDaun jeruk\nKunyit\nJahe\nKecap\nGaram",
                    steps = "Rebus daging ayam dengan air hingga empuk. Angkat ayam lalu saring air kaldunya.\nHaluskan bawang merah, bawang putih, kunyit, jahe, dan merica.\nTumis bumbu halus tersebut bersama serai dan daun jeruk hingga harum.\nMasukkan tumisan bumbu halus ke dalam air kaldu ayam. Didihkan kembali.\nSuwir-suwir ayam yang telah direbus sebelumnya.\nTata suwiran ayam di mangkuk, siram dengan kuah soto hangat. Tambahkan seledri.",
                    isCustom = false
                ),
                RecipeEntity(
                    title = "Tempe Orek Pedas Manis",
                    description = "Lauk ekonomis andalan anak kos. Tempe potong dadu digoreng setengah kering, lalu dimasak dalam karamel kecap asin manis pedas yang legit.",
                    imageUrl = "https://images.unsplash.com/photo-1584269600464-37b1b58a9fe7?q=80&w=600&auto=format&fit=crop",
                    category = "Kering",
                    taste = "Pedas, Manis, Gurih",
                    cookingTime = 20,
                    difficulty = "Mudah",
                    portions = 4,
                    ingredients = "Tempe\nCabai merah\nCabai rawit\nBawang merah\nBawang putih\nDaun salam\nKecap manis\nGaram\nMinyak goreng",
                    steps = "Potong tempe berbentuk dadu kecil, goreng hingga setengah kering lalu tiriskan.\nTumis irisan bawang merah, bawang putih, cabai merah, cabai rawit, dan daun salam hingga harum.\nMasukkan sedikit air, kecap manis, garam, dan gula secukupnya. Masak hingga berserabut/kental.\nMasukkan tempe goreng, kecilkan api, aduk cepat hingga bumbu meresap kering.",
                    isCustom = false
                ),
                RecipeEntity(
                    title = "Telur Balado",
                    description = "Telur rebus goreng dibalut dengan sambal ulek tomat merah pedas gurih yang melimpah bumbu merah merona merangsang selera makan.",
                    imageUrl = "https://images.unsplash.com/photo-1606787366850-de6330128bfc?q=80&w=600&auto=format&fit=crop",
                    category = "Telur",
                    taste = "Pedas, Gurih",
                    cookingTime = 25,
                    difficulty = "Mudah",
                    portions = 3,
                    ingredients = "Telur\nCabai merah\nBawang merah\nBawang putih\nTomat\nDaun jeruk\nGaram\nMinyak goreng",
                    steps = "Rebus telur ayam hingga matang, kupas kulitnya, lalu goreng sebentar hingga berkulit.\nHaluskan cabai merah keriting, bawang merah, bawang putih, dan tomat merah.\nTumis bumbu halus bersama daun jeruk sampai wangi dan matang berminyak.\nTambahkan garam, gula pasir, dan sedikit air bersih. Didihkan.\nMasukkan telur goreng, aduk perlahan sampai seluruh bumbu menyelimuti telur.",
                    isCustom = false
                ),
                RecipeEntity(
                    title = "Sayur Sop Ayam",
                    description = "Rebusan sup sayur wortel, kentang, dan kol berkuah bening kaldu ayam yang sejuk segar, sangat baik bagi kesehatan tubuh.",
                    imageUrl = "https://images.unsplash.com/photo-1620921556328-1a9300dce76d?q=80&w=600&auto=format&fit=crop",
                    category = "Kuah",
                    taste = "Gurih, Segar, Hangat",
                    cookingTime = 30,
                    difficulty = "Mudah",
                    portions = 3,
                    ingredients = "Daging ayam\nWortel\nKentang\nKol\nDaun bawang\nBawang putih\nGaram\nAir",
                    steps = "Rebus ayam dalam air mendidih untuk kaldu. Buang busa sisa kotoran.\nIris bawang putih dan tumis sebentar, lalu cemplungkan ke dalam rebusan ayam.\nMasukkan potongan wortel dan kentang terlebih dahulu karena teksturnya keras. Rebus hingga setengah empuk.\nTambahkan daun kol, daun bawang, garam, dan merica. Masak sebentar hingga matang lalu matikan api.\nSajikan hangat dengan taburan bawang merah goreng.",
                    isCustom = false
                ),
                RecipeEntity(
                    title = "Rendang Sapi",
                    description = "Karya agung kuliner Minang. Daging sapi yang dimasak berjam-jam dalam bumbu rempah kelapa hingga mengering hitam pekat, super legit.",
                    imageUrl = "https://images.unsplash.com/photo-1615485290382-441e4d049cb5?q=80&w=600&auto=format&fit=crop",
                    category = "Daging",
                    taste = "Pedas, Gurih",
                    cookingTime = 120,
                    difficulty = "Sulit",
                    portions = 6,
                    ingredients = "Daging sapi\nSantan kental\nBawang merah\nBawang putih\nCabai merah\nKetumbar\nGaram",
                    steps = "Potong daging sapi searah dengan serat daging agar tidak mudah hancur.\nHaluskan bawang merah, bawang putih, cabai merah, dan bumbu rempah ketumbar.\nMasak santan bersama bumbu halus sambil terus diaduk hingga santan menyusut mengeluarkan minyak alami kelapa.\nMasukkan potongan daging sapi, lalu kecilkan api kompor.\nMasak terus bumbu kelapa tersebut selama berjam-jam hingga kuah menjadi asat, berminyak kering, dan berwarna cokelat kehitaman.",
                    isCustom = false
                )
            )
            presets.forEach { recipeDao.insertRecipe(it) }
        }

        val currentUser = recipeDao.getUserById("currentUser").first()
        if (currentUser == null) {
            val dateString = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            recipeDao.insertUser(
                UserEntity(
                    userId = "currentUser",
                    name = "Bagus Faizal",
                    email = "bfaizal081@gmail.com",
                    profilePic = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?q=80&w=300&auto=format&fit=facearea&facepad=2",
                    dateRegistered = dateString
                )
            )
        }
    }

    /**
     * Logic for Isi Kulkasku matching percentage and missing ingredients
     */
    fun calculateFridgeMatches(recipes: List<RecipeEntity>, myIngredients: List<String>): List<MatchedRecipe> {
        if (myIngredients.isEmpty()) {
            return recipes.map { MatchedRecipe(it, 0, getIngredientsList(it.ingredients)) }
        }

        val mySet = myIngredients.map { it.trim().lowercase(Locale.getDefault()) }.toSet()

        return recipes.map { recipe ->
            val recipeIngredients = getIngredientsList(recipe.ingredients)
                .map { it.trim().lowercase(Locale.getDefault()) }
            
            if (recipeIngredients.isEmpty()) {
                MatchedRecipe(recipe, 100, emptyList())
            } else {
                // Find matched ones
                val matchedCount = recipeIngredients.count { ingredient ->
                    mySet.any { available -> ingredient.contains(available) || available.contains(ingredient) }
                }
                
                val missing = getIngredientsList(recipe.ingredients).filter { ingredient ->
                    val ingLower = ingredient.trim().lowercase(Locale.getDefault())
                    !mySet.any { available -> ingLower.contains(available) || available.contains(ingLower) }
                }

                val percentage = ((matchedCount.toFloat() / recipeIngredients.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
                MatchedRecipe(recipe, percentage, missing)
            }
        }.sortedByDescending { it.matchPercentage }
    }

    fun getIngredientsList(ingredientsString: String): List<String> {
        return ingredientsString.split("\n").filter { it.trim().isNotEmpty() }
    }
}
