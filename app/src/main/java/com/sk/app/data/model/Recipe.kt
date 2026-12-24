package com.sk.app.data.model

data class Recipe(
    val id: Int,
    val title: String,
    val ingredients: List<String>,
    val instructions: String
)
