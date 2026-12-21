package com.doomendsells.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.doomendsells.app.data.*
import com.doomendsells.app.sync.OrderSyncWorker
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private val Obsidian = Color(0xFF090A12)
private val SurfaceGlass = Color(0xFF191927)
private val Violet = Color(0xFFB69AFF)
private val Aqua = Color(0xFF69E4DB)
private val Muted = Color(0xFFA6A6B9)

class MainActivity : ComponentActivity() {
    private lateinit var repository: StoreRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = StoreDatabase.get(this).storeDao()
        repository = StoreRepository(dao)
        lifecycleScope.launch { repository.seedIfEmpty() }
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = PeriodicWorkRequestBuilder<OrderSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "doom-order-sync", ExistingPeriodicWorkPolicy.KEEP, syncRequest
        )
        setContent { DoomApp(repository) }
    }
}

@Composable
private fun DoomApp(repository: StoreRepository) {
    var page by remember { mutableStateOf("Home") }
    var message by remember { mutableStateOf<String?>(null) }
    val products by repository.products.collectAsState(initial = emptyList())
    val cart by repository.cart.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val total = cart.sumOf { (product, qty) -> product.price * qty }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Obsidian, surface = SurfaceGlass, primary = Violet,
            secondary = Aqua, onBackground = Color.White, onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Obsidian,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF141420)) {
                    listOf("Home", "Shop", "Discover", "INFRALED", "Bag").forEach { item ->
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = {
                                Icon(
                                    when (item) {
                                        "Home" -> Icons.Default.Home
                                        "Shop" -> Icons.Default.Storefront
                                        "Discover" -> Icons.Default.PlayCircle
                                        "INFRALED" -> Icons.Default.Sensors
                                        else -> Icons.Default.ShoppingBag
                                    }, contentDescription = item
                                )
                            },
                            label = { Text(item, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Violet, selectedTextColor = Violet,
                                indicatorColor = Violet.copy(alpha = .15f),
                                unselectedIconColor = Muted, unselectedTextColor = Muted
                            )
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(remember { SnackbarHostState() }) }
        ) { padding ->
            AnimatedContent(page, modifier = Modifier.padding(padding), label = "page") { current ->
                when (current) {
                    "Home" -> HomeScreen(products, onShop = { page = "Shop" }, onAdd = { id ->
                        scope.launch { repository.addToCart(id); message = "Ditambahkan ke bag" }
                    }, onInfra = { page = "INFRALED" })
                    "Shop" -> ShopScreen(products, onAdd = { id ->
                        scope.launch { repository.addToCart(id); message = "Ditambahkan ke bag" }
                    })
                    "Discover" -> DiscoverScreen()
                    "INFRALED" -> InfraredScreen()
                    "Bag" -> CartScreen(cart, total, onRemove = { id ->
                        scope.launch { repository.removeFromCart(id) }
                    }, onCheckout = {
                        scope.launch {
                            if (cart.isEmpty()) message = "Bag masih kosong"
                            else {
                                val orderId = repository.checkout()
                                message = "Order demo #$orderId disimpan di perangkat"
                            }
                        }
                    })
                }
            }
        }
        message?.let { text ->
            LaunchedEffect(text) {
                kotlinx.coroutines.delay(2200)
                message = null
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Surface(
                    color = Color(0xFF33294B), shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.padding(top = 18.dp)
                ) { Text(text, Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) }
            }
        }
    }
}

@Composable
private fun PageHeader(kicker: String, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(kicker.uppercase(), color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(title, fontSize = 27.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF29263B), Color(0xFF151521))))
            .padding(17.dp),
        content = content
    )
}

@Composable
private fun HomeScreen(
    products: List<ProductEntity>,
    onShop: () -> Unit,
    onAdd: (Int) -> Unit,
    onInfra: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Obsidian),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("DOOM END SELLS", fontWeight = FontWeight.Black, letterSpacing = 3.sp, color = Color.White)
            Text("THE FUTURE OF LUXURY SHOPPING", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("PRIVATE COLLECTION · 2026", color = Aqua, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(10.dp))
                Text("Luxury has\nno limits.", fontSize = 39.sp, lineHeight = 42.sp, fontWeight = FontWeight.Black)
                Text("Kurasi fashion, teknologi, dan objek koleksi eksklusif.", color = Muted)
                Spacer(Modifier.height(15.dp))
                Button(onClick = onShop, colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text("Jelajahi koleksi", color = Obsidian)
                }
            }
        }
        item { PageHeader("CURATED FOR YOU", "Discover the extraordinary") }
        items(products.take(4)) { product -> ProductRow(product, onAdd) }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("INFRALED LAB", color = Aqua, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("Simulation Center", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Eksperimen sensor virtual dan visualisasi infrared.", color = Muted)
                TextButton(onClick = onInfra) { Text("Buka simulation lab →", color = Violet) }
            }
        }
    }
}

