package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.localization.TurantChoices
import com.example.model.CuratedJobsFeed
import com.example.model.JobApplication
import com.example.model.JobPosting
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorkerDistanceFilter
import com.example.model.WorkerFeedFilter
import com.example.model.WorkerProfile
import com.example.model.WorkerSortOption
import com.example.ui.components.AnimatedHomeMascot
import com.example.ui.components.DirectConnectRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IdVerifiedBadge
import com.example.ui.components.RupeePayPill
import com.example.ui.components.ShopPhotoImage
import com.example.ui.components.ShopVerifiedBadge
import com.example.ui.theme.OffWhiteBackground
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftAmberStar
import com.example.ui.theme.ShiftAmberTint
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftGreenTint
import com.example.ui.theme.ShiftRedTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.ShiftUrgentRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.TurantHeroIceBlue
import com.example.ui.theme.TurantInkBlack
import com.example.util.AdBannerBar
import com.example.util.ImageCompressor

private val JobCardShape = RoundedCornerShape(16.dp)
private val JobCardBannerShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
private val JobBadgeShape = RoundedCornerShape(8.dp)
private val JobButtonShape = RoundedCornerShape(12.dp)
private val JobCardBorder = BorderStroke(1.dp, SlateBorder)
private val DistanceBadgeColor = Color(0xB8000000)

