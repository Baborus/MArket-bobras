package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.GameSave
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.sqrt

enum class ItemType {
    TOMATO, EGG, MILK, BREAD
}

enum class CustomerBehaviorState {
    ENTERING, GOING_TO_SHELF, BROWSING, GOING_TO_REGISTER, WAITING_FOR_CHECKOUT, LEAVING
}

enum class StockerBehaviorState {
    IDLE, GOING_TO_SOURCE, GATHERING, GOING_TO_SHELF, DEPOSITING
}

enum class ThiefBehaviorState {
    ENTERING, GOING_TO_STEAL, STEALING, ESCAPING
}

data class ThiefState(
    val id: Int,
    var x: Float,
    var y: Float,
    var state: ThiefBehaviorState = ThiefBehaviorState.ENTERING,
    var targetShelfType: ItemType,
    var targetShelfX: Float,
    var targetShelfY: Float,
    var stealProgress: Float = 0f,
    val escapeSpeed: Float = 5.5f
)

data class CropSourceState(
    val type: ItemType,
    val x: Float,
    val y: Float,
    val itemPositions: List<Pair<Float, Float>>, // static spawn point offsets for rendering
    var availableCount: Int = 0,
    var progress: Float = 0f,
    val maxCount: Int = 10
)

data class ShelfState(
    val type: ItemType,
    val x: Float,
    val y: Float,
    var itemCount: Int = 0,
    val maxCount: Int = 12
)

data class CustomerState(
    val id: Int,
    var x: Float,
    var y: Float,
    var state: CustomerBehaviorState,
    val wantsType: ItemType,
    var targetShelfX: Float,
    var targetShelfY: Float,
    var browseProgress: Float = 0f,
    var angryTimer: Float = 0f,
    val wantsCount: Int,
    val heldItems: MutableList<ItemType> = mutableListOf(),
    var queueIndex: Int = -1,
    val avatarColorIndex: Int = (0..5).random()
)

data class StockerState(
    val id: Int,
    var x: Float,
    var y: Float,
    var state: StockerBehaviorState = StockerBehaviorState.IDLE,
    val inventory: MutableList<ItemType> = mutableListOf(),
    var targetX: Float = 500f,
    var targetY: Float = 500f,
    var targetShelfType: ItemType? = null,
    var gatherTimer: Float = 0f,
    var depositTimer: Float = 0f
)

data class FloatingText(
    val id: Int,
    val text: String,
    val x: Float,
    var y: Float,
    val colorHex: String,
    var alpha: Float = 1f,
    var age: Float = 0f
)

