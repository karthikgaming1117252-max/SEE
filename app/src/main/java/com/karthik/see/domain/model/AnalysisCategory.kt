package com.karthik.see.domain.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.ui.graphics.vector.ImageVector
import com.karthik.see.R

enum class AnalysisCategory(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector
) {
    EVERYDAY(
        id = "everyday",
        titleRes = R.string.cat_everyday,
        descriptionRes = R.string.cat_everyday_desc,
        icon = Icons.Outlined.Category
    ),
    TECHNOLOGY(
        id = "technology",
        titleRes = R.string.cat_tech,
        descriptionRes = R.string.cat_tech_desc,
        icon = Icons.Outlined.Memory
    ),
    NATURE(
        id = "nature",
        titleRes = R.string.cat_nature,
        descriptionRes = R.string.cat_nature_desc,
        icon = Icons.Outlined.Park
    ),
    ANIMALS(
        id = "animals",
        titleRes = R.string.cat_animals,
        descriptionRes = R.string.cat_animals_desc,
        icon = Icons.Outlined.Pets
    ),
    TEXT_DOCUMENTS(
        id = "text_documents",
        titleRes = R.string.cat_text,
        descriptionRes = R.string.cat_text_desc,
        icon = Icons.Outlined.DocumentScanner
    ),
    FOOD(
        id = "food",
        titleRes = R.string.cat_food,
        descriptionRes = R.string.cat_food_desc,
        icon = Icons.Outlined.Restaurant
    ),
    VEHICLES(
        id = "vehicles",
        titleRes = R.string.cat_vehicles,
        descriptionRes = R.string.cat_vehicles_desc,
        icon = Icons.Outlined.DirectionsCar
    ),
    ARCHITECTURE(
        id = "architecture",
        titleRes = R.string.cat_architecture,
        descriptionRes = R.string.cat_architecture_desc,
        icon = Icons.Outlined.Architecture
    ),
    ART_DESIGN(
        id = "art_design",
        titleRes = R.string.cat_art,
        descriptionRes = R.string.cat_art_desc,
        icon = Icons.Outlined.Palette
    ),
    EDUCATION(
        id = "education",
        titleRes = R.string.cat_education,
        descriptionRes = R.string.cat_education_desc,
        icon = Icons.Outlined.School
    );

    companion object {
        fun fromId(id: String?): AnalysisCategory =
            entries.find { it.id == id } ?: EVERYDAY
    }
}
