package com.northfield.coursebond.ui.components

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.northfield.coursebond.R
import com.northfield.coursebond.data.billing.BillingPlan
import com.northfield.coursebond.data.billing.BillingUiState
import com.northfield.coursebond.ui.theme.MetricMonoStyle

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CourseBondPaywallSheet(
    billingState: BillingUiState,
    onDismiss: () -> Unit,
    onPurchase: (Activity, BillingPlan) -> Unit,
    onRestore: () -> Unit,
    onToggleDebugPreview: (Boolean) -> Unit,
) {
    val activity = LocalContext.current as? Activity

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .semantics { testTagsAsResourceId = true },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .semantics { testTagsAsResourceId = true },
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.outline)
                                .align(Alignment.CenterHorizontally),
                    )
                    PaywallBenefitsHeader(hasPending = billingState.hasPendingPurchase)
                    PaywallPlanCards(
                        billingState = billingState,
                        onSelectPlan = { plan -> activity?.let { onPurchase(it, plan) } },
                    )
                    PaywallFooterActions(onRestore = onRestore, onDismiss = onDismiss)
                    if (billingState.isDebugBuild) {
                        DebugProPreviewBanner(
                            checked = billingState.debugPreviewEnabled,
                            onCheckedChange = onToggleDebugPreview,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PaywallBenefitsHeader(hasPending: Boolean) {
    Text(text = stringResource(R.string.paywall_title), style = MaterialTheme.typography.headlineMedium)
    Text(
        text = stringResource(R.string.paywall_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    PaywallBenefitRow(stringResource(R.string.paywall_benefit_ai))
    PaywallBenefitRow(stringResource(R.string.paywall_benefit_pdf))
    PaywallBenefitRow(stringResource(R.string.paywall_benefit_sync))
    PaywallBenefitRow(stringResource(R.string.paywall_benefit_matrix))
    if (hasPending) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(
                text = stringResource(R.string.paywall_pending_notice),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun PaywallPlanCards(
    billingState: BillingUiState,
    onSelectPlan: (BillingPlan) -> Unit,
) {
    val yearlyPrice =
        billingState.productPrices[BillingPlan.YEARLY.productId] ?: BillingPlan.YEARLY.fallbackPrice
    val monthlyPrice =
        billingState.productPrices[BillingPlan.MONTHLY.productId] ?: BillingPlan.MONTHLY.fallbackPrice
    val lifetimePrice =
        billingState.productPrices[BillingPlan.LIFETIME.productId] ?: BillingPlan.LIFETIME.fallbackPrice

    PlanOptionCard(
        title = stringResource(R.string.plan_yearly_title),
        subtitle = stringResource(R.string.plan_yearly_desc),
        price = yearlyPrice,
        highlighted = true,
        badgeText = stringResource(R.string.plan_best_value),
        tag = "btn_buy_yearly",
        onClick = { onSelectPlan(BillingPlan.YEARLY) },
    )
    PlanOptionCard(
        title = stringResource(R.string.plan_monthly_title),
        subtitle = stringResource(R.string.plan_monthly_desc),
        price = monthlyPrice,
        highlighted = false,
        badgeText = null,
        tag = "btn_buy_monthly",
        onClick = { onSelectPlan(BillingPlan.MONTHLY) },
    )
    PlanOptionCard(
        title = stringResource(R.string.plan_lifetime_title),
        subtitle = stringResource(R.string.plan_lifetime_desc),
        price = lifetimePrice,
        highlighted = false,
        badgeText = null,
        tag = "btn_buy_lifetime",
        onClick = { onSelectPlan(BillingPlan.LIFETIME) },
    )
}

@Composable
private fun PaywallFooterActions(
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_restore_purchases"),
        ) {
            Text(stringResource(R.string.action_restore_purchases))
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_close_paywall"),
        ) {
            Text(stringResource(R.string.action_close))
        }
    }
}

@Composable
private fun DebugProPreviewBanner(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.debug_pro_preview_title),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = stringResource(R.string.debug_pro_preview_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("switch_paywall_debug_pro"),
            )
        }
    }
}

@Composable
private fun PaywallBenefitRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
        )
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    subtitle: String,
    price: String,
    highlighted: Boolean,
    badgeText: String?,
    tag: String,
    onClick: () -> Unit,
) {
    val containerColor =
        if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = if (highlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    if (badgeText != null) {
                        AssistChip(onClick = onClick, label = { Text(badgeText) })
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onClick,
                modifier = Modifier.heightIn(min = 48.dp).testTag(tag),
            ) {
                Text(text = price, style = MetricMonoStyle)
            }
        }
    }
}
