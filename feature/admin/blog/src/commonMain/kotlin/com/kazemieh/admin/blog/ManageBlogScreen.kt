package com.kazemieh.admin.blog

import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Radius
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.RastehFilterChip
import com.kazemieh.designsystem.component.CustomTextField
import com.kazemieh.designsystem.component.LoadingCard
import com.kazemieh.domain.blog.Blog
import com.kazemieh.domain.blog.BlogBlock
import com.seiko.imageloader.rememberImagePainter
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageBlogScreen(
    id: Long?,
    slug: String? = null,
    navigateBack: () -> Unit,
    viewModel: ManageBlogViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val mediaPicker = remember { MediaPicker() }

    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("PUBLISHED") }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var isFeatured by remember { mutableStateOf(false) }
    var metaTitle by remember { mutableStateOf("") }
    var metaDescription by remember { mutableStateOf("") }

    var currentBlockIndexForMedia by remember { mutableStateOf<Int?>(null) }

    mediaPicker.InitializeMediaPicker { bytes, _ ->
        currentBlockIndexForMedia?.let { index ->
            viewModel.uploadBlockImage(index, bytes)
            currentBlockIndexForMedia = null
        }
    }

    LaunchedEffect(slug) {
        slug?.let { viewModel.loadBlog(it) }
    }

    LaunchedEffect(state.blog) {
        state.blog?.let {
            title = it.title
            summary = it.summary ?: ""
            thumbnailUrl = it.thumbnailUrl ?: ""
            status = it.status ?: "PUBLISHED"
            categoryId = it.category?.id
            isFeatured = it.isFeatured
            metaTitle = it.metaTitle ?: ""
            metaDescription = it.metaDescription ?: ""
        }
    }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) navigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (id == null) Resources.String.AdmBlogCreateTitle else Resources.String.AdmBlogEditTitle)) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.saveBlog(
                            id = id ?: 0L,
                            title = title,
                            slug = slug ?: "",
                            summary = summary,
                            thumbnailUrl = thumbnailUrl,
                            status = status,
                            categoryId = categoryId,
                            isFeatured = isFeatured,
                            metaTitle = metaTitle,
                            metaDescription = metaDescription
                        )
                    }) {
                        Icon(Icons.Default.Check, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            LoadingCard(modifier = Modifier.fillMaxSize())
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ... Basic Info Section ...
                Text(stringResource(Resources.String.AdmBlogBasicInfo), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                CustomTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = stringResource(Resources.String.AdmBlogTitleHint),
                    modifier = Modifier.fillMaxWidth()
                )
                CustomTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    placeholder = stringResource(Resources.String.AdmBlogSummaryHint),
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.categories.isNotEmpty()) {
                    Text(stringResource(Resources.String.DetCategory), fontWeight = FontWeight.Bold, fontSize = FontSize.SMALL, color = AppTheme.colors.onSurface)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.categories.forEach { cat ->
                            RastehFilterChip(
                                text = cat.name,
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id }
                            )
                        }
                    }
                }

                // ... Blocks Editor Section ...
                HorizontalDivider()
                Text(stringResource(Resources.String.AdmBlogBlocks), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                
                state.contentBlocks.forEachIndexed { index, block ->
                    BlockItem(
                        index = index,
                        block = block,
                        onUpdate = { viewModel.updateBlock(index, it) },
                        onRemove = { viewModel.removeBlock(index) },
                        onMoveUp = { viewModel.moveBlock(index, true) },
                        onMoveDown = { viewModel.moveBlock(index, false) },
                        onPickImage = {
                            currentBlockIndexForMedia = index
                            mediaPicker.open()
                        }
                    )
                }
                
                Text(stringResource(Resources.String.AdmBlogAddBlock), fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR, color = AppTheme.colors.onSurface)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkHeader), selected = false, onClick = { viewModel.addBlock(BlogBlock.Header("", 2)) })
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkParagraph), selected = false, onClick = { viewModel.addBlock(BlogBlock.Paragraph("")) })
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkImage), selected = false, onClick = { viewModel.addBlock(BlogBlock.Image("")) })
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkButton), selected = false, onClick = { viewModel.addBlock(BlogBlock.Button("", "")) })
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkList), selected = false, onClick = { viewModel.addBlock(BlogBlock.ListBlock(emptyList())) })
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkQuote), selected = false, onClick = { viewModel.addBlock(BlogBlock.Quote("")) })
                    RastehFilterChip(text = stringResource(Resources.String.AdmBlkDivider), selected = false, onClick = { viewModel.addBlock(BlogBlock.Divider) })
                }

                HorizontalDivider()
                Text(stringResource(Resources.String.AdmBlogSettingsSeo), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                CustomTextField(
                    value = thumbnailUrl,
                    onValueChange = { thumbnailUrl = it },
                    placeholder = stringResource(Resources.String.AdmBlogThumbUrl),
                    modifier = Modifier.fillMaxWidth()
                )
                
                if (thumbnailUrl.isNotEmpty()) {
                    Image(
                        painter = rememberImagePainter(thumbnailUrl),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(Radius.xs)),
                        contentScale = ContentScale.Crop
                    )
                }
                
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                    Text(stringResource(Resources.String.AdmBlogFeatured), modifier = Modifier.padding(start = 8.dp))
                }

                Text(stringResource(Resources.String.AdmStatusLabel))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RastehFilterChip(
                        text = stringResource(Resources.String.AdmPublished),
                        selected = status == "PUBLISHED",
                        onClick = { status = "PUBLISHED" }
                    )
                    RastehFilterChip(
                        text = stringResource(Resources.String.AdmDraft),
                        selected = status == "DRAFT",
                        onClick = { status = "DRAFT" }
                    )
                }

                CustomTextField(
                    value = metaTitle,
                    onValueChange = { metaTitle = it },
                    placeholder = stringResource(Resources.String.AdmMetaTitle),
                    modifier = Modifier.fillMaxWidth()
                )
                CustomTextField(
                    value = metaDescription,
                    onValueChange = { metaDescription = it },
                    placeholder = stringResource(Resources.String.AdmMetaDesc),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun BlockItem(
    index: Int,
    block: BlogBlock,
    onUpdate: (BlogBlock) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onPickImage: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppTheme.colors.line),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (block) {
                        is BlogBlock.Header -> stringResource(Resources.String.AdmBlkHeaderLevelFormat, block.level)
                        is BlogBlock.Paragraph -> stringResource(Resources.String.AdmBlkParagraph)
                        is BlogBlock.Image -> stringResource(Resources.String.AdmBlkImage)
                        is BlogBlock.Button -> stringResource(Resources.String.AdmBlkButton)
                        is BlogBlock.ListBlock -> stringResource(Resources.String.AdmBlkList)
                        is BlogBlock.Quote -> stringResource(Resources.String.AdmBlkQuote)
                        is BlogBlock.Divider -> stringResource(Resources.String.AdmBlkDivider)
                        is BlogBlock.Unknown -> stringResource(Resources.String.AdmBlkUnknown)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row {
                    IconButton(onClick = onMoveUp) { Icon(Icons.Default.ArrowUpward, null, Modifier.size(18.dp)) }
                    IconButton(onClick = onMoveDown) { Icon(Icons.Default.ArrowDownward, null, Modifier.size(18.dp)) }
                    IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, null, Modifier.size(18.dp), tint = AppTheme.colors.sale) }
                }
            }

            when (block) {
                is BlogBlock.Header -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(modifier = Modifier.weight(1f)) {
                            (1..3).forEach { level ->
                                FilterChip(
                                    selected = block.level == level,
                                    onClick = { onUpdate(block.copy(level = level)) },
                                    label = { Text("H$level") },
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onUpdate(block.copy(text = it)) },
                        placeholder = { Text(stringResource(Resources.String.AdmBlkHeaderHint)) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.titleLarge
                    )
                }
                is BlogBlock.Paragraph -> {
                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onUpdate(block.copy(text = it)) },
                        placeholder = { Text(stringResource(Resources.String.AdmBlkParagraphHint)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp)
                    )
                }
                is BlogBlock.Image -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (block.url.isNotEmpty()) {
                            Image(
                                painter = rememberImagePainter(block.url),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(4.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Button(
                            onClick = onPickImage,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudUpload, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(if (block.url.isEmpty()) Resources.String.AdmBlkUploadImg else Resources.String.AdmBlkChangeImg))
                        }
                    }
                }
                is BlogBlock.Button -> {
                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onUpdate(block.copy(text = it)) },
                        placeholder = { Text(stringResource(Resources.String.AdmBlkBtnText)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = block.url,
                        onValueChange = { onUpdate(block.copy(url = it)) },
                        placeholder = { Text(stringResource(Resources.String.AdmBlkBtnUrl)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is BlogBlock.ListBlock -> {
                    OutlinedTextField(
                        value = block.items.joinToString("\n"),
                        onValueChange = { text ->
                            onUpdate(BlogBlock.ListBlock(text.split("\n").map { it }.let { it }))
                        },
                        placeholder = { Text(stringResource(Resources.String.AdmBlkListHint)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp)
                    )
                }
                is BlogBlock.Quote -> {
                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onUpdate(block.copy(text = it)) },
                        placeholder = { Text(stringResource(Resources.String.AdmBlkQuoteHint)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)
                    )
                }
                is BlogBlock.Divider -> {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                is BlogBlock.Unknown -> {
                    Text(stringResource(Resources.String.AdmBlkUnknownTypeFormat, block.type))
                }
            }
        }
    }
}
