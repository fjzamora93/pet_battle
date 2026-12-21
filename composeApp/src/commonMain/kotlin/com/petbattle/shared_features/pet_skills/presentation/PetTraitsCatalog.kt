package com.petbattle.shared_features.pet_skills.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.petbattle.shared_features.pet_skills.domain.PetElement

/** Datos de presentación de los rasgos. Fuera del dominio, como el catálogo de especies. */
val PetElement.label get() = when (this) {
    PetElement.fire -> "Fuego"
    PetElement.air -> "Aire"
    PetElement.electric -> "Electricidad"
    PetElement.water -> "Agua"
    PetElement.earth -> "Tierra"
    PetElement.blood -> "Sangre"
    PetElement.darkness -> "Oscuridad"
    PetElement.light -> "Luz"
}

val PetElement.icon: ImageVector get() = when (this) {
    PetElement.fire -> Icons.Filled.LocalFireDepartment
    PetElement.air -> Icons.Filled.Air
    PetElement.electric -> Icons.Filled.Bolt
    PetElement.water -> Icons.Filled.WaterDrop
    PetElement.earth -> Icons.Filled.Terrain
    PetElement.blood -> Icons.Filled.Bloodtype
    PetElement.darkness -> Icons.Filled.DarkMode
    PetElement.light -> Icons.Filled.LightMode
}

val PetElement.color get() = when (this) {
    PetElement.fire -> Color(0xFFE65100)
    PetElement.air -> Color(0xFF0288D1)
    PetElement.electric -> Color(0xFFFBC02D)
    PetElement.water -> Color(0xFF1565C0)
    PetElement.earth -> Color(0xFF6D4C41)
    PetElement.blood -> Color(0xFFB71C1C)
    PetElement.darkness -> Color(0xFF4A148C)
    PetElement.light -> Color(0xFFF9A825)
}

