package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_save")
data class GameSave(
    @PrimaryKey val id: Int = 1,
    val money: Int = 100,
    val playerSpeedLevel: Int = 1,
    val bagCapacityLevel: Int = 1,
    val stockersCount: Int = 0,
    val stockerSpeedLevel: Int = 1,
    
    // Unlock flags
    val unlockedTomatoShelf: Boolean = true,
    val unlockedEggShelf: Boolean = false,
    val unlockedMilkShelf: Boolean = false,
    val unlockedBreadShelf: Boolean = false,
    val unlockedTomatoGarden: Boolean = true,
    val unlockedChickenCoop: Boolean = false,
    val unlockedCowBarn: Boolean = false,
    val unlockedBakery: Boolean = false,
    
    // Cheats / "All Privileges" (Всемогутність)
    val cheatInfiniteCash: Boolean = false,
    val cheatGodSpeed: Boolean = false,
    val cheatInfiniteCapacity: Boolean = false,
    val cheatInstantProduction: Boolean = false,
    val cheatAutoCheckout: Boolean = false
)