@Composable
fun NearbyWorkScreen(
    userArea: String,
    searchQuery: String,
    curatedFeedState: UiState<CuratedJobsFeed>,
    appliedJobIds: Set<String>,
    selectedFilter: WorkerFeedFilter,
    selectedDistanceFilter: WorkerDistanceFilter,
    selectedSort: WorkerSortOption,
    activeFilterCount: Int,
    hasActiveFilters: Boolean,
    isBusy: Boolean,
    hasMoreJobs: Boolean = false,
    isLoadingMoreJobs: Boolean = false,
    scrollToTopTrigger: Int = 0,
    onSearchQueryChange: (String) -> Unit,
    onToggleWorkTypeFilter: (WorkerFeedFilter) -> Unit,
    onSelectDistanceFilter: (WorkerDistanceFilter) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onResetFilters: () -> Unit,
    onLoadMoreJobs: () -> Unit = {},
    onOpenJobDetail: (JobPosting) -> Unit = {},
    onApplyJob: (JobPosting) -> Unit
) {
    val strings = LocalStrings.current
    val area = userArea.ifBlank { "Wellesley Ganj" }
    val listState = rememberLazyListState()

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val shouldLoadMore by remember(hasMoreJobs, isLoadingMoreJobs) {
        derivedStateOf {
            if (!hasMoreJobs || isLoadingMoreJobs) return@derivedStateOf false
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 4 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMoreJobs()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhiteCard),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            when (curatedFeedState) {
                is UiState.Loading -> {
                    MascotSearchHeroSection(
                        area = area,
                        searchQuery = searchQuery,
                        activeFilterCount = activeFilterCount,
                        onSearchQueryChange = onSearchQueryChange,
                        onOpenLocationPicker = onOpenLocationPicker,
                        onOpenFilterSheet = onOpenFilterSheet
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ShiftRoyalBlue)
                    }
                }
                is UiState.Error -> {
                    MascotSearchHeroSection(
                        area = area,
                        searchQuery = searchQuery,
                        activeFilterCount = activeFilterCount,
                        onSearchQueryChange = onSearchQueryChange,
                        onOpenLocationPicker = onOpenLocationPicker,
                        onOpenFilterSheet = onOpenFilterSheet
                    )
                    Box(modifier = Modifier.padding(14.dp)) {
                        EmptyStateCard(
                            title = "Could not load nearby work",
                            subtitle = curatedFeedState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val feed = curatedFeedState.data
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        item(key = "mascot_hero", contentType = "hero") {
                            MascotSearchHeroSection(
                                area = area,
                                searchQuery = searchQuery,
                                activeFilterCount = activeFilterCount,
                                onSearchQueryChange = onSearchQueryChange,
                                onOpenLocationPicker = onOpenLocationPicker,
                                onOpenFilterSheet = onOpenFilterSheet
                            )
                        }

                        item(key = "quick_filter_row", contentType = "filter_row") {
                            CompactFeedFilterRow(
                                selectedFilter = selectedFilter,
                                selectedDistanceFilter = selectedDistanceFilter,
                                selectedSort = selectedSort,
                                activeFilterCount = activeFilterCount,
                                onToggleWorkTypeFilter = onToggleWorkTypeFilter,
                                onSelectDistanceFilter = onSelectDistanceFilter,
                                onOpenFilterSheet = onOpenFilterSheet,
                                onOpenSortSheet = onOpenSortSheet
                            )
                        }

                        if (feed.allFilteredJobs.isEmpty()) {
                            item(key = "empty_state", contentType = "empty_state") {
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    EmptyStateCard(
                                        title = strings.noMatchingShiftsTitle,
                                        subtitle = if (hasActiveFilters) {
                                            strings.noMatchingShiftsFilterSubtitle
                                        } else {
                                            "${strings.noMatchingShiftsAreaSubtitle} ($area)"
                                        },
                                        actionLabel = if (hasActiveFilters) strings.resetButton else null,
                                        onAction = if (hasActiveFilters) onResetFilters else null
                                    )
                                }
                            }
                        } else {
                            items(
                                items = feed.allFilteredJobs,
                                key = { job -> job.id },
                                contentType = { "job_card" }
                            ) { job ->
                                val isApplied = appliedJobIds.contains(job.id)
                                val onApplyClick = remember(job.id) { { onApplyJob(job) } }
                                val onCardTap = remember(job.id) { { onOpenJobDetail(job) } }
                                Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                    WorkerJobCard(
                                        job = job,
                                        isApplied = isApplied,
                                        isBusy = isBusy,
                                        onCardClick = onCardTap,
                                        onApply = onApplyClick
                                    )
                                }
                            }

                            if (isLoadingMoreJobs || hasMoreJobs) {
                                item(key = "pagination_footer", contentType = "pagination_footer") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isLoadingMoreJobs) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = ShiftRoyalBlue
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = strings.loadingMoreJobs,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mounted once outside LazyColumn so AdView is never recreated while scrolling
                    AdBannerBar()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PureWhiteCard)
                            .navigationBarsPadding()
                            .height(72.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MascotSearchHeroSection(
    area: String,
    searchQuery: String,
    activeFilterCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenFilterSheet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TurantHeroIceBlue, Color(0xFFF8FBFF), PureWhiteCard)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
                .padding(horizontal = 14.dp)
        ) {
            // Top-right clickable location indicator: "Mirzapur, <area>"
            Surface(
                onClick = onOpenLocationPicker,
                shape = RoundedCornerShape(12.dp),
                color = PureWhiteCard.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp)
                    .testTag("hero_location_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Change location",
                        tint = ShiftRoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        val strings = LocalStrings.current
                        Text(
                            text = strings.cityMirzapurPrefix,
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateTextPrimary,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = area,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = ShiftRoyalBlue,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Animated red round cartoon mascot looking toward the search pill
            AnimatedHomeMascot(
                lookAtSearch = true,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 2.dp)
                    .size(width = 166.dp, height = 184.dp)
            )

            // Lightweight flat-bordered "Search your job" pill (no shadow overdraw)
            val strings = LocalStrings.current
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.5.dp, TurantInkBlack),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 26.dp, end = 4.dp)
                    .fillMaxWidth(0.64f)
                    .height(48.dp)
            ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = strings.searchYourJobHint,
                                    fontSize = 14.5.sp,
                                    lineHeight = 19.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = TurantInkBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 14.5.sp,
                                    color = TurantInkBlack,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(ShiftRoyalBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hero_search_input")
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = SlateTextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onSearchQueryChange("") }
                                    .testTag("clear_search_button")
                            )
                        }

                        // Compact filter trigger inside the search pill
                        Box(contentAlignment = Alignment.TopEnd) {
                            Surface(
                                onClick = onOpenFilterSheet,
                                shape = CircleShape,
                                color = if (activeFilterCount > 0) ShiftBlueTint else OffWhiteBackground,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("hero_filter_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Filter jobs",
                                        tint = if (activeFilterCount > 0) ShiftRoyalBlue else TurantInkBlack,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(ShiftRoyalBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$activeFilterCount",
                                        fontSize = 9.sp,
                                        lineHeight = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

        // Gentle scalloped wave divider above feed using reused Paths
        val wavePath = remember { Path() }
        val innerWhitePath = remember { Path() }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val w = size.width
            val h = size.height
            val waves = 9
            val step = w / waves
            wavePath.reset()
            wavePath.apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.45f)
                for (i in 0 until waves) {
                    val x0 = i * step
                    val xMid = x0 + step * 0.5f
                    val x1 = x0 + step
                    val ctrlY = if (i % 2 == 0) 0f else h * 0.9f
                    quadraticTo(xMid, ctrlY, x1, h * 0.45f)
                }
                lineTo(w, h)
                close()
            }
            drawPath(wavePath, color = Color(0xFFE9ECEF))

            innerWhitePath.reset()
            innerWhitePath.apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.72f)
                for (i in 0 until waves) {
                    val x0 = i * step
                    val xMid = x0 + step * 0.5f
                    val x1 = x0 + step
                    val ctrlY = if (i % 2 == 0) h * 0.35f else h * 1.05f
                    quadraticTo(xMid, ctrlY, x1, h * 0.72f)
                }
                lineTo(w, h)
                close()
            }
            drawPath(innerWhitePath, color = PureWhiteCard)
        }
    }
}

