package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.SavedPostEntity
import com.example.data.model.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
    viewModel: NewsViewModel,
    modifier: Modifier = Modifier
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val newsDigestState by viewModel.newsDigestState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val generationState by viewModel.generationState.collectAsState()
    val savedPosts by viewModel.savedPosts.collectAsState()
    val savedDigests by viewModel.savedDigests.collectAsState()

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Active Tab Workspace State (0 = Daily Digest, 1 = LinkedIn Writer, 2 = Brand Vault)
    var activeTab by remember { mutableStateOf(0) }

    // Writer Workspace Form States
    var postHeadline by remember { mutableStateOf("") }
    var postSummary by remember { mutableStateOf("") }
    var targetPersona by remember { mutableStateOf("Aspiring AI Product Manager") }
    var saveTitleInput by remember { mutableStateOf("") }

    // Edit Modal States
    var editingPost by remember { mutableStateOf<SavedPostEntity?>(null) }
    var editTitleInput by remember { mutableStateOf("") }
    var editContentInput by remember { mutableStateOf("") }

    val recentDates = remember {
        val formats = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JUNE, 8) // Current simulated calendar day
        (0..6).map { i ->
            val d = formats.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -1)
            d
        }
    }

    // Check if the API key config is a test key
    val isDemoMode = remember {
        val key = BuildConfig.GEMINI_API_KEY
        key.isEmpty() || key == "MY_GEMINI_API_KEY" || key == "GEMINI_API_KEY"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "AI INTELLIGENCE REPORTER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Daily Intel Digest",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = (-0.5).sp
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.fetchNews(selectedDate, forceRefresh = true)
                            Toast.makeText(context, "Fetching fresh AI Intelligence...", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("refresh_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh News Feed",
                            tint = if (isRefreshing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "User Account",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Demo Mode Caution Header
            if (isDemoMode) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning Demo Mode",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Running in Demo Mode. Connect your Gemini API Key in AI Studio Secrets to unlock real-time live synthesis.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Timeline Date Selector Bar
            Surface(
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "RESEARCH TIMELINE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(recentDates) { dateStr ->
                            val isSelected = dateStr == selectedDate
                            val formattedShow = remember(dateStr) {
                                try {
                                    val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                    val outputFormat = SimpleDateFormat("MMM dd", Locale.US)
                                    val parsed = inputFormat.parse(dateStr)
                                    outputFormat.format(parsed!!)
                                } catch (e: Exception) {
                                    dateStr
                                }
                            }

                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectDate(dateStr) },
                                label = {
                                    Text(
                                        text = if (dateStr == "2026-06-08") "$formattedShow (Today)" else formattedShow,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("date_chip_$dateStr")
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFF22C55E), shape = RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Updated: Today, 08:42 AM · 14 new signals active",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Navigation Tabs (Workspace Switcher)
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Daily Digest", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.List, contentDescription = "Digest Feed") },
                    modifier = Modifier.testTag("tab_digest")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("LinkedIn Builder", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Post Creator") },
                    modifier = Modifier.testTag("tab_builder")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Brand Vault", fontWeight = FontWeight.Bold)
                            if (savedPosts.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                    Text(savedPosts.size.toString(), color = Color.White)
                                }
                            }
                        }
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Saved ledger") },
                    modifier = Modifier.testTag("tab_vault")
                )
            }

            // Tabs Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    0 -> DailyDigestTab(
                        newsDigestState = newsDigestState,
                        isRefreshing = isRefreshing,
                        onExportToWriter = { headline, summary ->
                            postHeadline = headline
                            postSummary = summary
                            saveTitleInput = "Insight on ${if (headline.length > 25) headline.take(25) + "..." else headline}"
                            activeTab = 1
                            Toast.makeText(context, "Loaded into LinkedIn Workspace!", Toast.LENGTH_SHORT).show()
                        }
                    )
                    1 -> LinkedInWriterTab(
                        generationState = generationState,
                        postHeadline = postHeadline,
                        onHeadlineChange = { postHeadline = it },
                        postSummary = postSummary,
                        onSummaryChange = { postSummary = it },
                        targetPersona = targetPersona,
                        onPersonaChange = { targetPersona = it },
                        saveTitleInput = saveTitleInput,
                        onSaveTitleChange = { saveTitleInput = it },
                        onGeneratePost = { viewModel.generatePost(postHeadline, postSummary, targetPersona) },
                        onResetBuilder = {
                            postHeadline = ""
                            postSummary = ""
                            saveTitleInput = ""
                            viewModel.clearPostGenerationState()
                        },
                        onSavePost = { content ->
                            if (saveTitleInput.isBlank()) {
                                Toast.makeText(context, "Please configure a Save Title", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.savePost(saveTitleInput, content, postHeadline.ifBlank { "Custom Analysis" })
                                Toast.makeText(context, "Post saved to Brand Vault!", Toast.LENGTH_SHORT).show()
                                activeTab = 2
                            }
                        }
                    )
                    2 -> BrandVaultTab(
                        savedPosts = savedPosts,
                        onCopyPost = { content ->
                            clipboardManager.setText(AnnotatedString(content))
                            Toast.makeText(context, "Copied post to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        onEditPost = { post ->
                            editingPost = post
                            editTitleInput = post.title
                            editContentInput = post.content
                        },
                        onDeletePost = { id ->
                            viewModel.deletePost(id)
                            Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        // Post Editor dialog / modal overlay
        editingPost?.let { post ->
            AlertDialog(
                onDismissRequest = { editingPost = null },
                title = { Text("Edit Saved Brand Post", style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = editTitleInput,
                            onValueChange = { editTitleInput = it },
                            label = { Text("Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        OutlinedTextField(
                            value = editContentInput,
                            onValueChange = { editContentInput = it },
                            label = { Text("Post Content") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            maxLines = 15
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (editTitleInput.isNotBlank() && editContentInput.isNotBlank()) {
                                viewModel.updateSavedPost(post.copy(title = editTitleInput, content = editContentInput))
                                editingPost = null
                                Toast.makeText(context, "Saved changes!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Fields cannot be blank", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text("Save Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingPost = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// ======================== TABS IMPLEMENTATION ========================

@Composable
fun DailyDigestTab(
    newsDigestState: UiState<NewsDigest>,
    isRefreshing: Boolean,
    onExportToWriter: (String, String) -> Unit
) {
    if (isRefreshing) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Streaming live AI updates...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    when (newsDigestState) {
        is UiState.Idle, is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Slight hiccup in telemetry feed", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(newsDigestState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        is UiState.Success -> {
            val digest = newsDigestState.data
            
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Formatting update timestamp
                item {
                    val dateFormatted = remember(digest.timestamp) {
                        try {
                            val sdf = SimpleDateFormat("MMMM dd, yyyy 'at' hh:mm a", Locale.US)
                            sdf.format(Date(digest.timestamp))
                        } catch (e: Exception) {
                            "June 8, 2026, 3:51 PM"
                        }
                    }
                    Text(
                        text = "LAST UPDATE: $dateFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                // 1. TOP STORY OF THE DAY
                item {
                    Column {
                        SectionHeader(title = "TOP STORY OF THE DAY", icon = Icons.Default.Warning, badgeText = "BREAKING")
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("top_story_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = digest.topStory.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = digest.topStory.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp
                                )
                                
                                digest.topStory.implications?.let { imp ->
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "PM Implications",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "PM STRATEGIC IMPLICATIONS",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = imp,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onExportToWriter(digest.topStory.title, digest.topStory.summary) },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("export_top_story_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Build LinkedIn Post")
                                }
                            }
                        }
                    }
                }

                // 2. TODAY'S TOP 5 AI NEWS
                if (digest.top5.isNotEmpty()) {
                    item {
                        SectionHeader(title = "TODAY'S TOP 5 AI NEWS", icon = Icons.Default.List)
                    }

                    items(digest.top5.indices.toList()) { index ->
                        val item = digest.top5[index]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_item_$index")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    ) {
                                        Text(
                                            text = item.source.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "WHY IT MATTERS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.whyItMatters,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { onExportToWriter(item.title, item.summary) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Draft Brand Thread", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // 3. PRODUCT LAUNCHES & RELEASES
                if (digest.launches.isNotEmpty()) {
                    item {
                        SectionHeader(title = "PRODUCT LAUNCHES & RELEASES", icon = Icons.Default.Add, badgeText = "SHIPPED")
                    }

                    items(digest.launches) { pLaunch ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = pLaunch.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "by ${pLaunch.developer}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pLaunch.summary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "🚀 PM RELEVANCE: ${pLaunch.significance}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(
                                    onClick = { onExportToWriter("${pLaunch.title} by ${pLaunch.developer}", pLaunch.summary) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Draft Post", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // 4. FUNDING & BUSINESS
                if (digest.funding.isNotEmpty()) {
                    item {
                        SectionHeader(title = "FUNDING & BUSINESS", icon = Icons.Default.Home)
                    }

                    items(digest.funding) { fund ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(text = fund.company, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = fund.amount,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Lead: ${fund.investor}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = fund.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Box(modifier = Modifier.padding(start = 12.dp)) {
                                    IconButton(
                                        onClick = { onExportToWriter("${fund.company} raised ${fund.amount}", fund.description) }
                                    ) {
                                        Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. RESEARCH HIGHLIGHTS
                if (digest.research.isNotEmpty()) {
                    item {
                        SectionHeader(title = "RESEARCH HIGHLIGHTS", icon = Icons.Default.Info)
                    }

                    items(digest.research) { paper ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = paper.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Affiliation: ${paper.authors}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = paper.summary, style = MaterialTheme.typography.bodySmall)
                                
                                paper.linkOrSource?.let { ref ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(imageVector = Icons.Default.Info, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "Reference: $ref", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onExportToWriter(paper.title, paper.summary) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Brief Paper Insights", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // 6. TRENDING ON SOCIAL
                if (digest.social.isNotEmpty()) {
                    item {
                        SectionHeader(title = "TRENDING ON SOCIAL", icon = Icons.Default.Favorite)
                    }

                    items(digest.social) { soc ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Topic: ${soc.topic}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = soc.platform.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = soc.summary, style = MaterialTheme.typography.bodySmall)
                                soc.keyVoices?.let { voices ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = "🗣️ KEY VOICES: $voices", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onExportToWriter(soc.topic, soc.summary) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Flesh Out Trend", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // 7. QUICK BITES (5-8 one-liner items)
                if (digest.quickBites.isNotEmpty()) {
                    item {
                        SectionHeader(title = "📌 QUICK BITES", icon = Icons.Default.Info)
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                digest.quickBites.forEach { bite ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = bite,
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 18.sp
                                        )
                                    }
                                    if (bite != digest.quickBites.last()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 0.5.sp
            )
        }
        if (badgeText != null) {
            Surface(
                color = MaterialTheme.colorScheme.error,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// ======================== LINKEDIN WRITER TAB ========================

@Composable
fun LinkedInWriterTab(
    generationState: UiState<String>,
    postHeadline: String,
    onHeadlineChange: (String) -> Unit,
    postSummary: String,
    onSummaryChange: (String) -> Unit,
    targetPersona: String,
    onPersonaChange: (String) -> Unit,
    saveTitleInput: String,
    onSaveTitleChange: (String) -> Unit,
    onGeneratePost: () -> Unit,
    onResetBuilder: () -> Unit,
    onSavePost: (String) -> Unit
) {
    var generatedResultText by remember { mutableStateOf("") }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(generationState) {
        if (generationState is UiState.Success) {
            generatedResultText = generationState.data
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "LINKEDIN POST CREATOR",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Post Context & Framing Parameters",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = postHeadline,
                    onValueChange = onHeadlineChange,
                    label = { Text("Selected AI Headline") },
                    placeholder = { Text("e.g. OpenAI Releases GPT-5") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_headline"),
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                OutlinedTextField(
                    value = postSummary,
                    onValueChange = onSummaryChange,
                    label = { Text("Underlying Story Abstract") },
                    placeholder = { Text("Briefly describe the product launch or breaking event details...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("input_summary"),
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                OutlinedTextField(
                    value = targetPersona,
                    onValueChange = onPersonaChange,
                    label = { Text("Author Brand Persona Angle") },
                    placeholder = { Text("e.g. Aspiring AI Product Manager, VC Associate, etc.") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_persona"),
                    maxLines = 1
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetBuilder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset Form")
                    }

                    Button(
                        onClick = {
                            if (postHeadline.isBlank() || postSummary.isBlank()) {
                                Toast.makeText(context, "Headline and Abstract are required!", Toast.LENGTH_SHORT).show()
                            } else {
                                onGeneratePost()
                            }
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("submit_generation_button")
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Synthesize Post")
                    }
                }
            }
        }

        // OUTPUT PREVIEW CONTAINER
        when (generationState) {
            is UiState.Loading -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        Text(
                            text = "Drafting punchy social hooks and syncing PM takeaways...",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            is UiState.Error -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = "Error generating content: ${generationState.message}",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            is UiState.Success -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LINKEDIN DRAFT GENERATED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(generatedResultText))
                                        Toast.makeText(context, "Copied post to clipboard!", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(imageVector = Icons.Default.Done, contentDescription = "Copy text")
                                }
                            }
                        }

                        // The Generated Text Area
                        OutlinedTextField(
                            value = generatedResultText,
                            onValueChange = { generatedResultText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .testTag("generated_post_output"),
                            textStyle = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            ),
                            maxLines = 25
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Save Section
                        Text(
                            text = "Save to Brand Ledger",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = saveTitleInput,
                                onValueChange = onSaveTitleChange,
                                label = { Text("Save Ledger Title") },
                                placeholder = { Text("e.g. OpenAI GPT-5 Breakdown") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_save_title"),
                                maxLines = 1
                            )

                            Button(
                                onClick = {
                                    if (generatedResultText.isNotBlank()) {
                                        onSavePost(generatedResultText)
                                    } else {
                                        Toast.makeText(context, "Generated draft is empty!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .testTag("save_to_vault_button"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save Post")
                            }
                        }
                    }
                }
            }
            UiState.Idle -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                        Text(
                            text = "Fill in the headline and background above, then click 'Synthesize Post' to draft a high-engagement LinkedIn post.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ======================== BRAND VAULT TAB (SAVED LEDGER) ========================

@Composable
fun BrandVaultTab(
    savedPosts: List<SavedPostEntity>,
    onCopyPost: (String) -> Unit,
    onEditPost: (SavedPostEntity) -> Unit,
    onDeletePost: (Int) -> Unit
) {
    if (savedPosts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Empty Brand Ledger",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                )
                Text(
                    text = "Your Brand Vault is empty",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Synthesize and save articles to store them here, building a continuous ledger of LinkedIn topics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "SAVED BRAND PORTFOLIO",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(savedPosts) { post ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_post_${post.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Topic: ${post.sourceTopic}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row {
                            IconButton(onClick = { onCopyPost(post.content) }) {
                                Icon(
                                    imageVector = Icons.Default.Done,
                                    contentDescription = "Copy saved post",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(onClick = { onEditPost(post) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit saved post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeletePost(post.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete saved post",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = post.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
