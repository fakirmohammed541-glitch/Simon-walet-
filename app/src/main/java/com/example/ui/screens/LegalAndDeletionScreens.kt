package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.localization.AppStrings
import com.example.ui.components.UiState
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonMintSoft
import com.example.ui.theme.StatusRejectedFg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    strings: AppStrings,
    onBack: () -> Unit
) {
    val body = if (strings.langCode == "ar") {
        """
        سياسة الخصوصية - Simon Wallet

        1. البيانات التي نجمعها:
        • بيانات المصادقة الأساسية عبر Google Sign-In (الاسم المعروض، البريد الإلكتروني، ومعرّف الحساب UID).
        • سجلات النقاط والمعاملات والمهام والإعلانات التي تؤكدها الشبكة الإعلانية أو الإدارة.
        • رموز الإحالة وسجلات التحقق لمنع الاحتيال والتكرار.

        2. كيفية استخدام البيانات:
        • تشغيل المحفظة، التحقق من صحة المهام ومشاهدات Google AdMob، ومعالجة طلبات استبدال المكافآت.
        • حماية الحسابات ومنع الإحالات الوهمية أو التلاعب بالنقاط.

        3. مشاركة البيانات وحمايتها:
        • لا نبيع بياناتك لأي طرف ثالث.
        • تخضع قواعد قاعدة البيانات لعزل صارم بحيث يرى كل مستخدم بياناته فقط.
        • للتواصل بشأن الخصوصية: ${strings.supportEmailAddress}
        """.trimIndent()
    } else {
        """
        Privacy Policy - Simon Wallet

        1. Data We Collect:
        • Basic authentication profile from Google Sign-In (display name, email address, and UID).
        • Points balances, verified transactions, task claims, and ad verification logs.
        • Referral codes and anti-fraud verification records.

        2. How We Use Data:
        • Operating your points wallet, verifying Google AdMob rewarded completions, and fulfilling reward redemptions.
        • Preventing duplicate claims, fake referrals, and unauthorized balance tampering.

        3. Data Protection:
        • We never sell your personal data.
        • Strict per-user database rules isolate user records.
        • Privacy contact: ${strings.supportEmailAddress}
        """.trimIndent()
    }

    LegalDocumentScaffold(
        title = strings.privacyPolicyTitle,
        body = body,
        cancelLabel = strings.cancelLabel,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsScreen(
    strings: AppStrings,
    onBack: () -> Unit
) {
    val body = if (strings.langCode == "ar") {
        """
        الشروط والأحكام - Simon Wallet

        1. طبيعة النقاط والمكافآت:
        • النقاط هي وحدات ولاء ومكافآت داخل التطبيق وتخضع للتحقق والمراجعة قبل أي استبدال.
        • لا يضمن التطبيق تحويلات نقدية تلقائية؛ القيم بالدرهم المغربي (MAD) وطرق التسليم يحددها مدير التطبيق وفق التوفر.

        2. الإعلانات والمهام والإحالات:
        • تُمنح نقاط الإعلانات فقط بعد تأكيد إكمال المشاهدة من شبكة Google AdMob.
        • يُمنع منعاً باتاً استخدام أدوات آلية أو حسابات متعددة أو إحالات وهمية؛ يؤدي ذلك إلى تعليق الحساب.

        3. إنهاء الحساب:
        • يحق للمستخدم طلب حذف حسابه في أي وقت من صفحة «حسابي» أو عبر البريد ${strings.supportEmailAddress}.
        """.trimIndent()
    } else {
        """
        Terms & Conditions - Simon Wallet

        1. Points & Rewards:
        • Points are in-app loyalty units verified before redemption.
        • The app does not promise automatic cash payouts; MAD reward values and delivery methods are configured by the administrator.

        2. Ads, Tasks & Referrals:
        • Ad points are awarded only after network confirmation from Google AdMob.
        • Automated bots, duplicate accounts, or fake referrals result in account suspension.

        3. Termination:
        • Users may request account deletion at any time via Profile or by emailing ${strings.supportEmailAddress}.
        """.trimIndent()
    }

    LegalDocumentScaffold(
        title = strings.termsTitle,
        body = body,
        cancelLabel = strings.cancelLabel,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalDocumentScaffold(
    title: String,
    body: String,
    cancelLabel: String,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = cancelLabel)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDeletionScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    onRequestDeletionInApp: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val alreadyRequested = profile?.accountStatus == "deletion_requested"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.deleteAccountTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("deletion_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancelLabel)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = SimonMintSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.emailLabel}: ${strings.supportEmailAddress}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SimonDarkGreen,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            item {
                DeletionSectionCard(
                    title = strings.deleteInstructionsTitle,
                    body = strings.deleteInstructionsBody
                )
            }
            item {
                DeletionSectionCard(
                    title = strings.dataDeletedTitle,
                    body = strings.dataDeletedBody
                )
            }
            item {
                DeletionSectionCard(
                    title = strings.dataRetainedTitle,
                    body = strings.dataRetainedBody
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRequestDeletionInApp,
                        enabled = !alreadyRequested,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("request_deletion_in_app_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusRejectedFg)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (alreadyRequested) strings.statusDeletionRequested else strings.requestDeletionInAppBtn,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val uid = profile?.userId ?: ""
                            val email = profile?.email ?: ""
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${strings.supportEmailAddress}")
                                putExtra(Intent.EXTRA_SUBJECT, "Simon Wallet - Account Deletion Request")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Account UID: $uid\nRegistered Email: $email\nPlease delete my Simon Wallet account and associated personal data."
                                )
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("send_deletion_email_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Email, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sendDeletionEmailBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletionSectionCard(
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SimonDarkGreen
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
