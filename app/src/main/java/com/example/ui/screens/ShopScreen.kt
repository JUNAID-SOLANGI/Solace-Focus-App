package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanionType
import com.example.data.DecorItem
import com.example.threed.ShopPreviewTarget
import com.example.ui.components.CompanionPreviewCanvas
import com.example.ui.components.DecorPreviewCanvas
import com.example.ui.components.MiniActionPill
import com.example.ui.components.ShopItem3DViewport
import com.example.ui.components.SolaceCard
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceGoldText
import com.example.ui.theme.SolaceInk
import com.example.ui.viewmodel.SolaceUiModel

@Composable
fun ShopScreen(
    model: SolaceUiModel,
    onSelectOrBuyCompanion: (CompanionType) -> Unit,
    onBuyDecor: (DecorItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var inspected by remember(model.profile.companion) {
        mutableStateOf<ShopPreviewTarget>(
            ShopPreviewTarget.Companion(CompanionType.fromId(model.profile.companion))
        )
    }

    val inspectedTitle = when (val t = inspected) {
        is ShopPreviewTarget.Companion -> "${t.type.displayName} (3D Companion)"
        is ShopPreviewTarget.Decor -> "${t.item.displayName} (3D Decor)"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.shop_title),
            style = MaterialTheme.typography.headlineLarge,
            color = SolaceInk,
        )
        Text(
            text = stringResource(R.string.shop_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = SolaceDim,
        )

        Spacer(modifier = Modifier.height(12.dp))

        SolaceCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Your coins",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                    color = SolaceInk,
                )
                Text(
                    text = "\uD83E\uDE99 ${model.coins}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = SolaceGoldText,
                    modifier = Modifier.testTag("shop_coin_balance"),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Interactive 3D Turntable Showcase
        SolaceCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
        ) {
            ShopItem3DViewport(
                target = inspected,
                modifier = Modifier.height(180.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = inspectedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = SolaceInk,
                    modifier = Modifier.weight(1f),
                )
                when (val t = inspected) {
                    is ShopPreviewTarget.Companion -> {
                        val pet = t.type
                        val owned = pet == CompanionType.BUNNY || pet.id in model.profile.ownedItems
                        val active = model.profile.companion == pet.id
                        MiniActionPill(
                            text = when {
                                active -> "With you"
                                owned -> "Choose"
                                else -> "Buy · ${pet.price} \uD83E\uDE99"
                            },
                            enabled = !active && (owned || model.coins >= pet.price),
                            completed = active,
                            onClick = { onSelectOrBuyCompanion(pet) },
                        )
                    }
                    is ShopPreviewTarget.Decor -> {
                        val decor = t.item
                        val owned = decor.id in model.profile.ownedItems
                        MiniActionPill(
                            text = if (owned) "In meadow" else "Buy · ${decor.price} \uD83E\uDE99",
                            enabled = !owned && model.coins >= decor.price,
                            completed = owned,
                            onClick = { onBuyDecor(decor) },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Companions",
            style = MaterialTheme.typography.titleMedium,
            color = SolaceInk,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CompanionType.entries.chunked(2).forEach { rowPets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowPets.forEach { pet ->
                        val owned = pet == CompanionType.BUNNY || pet.id in model.profile.ownedItems
                        val active = model.profile.companion == pet.id
                        SolaceCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(12.dp),
                            onClick = { inspected = ShopPreviewTarget.Companion(pet) },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CompanionPreviewCanvas(
                                    companion = pet,
                                    modifier = Modifier.size(84.dp),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pet.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SolaceInk,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                MiniActionPill(
                                    text = when {
                                        active -> "With you"
                                        owned -> "Choose"
                                        else -> "Buy · ${pet.price} \uD83E\uDE99"
                                    },
                                    enabled = !active && (owned || model.coins >= pet.price),
                                    completed = active,
                                    onClick = {
                                        inspected = ShopPreviewTarget.Companion(pet)
                                        onSelectOrBuyCompanion(pet)
                                    },
                                    modifier = Modifier.testTag("shop_pet_${pet.id}"),
                                )
                            }
                        }
                    }
                    if (rowPets.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Decorations",
            style = MaterialTheme.typography.titleMedium,
            color = SolaceInk,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DecorItem.entries.chunked(2).forEach { rowDecor ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowDecor.forEach { decor ->
                        val owned = decor.id in model.profile.ownedItems
                        SolaceCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(12.dp),
                            onClick = { inspected = ShopPreviewTarget.Decor(decor) },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                DecorPreviewCanvas(
                                    decor = decor,
                                    modifier = Modifier.size(84.dp),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = decor.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SolaceInk,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                MiniActionPill(
                                    text = if (owned) "In your meadow" else "Buy · ${decor.price} \uD83E\uDE99",
                                    enabled = !owned && model.coins >= decor.price,
                                    completed = owned,
                                    onClick = {
                                        inspected = ShopPreviewTarget.Decor(decor)
                                        onBuyDecor(decor)
                                    },
                                    modifier = Modifier.testTag("shop_decor_${decor.id}"),
                                )
                            }
                        }
                    }
                    if (rowDecor.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
