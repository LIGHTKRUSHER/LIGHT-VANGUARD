package com.lightkrusher.vanguard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.i18n.localizedCategory
import com.lightkrusher.vanguard.i18n.localizedDesc
import com.lightkrusher.vanguard.i18n.localizedTitle
import com.lightkrusher.vanguard.model.TweakItem
import com.lightkrusher.vanguard.model.moduleTagFor
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun TweaksScreen(
    langCode: String,
    strings: UiStrings,
    catalog: List<TweakItem>,
    onToggleTweak: (TweakItem, Boolean) -> Unit,
    onOpenLearnMore: (item: TweakItem, title: String, desc: String) -> Unit
) {
    val colors = LocalVanguardColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val categories = remember(catalog, langCode) {
        val map = LinkedHashMap<String, String>()
        catalog.forEach {
            if (!map.containsKey(it.category)) {
                map[it.category] = it.localizedCategory(langCode)
            }
        }
        map.toList()
    }

    val filtered = remember(catalog, langCode, query, selectedCategory) {
        val q = query.trim().lowercase()
        catalog.filter { item ->
            val catOk = selectedCategory == "ALL" || item.category == selectedCategory
            val title = item.localizedTitle(langCode)
            val desc = item.localizedDesc(langCode)
            catOk && (q.isEmpty() || title.lowercase().contains(q) || desc.lowercase().contains(q))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchHint, fontSize = 13.sp, color = colors.muted) },
            singleLine = true,
            shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.cardBorder,
                focusedContainerColor = Color(0xDB090F1E),
                unfocusedContainerColor = Color(0xDB090F1E),
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryChip(strings.allCategories, selectedCategory == "ALL") {
                selectedCategory = "ALL"
            }
            categories.forEach { (key, label) ->
                CategoryChip(label, selectedCategory == key) {
                    selectedCategory = key
                }
            }
        }

        filtered.forEach { item ->
            val title = item.localizedTitle(langCode)
            val desc = item.localizedDesc(langCode)
            AccentPanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = moduleTagFor(item.titleId),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF041018),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(colors.accent)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
                        Spacer(Modifier.height(2.dp))
                        Text(desc, fontSize = 11.sp, color = colors.muted, lineHeight = 15.sp)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.accent.copy(alpha = 0.12f))
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(7.dp))
                                .clickable { onOpenLearnMore(item, title, desc) }
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = strings.learnMore,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent
                            )
                        }
                    }
                    Switch(
                        checked = item.active,
                        onCheckedChange = { checked -> onToggleTweak(item, checked) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accent,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = LocalVanguardColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (active) colors.accent else Color(0xC7090F1E))
            .border(
                1.dp,
                if (active) colors.accent else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(99.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color(0xFF041018) else colors.muted
        )
    }
}
