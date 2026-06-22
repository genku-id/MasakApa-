package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.RecipeViewModel

data class TasteOption(
    val name: String,
    val emoji: String,
    val description: String,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LagiPengenApaScreen(
    viewModel: RecipeViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onNavigateToDetails: (Int) -> Unit
) {
    val selectedTaste by viewModel.selectedTaste.collectAsStateWithLifecycle()
    val recipes by viewModel.tasteFilteredRecipes.collectAsStateWithLifecycle()

    val tasteOptions = listOf(
        TasteOption("Pedas", "🌶️", "Aroma menyengat pembakar nafsu makan", Color(0xFFE53935)),
        TasteOption("Gurih", "🧂", "Kelezatan umami khas kuah kaldu", Color(0xFFF57C00)),
        TasteOption("Manis", "🍯", "Sajian legit manis kecap karamel", Color(0xFFFFB300)),
        TasteOption("Asam", "🍋", "Kecut segar penambah kesegaran mulut", Color(0xFFD4E157)),
        TasteOption("Kuah", "🍲", "Hangat bening melimpah kaldu sedap", Color(0xFF29B6F6)),
        TasteOption("Kering", "🍳", "Garing renyah minim kuah bumbu kental", Color(0xFF78909C)),
        TasteOption("Hangat", "🍲", "Sop & soto hangat penenang jiwa raga", Color(0xFF8D6E63)),
        TasteOption("Segar", "🍊", "Segar alami jeruk nipis kuah kuning", Color(0xFF66BB6A))
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lagi Pengen Apa?", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier.testTag("taste_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            
            // Subtitle instructions
            Text(
                text = "Pilih Profil Rasa Favorit Anda:",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp)
            )
            Text(
                text = "Sesuaikan masakan hari ini gantung selera lidah Anda.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            )

            // Horizontal flowing grid of taste choices
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(horizontal = 20.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tasteOptions) { option ->
                        val isSelected = selectedTaste == option.name
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clickable {
                                    if (isSelected) {
                                        viewModel.selectTastePreference(null) // deselect
                                    } else {
                                        viewModel.selectTastePreference(option.name)
                                    }
                                },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) option.color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                            ),
                            border = CardDefaults.outlinedCardBorder(isSelected)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = option.emoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = option.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) option.color else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Showing filtered items
            val activeTasteName = selectedTaste ?: "Semua"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rekomendasi Rasa: $activeTasteName",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (selectedTaste != null) {
                    Text(
                        text = "Reset Filter",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { viewModel.selectTastePreference(null) }
                    )
                }
            }

            // Results List
            if (recipes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada resep dengan rasa ini.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(recipes, key = { it.id }) { recipe ->
                        SearchRecipeItem(
                            recipe = recipe,
                            onClick = { onNavigateToDetails(recipe.id) }
                        )
                    }
                }
            }
        }
    }
}