data class CashPile(
    val id: Int,
    val x: Float,
    val y: Float,
    val amount: Int
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GameRepository
    
    // UI state flows
    private val _gameSave = MutableStateFlow(GameSave())
    val gameSave: StateFlow<GameSave> = _gameSave.asStateFlow()

    // Real-time game positions and dynamic entities (not persisted in DB but updated in real-time)
    var playerX by mutableStateOf(500f)
    var playerY by mutableStateOf(650f)
    val playerInventory = mutableStateListOf<ItemType>()
    
    val customers = mutableStateListOf<CustomerState>()
    val stockers = mutableStateListOf<StockerState>()
    val cashPiles = mutableStateListOf<CashPile>()
    val floatingTexts = mutableStateListOf<FloatingText>()
    var activeThief by mutableStateOf<ThiefState?>(null)

    // Game static structures (reinitialized when save changes)
    var tomatoGarden by mutableStateOf(CropSourceState(ItemType.TOMATO, 220f, 200f, generateItemGrid(220f, 200f), availableCount = 3))
    var chickenCoop by mutableStateOf(CropSourceState(ItemType.EGG, 420f, 200f, generateItemGrid(420f, 200f)))
    var cowBarn by mutableStateOf(CropSourceState(ItemType.MILK, 620f, 200f, generateItemGrid(620f, 200f)))
    var bakeryOven by mutableStateOf(CropSourceState(ItemType.BREAD, 820f, 200f, generateItemGrid(820f, 200f)))

    var tomatoShelf by mutableStateOf(ShelfState(ItemType.TOMATO, 220f, 480f, itemCount = 4))
    var eggShelf by mutableStateOf(ShelfState(ItemType.EGG, 420f, 480f))
    var milkShelf by mutableStateOf(ShelfState(ItemType.MILK, 620f, 480f))
    var breadShelf by mutableStateOf(ShelfState(ItemType.BREAD, 820f, 480f))

    private var customerIdCounter = 0
    private var textIdCounter = 0
    private var cashIdCounter = 0
    private var thiefIdCounter = 0
    private var gameLoopJob: Job? = null
    private var autoSaveCounter = 0

    init {
        val database = AppDatabase.getDatabase(application)
        repository = GameRepository(database.gameSaveDao())

        // Load Game Save state from Room
        viewModelScope.launch {
            repository.gameSave.collectLatest { save ->
                if (save != null) {
                    _gameSave.value = save
                    syncStaticElements(save)
                } else {
                    // Pre-create the initial game save
                    val initialSave = GameSave()
                    repository.saveGame(initialSave)
                    _gameSave.value = initialSave
                }
            }
        }

        // Start game loop (approx 30 FPS / 33ms interval)
        startGameLoop()
    }

    private fun syncStaticElements(save: GameSave) {
        // Synchronize shelf contents if we just loaded them
        tomatoShelf = tomatoShelf.copy(maxCount = 10 + save.bagCapacityLevel * 5)
        eggShelf = eggShelf.copy(maxCount = 10 + save.bagCapacityLevel * 5)
        milkShelf = milkShelf.copy(maxCount = 10 + save.bagCapacityLevel * 5)
        breadShelf = breadShelf.copy(maxCount = 10 + save.bagCapacityLevel * 5)

        // Spawn stockers to match the saved count
        while (stockers.size < save.stockersCount) {
            val nextId = stockers.size + 1
            stockers.add(StockerState(nextId, 500f + (nextId * 20), 500f))
        }
        while (stockers.size > save.stockersCount) {
            stockers.removeLast()
        }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (true) {
                delay(33) // ~30 FPS
                updateGameTick()
            }
        }
    }

    // High performance game tick logic
    private fun updateGameTick() {
        val save = _gameSave.value

        // 1. Update Crop Production Progress
        updateCropsProduction(save)

        // 2. Player auto-interact with nearby zones (harvest, stocking, checkout)
        handlePlayerCollisions(save)

        // 3. Move and update Stockers (Assistants)
        updateStockersLogic(save)

        // 4. Update Customers (Spawn, Move, Shop, Pay, Leave)
        updateCustomersLogic(save)

        // 5. Update Cash piles collection (Player stands near)
        updateCashPilesCollection(save)

        // 6. Update Floating Texts (Fly up and fade out)
        updateFloatingTexts()

        // 6b. Update Thief (Shoplifter) loop
        updateThiefLogic(save)

        // 7. Auto-save progress occasionally (every ~5 seconds = 150 frames)
        autoSaveCounter++
        if (autoSaveCounter >= 150) {
            autoSaveCounter = 0
            saveProgressToDb()
        }
    }

    private fun updateCropsProduction(save: GameSave) {
        val isInstant = save.cheatInstantProduction
        val speedMultiplier = if (isInstant) 10f else 1f

        // Tomato Garden (always active)
        if (tomatoGarden.availableCount < tomatoGarden.maxCount) {
            tomatoGarden.progress += 0.005f * speedMultiplier
            if (tomatoGarden.progress >= 1f) {
                tomatoGarden.availableCount++
                tomatoGarden.progress = 0f
            }
        }

        // Egg Chicken Coop
        if (save.unlockedChickenCoop && chickenCoop.availableCount < chickenCoop.maxCount) {
            chickenCoop.progress += 0.004f * speedMultiplier
            if (chickenCoop.progress >= 1f) {
                chickenCoop.availableCount++
                chickenCoop.progress = 0f
            }
        }

        // Milk Barn
        if (save.unlockedCowBarn && cowBarn.availableCount < cowBarn.maxCount) {
            cowBarn.progress += 0.003f * speedMultiplier
            if (cowBarn.progress >= 1f) {
                cowBarn.availableCount++
                cowBarn.progress = 0f
            }
        }

        // Bakery Oven
        if (save.unlockedBakery && bakeryOven.availableCount < bakeryOven.maxCount) {
            bakeryOven.progress += 0.0025f * speedMultiplier
            if (bakeryOven.progress >= 1f) {
                bakeryOven.availableCount++
                bakeryOven.progress = 0f
            }
        }
    }

    private fun handlePlayerCollisions(save: GameSave) {
        val playerSpeed = getPlayerSpeed(save)
        val maxCap = getPlayerCapacity(save)

        // Player Harvesting Crops
        // Tomato Garden
        if (distanceTo(playerX, playerY, tomatoGarden.x, tomatoGarden.y) < 50f && playerInventory.size < maxCap) {
            if (tomatoGarden.availableCount > 0) {
                tomatoGarden.availableCount--
                playerInventory.add(ItemType.TOMATO)
                showFloatingText("+1 Помідор", playerX, playerY - 30f, "#4CAF50")
            }
        }
        // Chicken Coop
        if (save.unlockedChickenCoop && distanceTo(playerX, playerY, chickenCoop.x, chickenCoop.y) < 50f && playerInventory.size < maxCap) {
            if (chickenCoop.availableCount > 0) {
                chickenCoop.availableCount--
                playerInventory.add(ItemType.EGG)
                showFloatingText("+1 Яйце", playerX, playerY - 30f, "#FFEB3B")
            }
        }
        // Cow Barn
        if (save.unlockedCowBarn && distanceTo(playerX, playerY, cowBarn.x, cowBarn.y) < 50f && playerInventory.size < maxCap) {
            if (cowBarn.availableCount > 0) {
                cowBarn.availableCount--
                playerInventory.add(ItemType.MILK)
                showFloatingText("+1 Молоко", playerX, playerY - 30f, "#2196F3")
            }
        }
        // Bakery
        if (save.unlockedBakery && distanceTo(playerX, playerY, bakeryOven.x, bakeryOven.y) < 50f && playerInventory.size < maxCap) {
            if (bakeryOven.availableCount > 0) {
                bakeryOven.availableCount--
                playerInventory.add(ItemType.BREAD)
                showFloatingText("+1 Хліб", playerX, playerY - 30f, "#FF9800")
            }
        }

        // Trash Bin (At X=100, Y=800)
        if (distanceTo(playerX, playerY, 100f, 800f) < 45f && playerInventory.isNotEmpty()) {
            playerInventory.clear()
            showFloatingText("Смітник очищено", playerX, playerY - 30f, "#F44336")
        }

        // Stocking Shelves
        // Tomato Shelf
        if (save.unlockedTomatoShelf && distanceTo(playerX, playerY, tomatoShelf.x, tomatoShelf.y) < 50f) {
            if (tomatoShelf.itemCount < tomatoShelf.maxCount && playerInventory.contains(ItemType.TOMATO)) {
                playerInventory.remove(ItemType.TOMATO)
                tomatoShelf.itemCount++
                showFloatingText("Стелаж +1", tomatoShelf.x, tomatoShelf.y - 30f, "#E91E63")
            }
        }
        // Egg Shelf
        if (save.unlockedEggShelf && distanceTo(playerX, playerY, eggShelf.x, eggShelf.y) < 50f) {
            if (eggShelf.itemCount < eggShelf.maxCount && playerInventory.contains(ItemType.EGG)) {
                playerInventory.remove(ItemType.EGG)
                eggShelf.itemCount++
                showFloatingText("Стелаж +1", eggShelf.x, eggShelf.y - 30f, "#E91E63")
            }
        }
        // Milk Shelf
        if (save.unlockedMilkShelf && distanceTo(playerX, playerY, milkShelf.x, milkShelf.y) < 50f) {
            if (milkShelf.itemCount < milkShelf.maxCount && playerInventory.contains(ItemType.MILK)) {
                playerInventory.remove(ItemType.MILK)
                milkShelf.itemCount++
                showFloatingText("Стелаж +1", milkShelf.x, milkShelf.y - 30f, "#E91E63")
            }
        }
        // Bread Shelf
        if (save.unlockedBreadShelf && distanceTo(playerX, playerY, breadShelf.x, breadShelf.y) < 50f) {
            if (breadShelf.itemCount < breadShelf.maxCount && playerInventory.contains(ItemType.BREAD)) {
                playerInventory.remove(ItemType.BREAD)
                breadShelf.itemCount++
                showFloatingText("Стелаж +1", breadShelf.x, breadShelf.y - 30f, "#E91E63")
            }
        }
    }

    private fun updateStockersLogic(save: GameSave) {
        val stockerSpeed = 4f + (save.stockerSpeedLevel * 1.2f) * (if (save.cheatGodSpeed) 3f else 1f)
        val stockerCapacity = 3 + save.bagCapacityLevel

        stockers.forEach { stocker ->
            when (stocker.state) {
                StockerBehaviorState.IDLE -> {
                    // Find a shelf that is not full and needs stocking
                    val targetShelf = getNeediestShelf(save)
                    if (targetShelf != null) {
                        stocker.targetShelfType = targetShelf.type
                        stocker.state = StockerBehaviorState.GOING_TO_SOURCE
                        val source = getSourceForType(targetShelf.type)
                        stocker.targetX = source.x
                        stocker.targetY = source.y
                    }
                }
                StockerBehaviorState.GOING_TO_SOURCE -> {
                    moveStockerTowardsTarget(stocker, stockerSpeed)
                    val distance = distanceTo(stocker.x, stocker.y, stocker.targetX, stocker.targetY)
                    if (distance < 15f) {
                        stocker.state = StockerBehaviorState.GATHERING
                        stocker.gatherTimer = 0f
                    }
                }
                StockerBehaviorState.GATHERING -> {
                    stocker.gatherTimer += 0.05f
                    if (stocker.gatherTimer >= 1f || save.cheatInstantProduction) {
                        val type = stocker.targetShelfType ?: ItemType.TOMATO
                        val source = getSourceForType(type)
                        
                        // Try to take items from crop source
                        if (source.availableCount > 0 && stocker.inventory.size < stockerCapacity) {
                            decrementSourceCount(type)
                            stocker.inventory.add(type)
                            stocker.gatherTimer = 0f // reset for next item
                        }

                        // Go stock the shelf if stocker is full, or source is empty and we have at least one item
                        if (stocker.inventory.size >= stockerCapacity || (source.availableCount == 0 && stocker.inventory.isNotEmpty())) {
                            val shelf = getShelfForType(type)
                            stocker.targetX = shelf.x
                            stocker.targetY = shelf.y
                            stocker.state = StockerBehaviorState.GOING_TO_SHELF
                        } else if (source.availableCount == 0 && stocker.inventory.isEmpty()) {
                            // Source is empty and we harvested nothing, reset to idle
                            stocker.state = StockerBehaviorState.IDLE
                        }
                    }
                }
                StockerBehaviorState.GOING_TO_SHELF -> {
                    moveStockerTowardsTarget(stocker, stockerSpeed)
                    val distance = distanceTo(stocker.x, stocker.y, stocker.targetX, stocker.targetY)
                    if (distance < 15f) {
                        stocker.state = StockerBehaviorState.DEPOSITING
                        stocker.depositTimer = 0f
                    }
                }
                StockerBehaviorState.DEPOSITING -> {
                    stocker.depositTimer += 0.05f
                    if (stocker.depositTimer >= 0.8f) {
                        val type = stocker.targetShelfType ?: ItemType.TOMATO
                        val shelf = getShelfForType(type)
                        
                        if (shelf.itemCount < shelf.maxCount && stocker.inventory.contains(type)) {
                            stocker.inventory.remove(type)
                            incrementShelfCount(type)
                            showFloatingText("Помічник +1", shelf.x, shelf.y - 25f, "#E91E63")
                        }
                        
                        stocker.depositTimer = 0f

                        // If empty, return to idle
                        if (stocker.inventory.isEmpty()) {
                            stocker.state = StockerBehaviorState.IDLE
                        } else if (shelf.itemCount >= shelf.maxCount) {
                            // Shelf is full but stocker still has items, maybe trash them or go idle
                            stocker.inventory.clear() // simple discard
                            stocker.state = StockerBehaviorState.IDLE
                        }
                    }
                }
            }
        }
    }

    private fun updateCustomersLogic(save: GameSave) {
        val customerSpeed = 3.5f
        
        // Dynamic Customer Spawning
        val maxCustomers = 4 + (if (save.unlockedEggShelf) 1 else 0) + (if (save.unlockedMilkShelf) 1 else 0) + (if (save.unlockedBreadShelf) 1 else 0)
        if (customers.size < maxCustomers && (0..100).random() < 2) {
            spawnCustomer(save)
        }

        // Active Register Queue Manager
        val registerQueueSlots = listOf(
            Pair(450f, 750f),
            Pair(450f, 800f),
            Pair(450f, 850f),
            Pair(450f, 900f),
            Pair(450f, 950f)
        )

        // Process cashing out customers at register
        val queueCustomers = customers.filter { it.state == CustomerBehaviorState.WAITING_FOR_CHECKOUT }
            .sortedBy { it.queueIndex }
            
        // Stand at checkout check
        val playerAtCheckout = distanceTo(playerX, playerY, 450f, 700f) < 55f
        val canCheckout = playerAtCheckout || save.cheatAutoCheckout

        if (queueCustomers.isNotEmpty() && canCheckout) {
            val customer = queueCustomers.first()
            customer.browseProgress += 0.04f // reused as checkout progress

            if (customer.browseProgress >= 1f) {
                customer.browseProgress = 0f
                if (customer.heldItems.isNotEmpty()) {
                    val itemPaid = customer.heldItems.removeAt(0)
                    val price = getItemPrice(itemPaid)
                    
                    if (save.cheatAutoCheckout) {
                        // Direct deposit
                        addMoneyDirectly(price)
                        showFloatingText("+$price", 450f, 680f, "#4CAF50")
                    } else {
                        // Drop cash bundle on the floor
                        cashPiles.add(CashPile(cashIdCounter++, 450f + (0..30).random() - 15f, 700f + (0..20).random() - 10f, price))
                    }
                }

                // If fully checked out, they leave!
                if (customer.heldItems.isEmpty()) {
                    customer.state = CustomerBehaviorState.LEAVING
                    customer.queueIndex = -1
                    
                    // Award extra tip bonus!
                    val tip = 5 + (1..10).random()
                    if (save.cheatAutoCheckout) {
                        addMoneyDirectly(tip)
                    } else {
                        cashPiles.add(CashPile(cashIdCounter++, 450f, 700f, tip))
                    }
                    showFloatingText("Дякую! +$$tip чайові", customer.x, customer.y - 30f, "#FFEB3B")

                    // Re-index remaining queue
                    var idx = 0
                    customers.filter { it.state == CustomerBehaviorState.WAITING_FOR_CHECKOUT && it.id != customer.id }
                        .sortedBy { it.queueIndex }
                        .forEach {
                            it.queueIndex = idx++
                        }
                }
            }
        }

        // Loop through customers and move them
        val iterator = customers.iterator()
        while (iterator.hasNext()) {
            val customer = iterator.next()
            
            when (customer.state) {
                CustomerBehaviorState.ENTERING -> {
                    // Go to shopping shelf
                    customer.state = CustomerBehaviorState.GOING_TO_SHELF
                }
                CustomerBehaviorState.GOING_TO_SHELF -> {
                    moveCustomer(customer, customer.targetShelfX, customer.targetShelfY, customerSpeed)
                    if (distanceTo(customer.x, customer.y, customer.targetShelfX, customer.targetShelfY) < 15f) {
                        customer.state = CustomerBehaviorState.BROWSING
                        customer.browseProgress = 0f
                        customer.angryTimer = 0f
                    }
                }
                CustomerBehaviorState.BROWSING -> {
                    customer.browseProgress += 0.02f
                    if (customer.browseProgress >= 1.0f) {
                        customer.browseProgress = 0f
                        val shelf = getShelfForType(customer.wantsType)
                        
                        if (shelf.itemCount > 0) {
                            shelf.itemCount--
                            customer.heldItems.add(customer.wantsType)
                            customer.angryTimer = 0f
                            
                            if (customer.heldItems.size >= customer.wantsCount) {
                                // Walk to checkout queue
                                customer.state = CustomerBehaviorState.GOING_TO_REGISTER
                                val currentQueueSize = customers.count { it.state == CustomerBehaviorState.WAITING_FOR_CHECKOUT }
                                customer.queueIndex = currentQueueSize
                            }
                        } else {
                            // Shelf is empty! Customer gets angry
                            customer.angryTimer += 0.03f
                            if (customer.angryTimer >= 3f) {
                                // Angry exit!
                                customer.state = CustomerBehaviorState.LEAVING
                                showFloatingText("Немає товару! 😡", customer.x, customer.y - 35f, "#F44336")
                            }
                        }
                    }
                }
                CustomerBehaviorState.GOING_TO_REGISTER -> {
                    val slotIdx = customer.queueIndex.coerceIn(0, registerQueueSlots.size - 1)
                    val slot = registerQueueSlots[slotIdx]
                    moveCustomer(customer, slot.first, slot.second, customerSpeed)
                    if (distanceTo(customer.x, customer.y, slot.first, slot.second) < 15f) {
                        customer.state = CustomerBehaviorState.WAITING_FOR_CHECKOUT
                        customer.browseProgress = 0f
                    }
                }
                CustomerBehaviorState.WAITING_FOR_CHECKOUT -> {
                    // Keep walking to assigned slot in queue if it shifts
                    val slotIdx = customer.queueIndex.coerceIn(0, registerQueueSlots.size - 1)
                    val slot = registerQueueSlots[slotIdx]
                    moveCustomer(customer, slot.first, slot.second, customerSpeed)
                }
                CustomerBehaviorState.LEAVING -> {
                    // Exit coordinate is entrance at 500, 950
                    moveCustomer(customer, 500f, 950f, customerSpeed)
                    if (distanceTo(customer.x, customer.y, 500f, 950f) < 20f) {
                        iterator.remove() // completely leave store
                    }
                }
            }
        }
    }

    private fun spawnCustomer(save: GameSave) {
        val unlockedTypes = mutableListOf<ItemType>()
        unlockedTypes.add(ItemType.TOMATO)
        if (save.unlockedEggShelf) unlockedTypes.add(ItemType.EGG)
        if (save.unlockedMilkShelf) unlockedTypes.add(ItemType.MILK)
        if (save.unlockedBreadShelf) unlockedTypes.add(ItemType.BREAD)

        val targetType = unlockedTypes.random()
        val shelf = getShelfForType(targetType)

        customers.add(
            CustomerState(
                id = customerIdCounter++,
                x = 500f,
                y = 950f,
                state = CustomerBehaviorState.ENTERING,
                wantsType = targetType,
                targetShelfX = shelf.x + (0..30).random() - 15f,
                targetShelfY = shelf.y + 40f, // stand slightly in front of shelf
                wantsCount = (1..3).random()
            )
        )
    }

    private fun updateCashPilesCollection(save: GameSave) {
        // Collect cash on floor when player stands near
        val iterator = cashPiles.iterator()
        while (iterator.hasNext()) {
            val pile = iterator.next()
            val dist = distanceTo(playerX, playerY, pile.x, pile.y)
            if (dist < 45f) {
                val baseValue = pile.amount
                addMoneyDirectly(baseValue)
                showFloatingText("+$$baseValue", pile.x, pile.y - 20f, "#4CAF50")
                iterator.remove()
            }
        }
    }

    private fun updateFloatingTexts() {
        val iterator = floatingTexts.iterator()
        while (iterator.hasNext()) {
            val text = iterator.next()
            text.y -= 1.8f
            text.age += 0.03f
            text.alpha = (1.0f - text.age).coerceIn(0f, 1f)
            if (text.age >= 1f) {
                iterator.remove()
            }
        }
    }

    // Navigation and helpers
    private fun moveCustomer(customer: CustomerState, targetX: Float, targetY: Float, speed: Float) {
        val dx = targetX - customer.x
        val dy = targetY - customer.y
        val dist = sqrt(dx*dx + dy*dy)
        if (dist > speed) {
            customer.x += (dx / dist) * speed
            customer.y += (dy / dist) * speed
        } else {
            customer.x = targetX
            customer.y = targetY
        }
    }

    private fun moveStockerTowardsTarget(stocker: StockerState, speed: Float) {
        val dx = stocker.targetX - stocker.x
        val dy = stocker.targetY - stocker.y
        val dist = sqrt(dx*dx + dy*dy)
        if (dist > speed) {
            stocker.x += (dx / dist) * speed
            stocker.y += (dy / dist) * speed
        } else {
            stocker.x = stocker.targetX
            stocker.y = stocker.targetY
        }
    }

    // Upgrades and Normal Tycoon Logic
    fun buyUpgrade(type: String) {
        val currentSave = _gameSave.value
        if (currentSave.cheatInfiniteCash) {
            // Unlocked instantly
            applyUpgrade(type, free = true)
            return
        }

        val cost = getUpgradeCost(type, currentSave)
        if (currentSave.money >= cost) {
            _gameSave.value = currentSave.copy(money = currentSave.money - cost)
            applyUpgrade(type, free = false)
            saveProgressToDb()
            showFloatingText("Покращено! 🌟", playerX, playerY - 40f, "#FFD700")
        } else {
            showFloatingText("Недостатньо коштів!", playerX, playerY - 40f, "#F44336")
        }
    }

    private fun applyUpgrade(type: String, free: Boolean) {
        var s = _gameSave.value
        when (type) {
            "player_speed" -> s = s.copy(playerSpeedLevel = s.playerSpeedLevel + 1)
            "bag_capacity" -> s = s.copy(bagCapacityLevel = s.bagCapacityLevel + 1)
            "hire_stocker" -> s = s.copy(stockersCount = (s.stockersCount + 1).coerceAtMost(3))
            "stocker_speed" -> s = s.copy(stockerSpeedLevel = s.stockerSpeedLevel + 1)
            
            // Unlocks
            "unlock_eggs" -> s = s.copy(unlockedEggShelf = true, unlockedChickenCoop = true)
            "unlock_milk" -> s = s.copy(unlockedMilkShelf = true, unlockedCowBarn = true)
            "unlock_bread" -> s = s.copy(unlockedBreadShelf = true, unlockedBakery = true)
        }
        
        if (free) {
            _gameSave.value = s
        } else {
            _gameSave.value = s
        }
        syncStaticElements(s)
        saveProgressToDb()
    }

    fun getUpgradeCost(type: String, save: GameSave): Int {
        return when (type) {
            "player_speed" -> save.playerSpeedLevel * 150
            "bag_capacity" -> save.bagCapacityLevel * 120
            "hire_stocker" -> (save.stockersCount + 1) * 350
            "stocker_speed" -> save.stockerSpeedLevel * 180
            "unlock_eggs" -> 150
            "unlock_milk" -> 350
            "unlock_bread" -> 700
            else -> 0
        }
    }

    // Cheat / Privilege Toggles (зу сіма певелегій)
    fun togglePrivilege(privilegeType: String) {
        val s = _gameSave.value
        val updated = when (privilegeType) {
            "infinite_cash" -> {
                val enabled = !s.cheatInfiniteCash
                s.copy(
                    cheatInfiniteCash = enabled,
                    money = if (enabled) 999999 else 250
                )
            }
            "god_speed" -> s.copy(cheatGodSpeed = !s.cheatGodSpeed)
            "infinite_bag" -> {
                val enabled = !s.cheatInfiniteCapacity
                if (enabled) playerInventory.clear() // clean slate
                s.copy(cheatInfiniteCapacity = enabled)
            }
            "instant_production" -> s.copy(cheatInstantProduction = !s.cheatInstantProduction)
            "auto_checkout" -> s.copy(cheatAutoCheckout = !s.cheatAutoCheckout)
            "unlock_all" -> s.copy(
                unlockedTomatoShelf = true,
                unlockedEggShelf = true,
                unlockedMilkShelf = true,
                unlockedBreadShelf = true,
                unlockedTomatoGarden = true,
                unlockedChickenCoop = true,
                unlockedCowBarn = true,
                unlockedBakery = true,
                stockersCount = 3,
                playerSpeedLevel = 5,
                bagCapacityLevel = 5,
                stockerSpeedLevel = 5
            )
            else -> s
        }

        _gameSave.value = updated
        syncStaticElements(updated)
        saveProgressToDb()
        showFloatingText("Привілей активовано! 👑", playerX, playerY - 45f, "#00E5FF")
    }

    fun resetGame() {
        viewModelScope.launch {
            val empty = GameSave()
            repository.saveGame(empty)
            _gameSave.value = empty
            playerInventory.clear()
            customers.clear()
            stockers.clear()
            cashPiles.clear()
            floatingTexts.clear()
            tomatoGarden.availableCount = 3
            chickenCoop.availableCount = 0
            cowBarn.availableCount = 0
            bakeryOven.availableCount = 0
            tomatoShelf.itemCount = 3
            eggShelf.itemCount = 0
            milkShelf.itemCount = 0
            breadShelf.itemCount = 0
            syncStaticElements(empty)
            showFloatingText("Гру скинуто", playerX, playerY - 40f, "#FF5722")
        }
    }

    private fun addMoneyDirectly(amount: Int) {
        val s = _gameSave.value
        if (!s.cheatInfiniteCash) {
            _gameSave.value = s.copy(money = s.money + amount)
        }
    }

    private fun saveProgressToDb() {
        viewModelScope.launch {
            repository.saveGame(_gameSave.value)
        }
    }

    // Helper functions for entity math
    private fun distanceTo(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx*dx + dy*dy)
    }

    private fun generateItemGrid(centerX: Float, centerY: Float): List<Pair<Float, Float>> {
        val list = mutableListOf<Pair<Float, Float>>()
        // 10 spots for items in a grid layout around center
        for (row in 0..1) {
            for (col in 0..4) {
                list.add(Pair(centerX - 35f + (col * 18f), centerY - 30f + (row * 15f)))
            }
        }
        return list
    }

    private fun getPlayerSpeed(save: GameSave): Float {
        val baseSpeed = 6f + (save.playerSpeedLevel * 1.5f)
        return if (save.cheatGodSpeed) baseSpeed * 3f else baseSpeed
    }

    fun getPlayerCapacity(save: GameSave): Int {
        if (save.cheatInfiniteCapacity) return 99
        return 5 + (save.bagCapacityLevel * 3)
    }

    private fun getShelfForType(type: ItemType): ShelfState {
        return when (type) {
            ItemType.TOMATO -> tomatoShelf
            ItemType.EGG -> eggShelf
            ItemType.MILK -> milkShelf
            ItemType.BREAD -> breadShelf
        }
    }

    private fun incrementShelfCount(type: ItemType) {
        when (type) {
            ItemType.TOMATO -> tomatoShelf.itemCount++
            ItemType.EGG -> eggShelf.itemCount++
            ItemType.MILK -> milkShelf.itemCount++
            ItemType.BREAD -> breadShelf.itemCount++
        }
    }

    private fun getSourceForType(type: ItemType): CropSourceState {
        return when (type) {
            ItemType.TOMATO -> tomatoGarden
            ItemType.EGG -> chickenCoop
            ItemType.MILK -> cowBarn
            ItemType.BREAD -> bakeryOven
        }
    }

    private fun decrementSourceCount(type: ItemType) {
        when (type) {
            ItemType.TOMATO -> tomatoGarden.availableCount--
            ItemType.EGG -> chickenCoop.availableCount--
            ItemType.MILK -> cowBarn.availableCount--
            ItemType.BREAD -> bakeryOven.availableCount--
        }
    }

    private fun getNeediestShelf(save: GameSave): ShelfState? {
        val shelvesList = mutableListOf<ShelfState>()
        shelvesList.add(tomatoShelf)
        if (save.unlockedEggShelf) shelvesList.add(eggShelf)
        if (save.unlockedMilkShelf) shelvesList.add(milkShelf)
        if (save.unlockedBreadShelf) shelvesList.add(breadShelf)

        // Find the shelf with lowest item count relative to max count
        return shelvesList.filter { it.itemCount < it.maxCount }
            .minByOrNull { it.itemCount.toFloat() / it.maxCount.toFloat() }
    }

    fun getItemPrice(type: ItemType): Int {
        return when (type) {
            ItemType.TOMATO -> 12
            ItemType.EGG -> 25
            ItemType.MILK -> 45
            ItemType.BREAD -> 85
        }
    }

    fun movePlayer(dx: Float, dy: Float) {
        val save = _gameSave.value
        val speed = getPlayerSpeed(save)
        playerX = (playerX + dx * speed).coerceIn(40f, 960f)
        playerY = (playerY + dy * speed).coerceIn(100f, 900f)
    }

    fun movePlayerTo(targetX: Float, targetY: Float) {
        val save = _gameSave.value
        val speed = getPlayerSpeed(save)
        val dx = targetX - playerX
        val dy = targetY - playerY
        val dist = sqrt(dx*dx + dy*dy)
        if (dist > speed) {
            playerX += (dx / dist) * speed
            playerY += (dy / dist) * speed
        } else {
            playerX = targetX
            playerY = targetY
        }
    }

    fun showFloatingText(text: String, x: Float, y: Float, colorHex: String) {
        floatingTexts.add(FloatingText(textIdCounter++, text, x, y, colorHex))
        if (floatingTexts.size > 20) {
            floatingTexts.removeAt(0)
        }
    }

    private fun updateThiefLogic(save: GameSave) {
        val thief = activeThief
        if (thief == null) {
            // Low chance of spawning a thief if shelves are unlocked (1 in 500 frames ~ 15 seconds)
            if ((0..500).random() < 1) {
                val unlockedTypes = mutableListOf<ItemType>()
                unlockedTypes.add(ItemType.TOMATO)
                if (save.unlockedEggShelf) unlockedTypes.add(ItemType.EGG)
                if (save.unlockedMilkShelf) unlockedTypes.add(ItemType.MILK)
                if (save.unlockedBreadShelf) unlockedTypes.add(ItemType.BREAD)

                val targetType = unlockedTypes.random()
                val shelf = getShelfForType(targetType)

                activeThief = ThiefState(
                    id = thiefIdCounter++,
                    x = 500f,
                    y = 950f,
                    state = ThiefBehaviorState.ENTERING,
                    targetShelfType = targetType,
                    targetShelfX = shelf.x,
                    targetShelfY = shelf.y + 40f
                )
                showFloatingText("⚠️ Злодій у магазині! 🥷", 500f, 900f, "#FF1744")
            }
            return
        }

        // Intercept check - if player is close to the thief, catch them!
        val distToPlayer = distanceTo(playerX, playerY, thief.x, thief.y)
        if (distToPlayer < 45f && thief.state != ThiefBehaviorState.ENTERING) {
            // Thief caught! Award huge cash pile!
            val lootAmount = (150..350).random() + save.playerSpeedLevel * 35
            cashPiles.add(CashPile(cashIdCounter++, thief.x, thief.y, lootAmount))
            showFloatingText("👮‍♂️ Злодія спіймано! +$$lootAmount", thief.x, thief.y - 30f, "#00E5FF")
            showFloatingText("Вибачте, більше не буду! 😭", thief.x, thief.y - 10f, "#FFF176")
            activeThief = null
            return
        }

        // Move/update thief state
        when (thief.state) {
            ThiefBehaviorState.ENTERING -> {
                thief.state = ThiefBehaviorState.GOING_TO_STEAL
            }
            ThiefBehaviorState.GOING_TO_STEAL -> {
                val speed = 4f
                val dx = thief.targetShelfX - thief.x
                val dy = thief.targetShelfY - thief.y
                val dist = sqrt(dx*dx + dy*dy)
                if (dist > speed) {
                    thief.x += (dx / dist) * speed
                    thief.y += (dy / dist) * speed
                } else {
                    thief.x = thief.targetShelfX
                    thief.y = thief.targetShelfY
                    thief.state = ThiefBehaviorState.STEALING
                    thief.stealProgress = 0f
                }
            }
            ThiefBehaviorState.STEALING -> {
                thief.stealProgress += 0.035f
                if (thief.stealProgress >= 1f) {
                    val shelf = getShelfForType(thief.targetShelfType)
                    if (shelf.itemCount > 0) {
                        shelf.itemCount = (shelf.itemCount - 1).coerceAtLeast(0)
                        showFloatingText("Вкрав товар! 😱", thief.x, thief.y - 30f, "#FF1744")
                    } else {
                        showFloatingText("Стелаж порожній! 😡", thief.x, thief.y - 30f, "#FF1744")
                    }
                    thief.state = ThiefBehaviorState.ESCAPING
                }
            }
            ThiefBehaviorState.ESCAPING -> {
                // Run toward exit (500, 950) at fast speed
                val dx = 500f - thief.x
                val dy = 950f - thief.y
                val dist = sqrt(dx*dx + dy*dy)
                if (dist > thief.escapeSpeed) {
                    thief.x += (dx / dist) * thief.escapeSpeed
                    thief.y += (dy / dist) * thief.escapeSpeed
                } else {
                    // Escaped! Show disappointment
                    showFloatingText("Злодій втік! 😡 -$50", 500f, 900f, "#FF1744")
                    val s = _gameSave.value
                    if (!s.cheatInfiniteCash) {
                        _gameSave.value = s.copy(money = (s.money - 50).coerceAtLeast(0))
                    }
                    activeThief = null
                }
            }
        }
    }
}