@Composable
private fun CompactFeedFilterRow(
    selectedFilter: WorkerFeedFilter,
    selectedDistanceFilter: WorkerDistanceFilter,
    selectedSort: WorkerSortOption,
    activeFilterCount: Int,
    onToggleWorkTypeFilter: (WorkerFeedFilter) -> Unit,
    onSelectDistanceFilter: (WorkerDistanceFilter) -> Unit,
    onOpenFilterSheet: () -> Unit,
    onOpenSortSheet: () -> Unit
) {
    val strings = LocalStrings.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        items(
            items = WorkerDistanceFilter.entries,
            key = { dist -> "dist_${dist.name}" }
        ) { distFilter ->
            val selected = selectedDistanceFilter == distFilter
            Surface(
                onClick = { onSelectDistanceFilter(distFilter) },
                shape = RoundedCornerShape(100.dp),
                color = if (selected) ShiftBlueTint else PureWhiteCard,
                border = BorderStroke(1.dp, if (selected) ShiftRoyalBlue else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("distance_chip_${distFilter.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (distFilter == WorkerDistanceFilter.NEAREST) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = if (selected) ShiftRoyalBlue else SlateTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = strings.distanceFilterLabel(distFilter),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) ShiftRoyalBlue else SlateTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(key = "filter_all") {
            val selected = selectedFilter == WorkerFeedFilter.ALL
            Surface(
                onClick = { onToggleWorkTypeFilter(WorkerFeedFilter.ALL) },
                shape = RoundedCornerShape(100.dp),
                color = if (selected) TurantInkBlack else OffWhiteBackground,
                border = BorderStroke(1.dp, if (selected) TurantInkBlack else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("chip_all")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.allWorkLabel,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else SlateTextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        item(key = "filter_one_day") {
            val selected = selectedFilter == WorkerFeedFilter.ONE_DAY
            Surface(
                onClick = { onToggleWorkTypeFilter(WorkerFeedFilter.ONE_DAY) },
                shape = RoundedCornerShape(100.dp),
                color = if (selected) ShiftRedTint else PureWhiteCard,
                border = BorderStroke(1.dp, if (selected) ShiftUrgentRed else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("chip_one_day")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = ShiftUrgentRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.oneDayCashLabel,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) ShiftUrgentRed else SlateTextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        item(key = "filter_monthly") {
            val selected = selectedFilter == WorkerFeedFilter.MONTHLY ||
                selectedFilter == WorkerFeedFilter.SPECIFIC_MONTH
            Surface(
                onClick = { onToggleWorkTypeFilter(WorkerFeedFilter.MONTHLY) },
                shape = RoundedCornerShape(100.dp),
                color = if (selected) ShiftBlueTint else PureWhiteCard,
                border = BorderStroke(1.dp, if (selected) ShiftRoyalBlue else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("chip_monthly")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.monthlyLabel,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) ShiftRoyalBlue else SlateTextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        item(key = "filter_10k_15k") {
            val selected = selectedFilter == WorkerFeedFilter.MONTHLY_10K_15K
            Surface(
                onClick = { onToggleWorkTypeFilter(WorkerFeedFilter.MONTHLY_10K_15K) },
                shape = RoundedCornerShape(100.dp),
                color = if (selected) ShiftGreenTint else PureWhiteCard,
                border = BorderStroke(1.dp, if (selected) ShiftEmeraldGreen else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("chip_10k_15k")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.monthly10k15kLabel,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) ShiftEmeraldGreen else SlateTextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        item(key = "filter_sort") {
            val isCustomSort = selectedSort != WorkerSortOption.NEAREST
            Surface(
                onClick = onOpenSortSheet,
                shape = RoundedCornerShape(100.dp),
                color = if (isCustomSort) ShiftBlueTint else PureWhiteCard,
                border = BorderStroke(1.dp, if (isCustomSort) ShiftRoyalBlue else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("chip_sort")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = strings.sortLabel,
                        tint = if (isCustomSort) ShiftRoyalBlue else SlateTextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isCustomSort) strings.sortOptionLabel(selectedSort) else strings.sortLabel,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCustomSort) ShiftRoyalBlue else SlateTextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        item(key = "filter_more") {
            Surface(
                onClick = onOpenFilterSheet,
                shape = RoundedCornerShape(100.dp),
                color = if (activeFilterCount > 0) ShiftBlueTint else PureWhiteCard,
                border = BorderStroke(1.dp, if (activeFilterCount > 0) ShiftRoyalBlue else SlateBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp)
                    .testTag("chip_more_filters")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = strings.skillsLabel,
                        tint = if (activeFilterCount > 0) ShiftRoyalBlue else SlateTextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (activeFilterCount > 0) "${strings.filtersPrefix} ($activeFilterCount)" else strings.skillsLabel,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeFilterCount > 0) ShiftRoyalBlue else SlateTextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun WorkerJobCard(
    job: JobPosting,
    isApplied: Boolean,
    isBusy: Boolean,
    onCardClick: () -> Unit = {},
    onApply: () -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalAppLanguage.current
    val context = LocalContext.current
    val rolesChoices = remember(currentLanguage) { TurantChoices.roles(currentLanguage) }
    val localizedRoleTitle = remember(job.title, rolesChoices) {
        TurantChoices.displayForCanonical(rolesChoices, job.title)
    }
    Card(
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("job_card_${job.id}"),
        shape = JobCardShape,
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = JobCardBorder
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Prominent Full-Width High-Clarity Shopfront Banner (180.dp height + ContentScale.Crop)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                val photoCacheKey = remember(job.id, job.shopPhotoBase64.length, job.shopPhotoBase64.hashCode()) {
                    ImageCompressor.jobPhotoCacheKey(job.id, job.shopPhotoBase64)
                }
                ShopPhotoImage(
                    base64 = job.shopPhotoBase64,
                    contentDescription = "Shopfront photo of ${job.businessName}",
                    cacheKey = photoCacheKey,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(JobCardBannerShape)
                )

                val badgeLabel = strings.hireTypeBadgeLabel(job.hireType)
                val badgeColor = when (job.hireType) {
                    "one_day" -> ShiftUrgentRed
                    "fixed_month" -> ShiftRoyalBlue
                    else -> ShiftEmeraldGreen
                }
                Surface(
                    shape = JobBadgeShape,
                    color = badgeColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (job.spotsLeft == 1) {
                        Surface(
                            shape = JobBadgeShape,
                            color = ShiftRedTint
                        ) {
                            Text(
                                text = strings.oneSpotLeftLabel,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = ShiftUrgentRed,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = JobBadgeShape,
                        color = DistanceBadgeColor
                    ) {
                        Text(
                            text = job.distanceKm,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = localizedRoleTitle,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = SlateTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = ShiftRoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = job.businessName,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        color = Color(0xFF334155),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ShopVerifiedBadge()
                }

                RupeePayPill(
                    payAmount = job.payAmount,
                    payUnit = job.payUnit,
                    hireType = job.hireType
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = SlateTextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    val contractSuffix = if (job.hireType == "fixed_month" && job.durationMonths != null) {
                        " • ${job.durationMonths}M"
                    } else ""
                    Text(
                        text = "${job.date} • ${job.shiftTiming}$contractSuffix",
                        fontSize = 12.5.sp,
                        color = SlateTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = SlateTextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = job.landmark,
                        fontSize = 12.5.sp,
                        color = SlateTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onApply,
                    enabled = !isApplied && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApplied) ShiftGreenTint else ShiftRoyalBlue,
                        contentColor = if (isApplied) ShiftEmeraldGreen else Color.White,
                        disabledContainerColor = ShiftGreenTint,
                        disabledContentColor = ShiftEmeraldGreen
                    ),
                    shape = JobButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("apply_button_${job.id}")
                ) {
                    if (isApplied) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = strings.appliedCheck,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.appliedCheck,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = strings.applyFree,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val inquiryMessage = remember(localizedRoleTitle, job.businessName, strings.whatsappJobInquiryTemplate) {
                    strings.buildWhatsAppInquiryMessage(
                        role = localizedRoleTitle,
                        shopName = job.businessName
                    )
                }
                DirectConnectRow(
                    phone = job.employerPhone,
                    whatsappMessage = inquiryMessage,
                    context = context,
                    callLabel = strings.callButtonLabel,
                    whatsappLabel = strings.whatsappLabel,
                    noContactPrompt = strings.noContactPromptInCard,
                    callTestTag = "job_card_call_button_${job.id}",
                    whatsappTestTag = "job_card_whatsapp_button_${job.id}"
                )
            }
        }
    }
}

@Composable
fun UrgentAndMyShiftsScreen(
    urgentJobsState: UiState<CuratedJobsFeed>,
    applicationsState: UiState<List<JobApplication>>,
    appliedJobIds: Set<String>,
    isBusy: Boolean,
    onOpenJobDetail: (JobPosting) -> Unit = {},
    onApplyJob: (JobPosting) -> Unit,
    onConfirmMorningCheckIn: (String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Urgent 1-Day, 1 = My Shifts

    val urgentJobs = (urgentJobsState as? UiState.Success)?.data?.urgentShifts.orEmpty()
    val myApplications = (applicationsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Segmented Switcher between Urgent 1-Day Shifts and My Shifts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PureWhiteCard)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { selectedSegment = 0 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedSegment == 0) ShiftRedTint else OffWhiteBackground,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selectedSegment == 0) ShiftUrgentRed else SlateBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("segment_urgent_shifts")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (selectedSegment == 0) ShiftUrgentRed else SlateTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${strings.urgent1DayTab} (${urgentJobs.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedSegment == 0) ShiftUrgentRed else SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = { selectedSegment = 1 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedSegment == 1) ShiftBlueTint else OffWhiteBackground,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selectedSegment == 1) ShiftRoyalBlue else SlateBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("segment_my_shifts")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${strings.myShiftsTab} (${myApplications.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedSegment == 1) ShiftRoyalBlue else SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (selectedSegment == 0) {
                when (urgentJobsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ShiftUrgentRed)
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = strings.noUrgentShiftsTitle,
                                subtitle = urgentJobsState.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (urgentJobs.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    title = strings.noUrgentShiftsTitle,
                                    subtitle = strings.noUrgentShiftsSubtitle
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = urgentJobs,
                                    key = { it.id },
                                    contentType = { "job_card" }
                                ) { job ->
                                    val isApplied = appliedJobIds.contains(job.id)
                                    val onApplyClick = remember(job.id) { { onApplyJob(job) } }
                                    val onCardTap = remember(job.id) { { onOpenJobDetail(job) } }
                                    WorkerJobCard(
                                        job = job,
                                        isApplied = isApplied,
                                        isBusy = isBusy,
                                        onCardClick = onCardTap,
                                        onApply = onApplyClick
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                when (applicationsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ShiftRoyalBlue)
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = strings.noShiftsAppliedTitle,
                                subtitle = applicationsState.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (myApplications.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    title = strings.noShiftsAppliedTitle,
                                    subtitle = strings.noShiftsAppliedSubtitle
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = myApplications,
                                    key = { it.id },
                                    contentType = { "application_card" }
                                ) { app ->
                                    Card(
                                        shape = JobCardShape,
                                        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        border = JobCardBorder
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = app.jobTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                ShiftStatusPill(app.status)
                                            }

                                            Text(
                                                text = "${app.businessName} • ${app.landmark}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SlateTextSecondary
                                            )

                                            RupeePayPill(
                                                payAmount = app.payAmount,
                                                payUnit = app.payUnit,
                                                hireType = app.hireType
                                            )

                                            Text(
                                                text = "${app.date} • ${app.shiftTiming}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateTextSecondary
                                            )

                                            if (app.status == "accepted" && app.hireType == "one_day") {
                                                Button(
                                                    onClick = { onConfirmMorningCheckIn(app.id) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = ShiftRoyalBlue,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("morning_checkin_${app.id}")
                                                ) {
                                                    Text(
                                                        text = strings.confirmMorningCheckIn,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            if (app.contactUnlocked || app.status == "accepted" || app.status == "confirmed_morning") {
                                                DirectConnectRow(
                                                    phone = app.employerPhone,
                                                    whatsappMessage = "Namaste! I am ${app.workerName} from TurantStaff, confirming my ${app.jobTitle} shift at ${app.businessName} (${app.date}).",
                                                    context = context
                                                )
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
    }
}

@Composable
private fun ShiftStatusPill(status: String) {
    val (label, bg, fg) = when (status) {
        "accepted" -> Triple("Accepted ✓", ShiftGreenTint, ShiftEmeraldGreen)
        "confirmed_morning" -> Triple("Confirmed Coming ✓", ShiftGreenTint, ShiftEmeraldGreen)
        "completed" -> Triple("Completed", ShiftBlueTint, ShiftRoyalBlue)
        else -> Triple("Applied • Waiting", ShiftAmberTint, Color(0xFFB45309))
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkerProfileAndSettingsScreen(
    user: UserProfile?,
    workerProfile: WorkerProfile?,
    isBusy: Boolean,
    onSaveProfile: (
        name: String,
        area: String,
        phone: String,
        skills: List<String>,
        dailyPay: Int,
        monthlyPay: Int,
        availableToday: Boolean
    ) -> Unit,
    onToggleAvailableToday: (Boolean) -> Unit,
    onSwitchToEmployer: () -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val allSkills = listOf("Packing", "Delivery", "Shop Helper", "Telecalling", "Counter Staff")
    var name by remember(user?.name) { mutableStateOf(user?.name.orEmpty()) }
    var area by remember(user?.area) { mutableStateOf(user?.area ?: "Wellesley Ganj") }
    var phone by remember(user?.phone) { mutableStateOf(user?.phone.orEmpty()) }
    var selectedSkills by remember(workerProfile?.skills) {
        mutableStateOf(workerProfile?.skills ?: listOf("Shop Helper", "Packing"))
    }
    var dailyPayText by remember(workerProfile?.expectedDailyPay) {
        mutableStateOf((workerProfile?.expectedDailyPay ?: 550).toString())
    }
    var monthlyPayText by remember(workerProfile?.expectedMonthlyPay) {
        mutableStateOf((workerProfile?.expectedMonthlyPay ?: 12500).toString())
    }
    val availableToday = workerProfile?.availableToday ?: true
    val reliability = workerProfile?.reliabilityScore ?: 4.9

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Trust & Reliability Summary Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = user?.name?.ifBlank { "TurantStaff Worker" } ?: "TurantStaff Worker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IdVerifiedBadge()
                        Surface(shape = RoundedCornerShape(6.dp), color = ShiftAmberTint) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Reliability score",
                                    tint = ShiftAmberStar,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$reliability ★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                }
            }

            // Editable Worker Details & Skills Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.workerDetailsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.fullNameRequired) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ShiftRoyalBlue,
                            unfocusedBorderColor = SlateBorder,
                            focusedLabelColor = ShiftRoyalBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text(strings.neighborhoodArea) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ShiftRoyalBlue,
                            unfocusedBorderColor = SlateBorder,
                            focusedLabelColor = ShiftRoyalBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.mobileInputLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ShiftRoyalBlue,
                            unfocusedBorderColor = SlateBorder,
                            focusedLabelColor = ShiftRoyalBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = strings.yourSkillsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = SlateTextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allSkills.forEach { skill ->
                            val isSelected = selectedSkills.contains(skill)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedSkills = if (isSelected) {
                                        selectedSkills - skill
                                    } else {
                                        selectedSkills + skill
                                    }
                                },
                                label = { Text(skill) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ShiftEmeraldGreen,
                                    selectedLabelColor = Color.White,
                                    containerColor = PureWhiteCard,
                                    labelColor = SlateTextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = SlateBorder
                                ),
                                modifier = Modifier.testTag("skill_chip_${skill.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = dailyPayText,
                            onValueChange = { dailyPayText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(strings.expectedPerDayLabel) },
                            prefix = { Text("₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ShiftRoyalBlue,
                                unfocusedBorderColor = SlateBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = monthlyPayText,
                            onValueChange = { monthlyPayText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(strings.expectedPerMonthLabel) },
                            prefix = { Text("₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ShiftRoyalBlue,
                                unfocusedBorderColor = SlateBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                name.ifBlank { "TurantStaff Worker" },
                                area.ifBlank { "Wellesley Ganj" },
                                phone,
                                selectedSkills,
                                dailyPayText.toIntOrNull() ?: 550,
                                monthlyPayText.toIntOrNull() ?: 12500,
                                availableToday
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShiftRoyalBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("save_worker_profile_button")
                    ) {
                        Text(strings.saveWorkerProfile, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Available Today Toggle Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.availableTodayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = strings.availableTodayDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )
                    }
                    Switch(
                        checked = availableToday,
                        onCheckedChange = onToggleAvailableToday,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ShiftEmeraldGreen
                        ),
                        modifier = Modifier.testTag("settings_available_today_switch")
                    )
                }
            }

            // Switch Mode (Worker / Employer) exclusively in Profile & Settings
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.accountModeWorker,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = strings.switchToEmployerDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                    OutlinedButton(
                        onClick = onSwitchToEmployer,
                        border = BorderStroke(1.5.dp, ShiftRoyalBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_switch_role_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = ShiftRoyalBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.switchToEmployerButton,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.dp, ShiftUrgentRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("worker_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ShiftUrgentRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.logoutLabel, color = ShiftUrgentRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    user: UserProfile?,
    workerProfile: WorkerProfile?,
    isEmployer: Boolean,
    onToggleAvailableToday: (Boolean) -> Unit,
    onSwitchRole: () -> Unit,
    onLogout: () -> Unit
) {
    val availableToday = workerProfile?.availableToday ?: true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user?.name?.ifBlank { "TurantStaff User" } ?: "TurantStaff User",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    if (!user?.phone.isNullOrBlank()) {
                        Text(
                            text = user.phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateTextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isEmployer) ShiftBlueTint else ShiftGreenTint
                    ) {
                        Text(
                            text = if (isEmployer) "Active Mode: Employer" else "Active Mode: Worker",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isEmployer) ShiftRoyalBlue else ShiftEmeraldGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Account Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = if (isEmployer) {
                            "Want to find 1-day shifts or monthly jobs nearby? Switch to Worker mode anytime."
                        } else {
                            "Need staff for your shop or business? Switch to Employer mode to post work in 30 seconds."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                    val switchAccent = if (isEmployer) ShiftEmeraldGreen else ShiftRoyalBlue
                    OutlinedButton(
                        onClick = onSwitchRole,
                        border = BorderStroke(1.5.dp, switchAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_switch_role_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = switchAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEmployer) "Switch to Worker Mode" else "Switch to Employer Mode",
                            color = switchAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (!isEmployer) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Available Today",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlateTextPrimary
                            )
                            Text(
                                text = "Show nearby shopkeepers that you are ready for urgent 1-day shifts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary
                            )
                        }
                        Switch(
                            checked = availableToday,
                            onCheckedChange = onToggleAvailableToday,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ShiftEmeraldGreen
                            ),
                            modifier = Modifier.testTag("settings_available_today_switch")
                        )
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ShiftBlueTint),
                    border = BorderStroke(1.dp, ShiftRoyalBlue.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = ShiftRoyalBlue,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "2-Hour Backup Replacement Guarantee",
                                style = MaterialTheme.typography.titleSmall,
                                color = ShiftRoyalBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "TurantStaff alerts standby verified local workers automatically if an assigned worker cancels before shift start.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = ShiftEmeraldGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "TurantStaff — Kaam aur Staff — Dono Turant.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "100% free for workers • Compulsory shopfront photos on every listing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.dp, ShiftUrgentRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ShiftUrgentRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout", color = ShiftUrgentRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}
