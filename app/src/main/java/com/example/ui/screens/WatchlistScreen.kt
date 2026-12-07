package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.IpoItem
import com.example.ui.IpoPulseUiState
import com.example.ui.theme.LocalFinanceColors

@Composable
fun WatchlistScreen(
    uiState: IpoPulseUiState,
    onIpoClick: (IpoItem) -> Unit,
    onCalculateClick: (IpoItem) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onBrowseLiveFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val watchlisted = uiState.watchlistedIpos

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("watchlist_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "watchlist_header") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SAVED TRACKER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your Watchlist",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Pin IPOs you are tracking or have applied for to monitor live GMP updates and calculate returns quickly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (watchlisted.isEmpty()) {
                item(key = "watchlist_empty") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watchlist_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Empty Watchlist",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .size(28.dp)
                                )
                            }
                            Text(
                                text = "No Watchlisted IPOs Yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap the bookmark icon on any IPO in the Live GMP feed to pin it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onBrowseLiveFeed,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("watchlist_browse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoGraph,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Browse Live GMP")
                            }
                        }
                    }
                }
            } else {
                items(watchlisted, key = { it.id }) { ipo ->
                    IpoGmpCard(
                        ipo = ipo,
                        isWatchlisted = true,
                        onCardClick = { onIpoClick(ipo) },
                        onCalculateClick = { onCalculateClick(ipo) },
                        onToggleWatchlist = { onToggleWatchlist(ipo.id) }
                    )
                }
            }

            item(key = "sebi_guide_card") {
                Spacer(modifier = Modifier.height(6.dp))
                SebiTierGuideCard()
            }
        }
    }
}

@Composable
private fun SebiTierGuideCard() {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "SEBI Tier & GMP Quick Guide",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            GuideItem(
                title = "Retail (RII) — Up to ₹2,00,000",
                body = "When oversubscribed (>1x), every valid retail PAN has equal lottery odds for 1 lot regardless of whether you applied for 1 lot or 13 lots. Applying 1 lot per unique family PAN maximizes allotment chances."
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            GuideItem(
                title = "Small HNI (sHNI) — ₹2,00,001 to ₹10,00,000",
                body = "1/3rd of the NII quota is reserved for sHNI. On oversubscription, lottery allotment awards the minimum sHNI lot block (~₹2L+ worth of shares)."
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            GuideItem(
                title = "Big HNI (bHNI) — Above ₹10,00,000",
                body = "2/3rds of the NII quota is reserved for bHNI. Successful applicants receive at least one minimum sHNI lot block (~₹2L+) when oversubscribed, often with better odds than sHNI."
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            GuideItem(
                title = "Understanding Grey Market Premium (GMP)",
                body = "GMP is the unofficial premium over the issue price band traded before listing. Estimated Listing Price = Cut-off Issue Price + Live GMP. GMP fluctuates dynamically with market sentiment and subscription velocity."
            )
        }
    }
}

@Composable
private fun GuideItem(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