@Composable
private fun ShopScreen(products: List<ProductEntity>, onAdd: (Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val filtered = products.filter {
        (category == "All" || it.category == category) &&
            (it.name + it.brand + it.category).contains(query, ignoreCase = true)
    }
    Column(Modifier.fillMaxSize().background(Obsidian).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        PageHeader("THE COLLECTION", "Luxury marketplace")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari produk, brand, kategori…", color = Muted) },
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("All", "Fashion", "Tech", "Watches", "Lifestyle").forEach {
                FilterChip(selected = category == it, onClick = { category = it }, label = { Text(it) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
            items(filtered) { ProductRow(it, onAdd) }
        }
    }
}

@Composable
private fun ProductRow(product: ProductEntity, onAdd: (Int) -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(product.brand, color = Aqua, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Text(product.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Rp${product.price.toString().reversed().chunked(3).joinToString(".").reversed()}", color = Violet, fontWeight = FontWeight.ExtraBold)
        Text(product.category, color = Muted, fontSize = 11.sp)
        TextButton(onClick = { onAdd(product.id) }) { Text("＋ Tambah ke bag", color = Violet) }
    }
}

@Composable
private fun DiscoverScreen() {
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageHeader("DS DISCOVERY", "Stories worth watching") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("01 / THE ART OF STYLE", color = Aqua, fontSize = 10.sp)
                Text("Editorial fashion", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Ruang untuk video vertikal produk dan editorial. Integrasi streaming akan diaktifkan setelah backend media tersedia.", color = Muted)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("02 / TIMELESS OBJECTS", color = Aqua, fontSize = 10.sp)
                Text("Objects with a story", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Konten discovery native siap dikembangkan menjadi feed swipe video.", color = Muted)
            }
        }
    }
}

@Composable
private fun InfraredScreen() {
    var active by remember { mutableStateOf(false) }
    var detect by remember { mutableStateOf(true) }
    var night by remember { mutableStateOf(false) }
    var scanCount by remember { mutableIntStateOf(0) }
    var signal by remember { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageHeader("DOOM SYSTEMS / LAB 01", "INFRALED Simulation") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("VIRTUAL SENSOR ENVIRONMENT", color = Aqua, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(if (active) "SENSOR ACTIVE" else "STANDBY", fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("Signal strength: ${if (active) "$signal%" else "—"}", color = Muted)
                Text("Virtual objects detected: $scanCount", color = Muted)
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = .12f))
                SettingSwitch("Aktifkan sensor virtual", active) { active = it }
                SettingSwitch("Deteksi objek virtual", detect) { detect = it }
                SettingSwitch("Night vision visual", night) { night = it }
                Button(
                    onClick = {
                        if (active) {
                            scanCount = if (detect) (1..5).random() else 0
                            signal = (70..99).random()
                        }
                    },
                    enabled = active,
                    colors = ButtonDefaults.buttonColors(containerColor = Violet)
                ) { Text("Jalankan simulasi scan", color = Obsidian) }
            }
        }
        item {
            Text(
                "Catatan: ini simulasi perangkat lunak. Pembacaan sensor IR dan remote control fisik memerlukan hardware yang kompatibel.",
                color = Muted, fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Color.White)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CartScreen(
    cart: List<Pair<ProductEntity, Int>>,
    total: Long,
    onRemove: (Int) -> Unit,
    onCheckout: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("YOUR SELECTION", "Shopping bag")
        Spacer(Modifier.height(14.dp))
        if (cart.isEmpty()) {
            Text("Bag masih kosong.", color = Muted)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(cart) { (product, qty) ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(product.name, fontWeight = FontWeight.Bold)
                        Text("Qty $qty · Rp${product.price * qty}", color = Muted)
                        TextButton(onClick = { onRemove(product.id) }) { Text("Hapus", color = Violet) }
                    }
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Text("Total simulasi", color = Muted)
            Text("Rp${total}", fontSize = 25.sp, fontWeight = FontWeight.Black)
            Button(
                onClick = onCheckout, enabled = cart.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)
            ) { Text("Checkout demo", color = Obsidian) }
            Text("Pesanan disimpan lokal; pembayaran belum aktif.", color = Muted, fontSize = 10.sp)
        }
    }
}
