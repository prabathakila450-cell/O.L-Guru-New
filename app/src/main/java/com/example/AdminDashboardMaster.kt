package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage

/**
 * Top-Right Dedicated Small Circular Admin Badge
 * Strictly visible ONLY when the Admin is logged in.
 */
@Composable
fun AdminTopCornerCircleBadge(
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .testTag("admin_top_right_circle_button")
      .clickable(onClick = onClick)
  ) {
    Surface(
      shape = CircleShape,
      color = Color(0xFF0F172A), // Deep Navy Core
      border = BorderStroke(2.dp, Color(0xFFF59E0B)), // Golden Amber Ring
      shadowElevation = 6.dp,
      modifier = Modifier.size(40.dp)
    ) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.AdminPanelSettings,
          contentDescription = "👑 Admin Dashboard",
          tint = Color(0xFFFBBF24), // Gold
          modifier = Modifier.size(22.dp)
        )
      }
    }

    // Glowing Active Online Dot Indicator
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .size(11.dp)
        .clip(CircleShape)
        .background(Color.White)
        .padding(1.5.dp)
        .clip(CircleShape)
        .background(Color(0xFF10B981)) // Vivid Emerald
    )
  }
}

/**
 * Comprehensive 100% Functional Admin Master Dashboard Dialog
 */
@Composable
fun AdminDashboardMasterDialog(
  registeredUsers: SnapshotStateList<UserAccount>,
  adminBroadcastMessages: SnapshotStateList<AdminBroadcastMessage>,
  stagedContentItems: SnapshotStateList<StagedContentItem>? = null,
  initialFilter: String = "ALL",
  onDismiss: () -> Unit,
  onUsersUpdated: () -> Unit,
  onLogoutAdmin: () -> Unit,
  onPreviewReceipt: (String) -> Unit,
  onPreviewUserReceipt: (UserAccount) -> Unit = { u -> onPreviewReceipt(u.slipImageUri ?: "") },
  onSendBroadcast: (title: String, message: String, priority: BroadcastPriority, targetGrade: String) -> Unit = { _, _, _, _ -> },
  onReleaseAllStaged: () -> Unit = {},
  onOpenStagingDialog: () -> Unit = {},
  onAddNewContentClick: () -> Unit = {}
) {
  val context = LocalContext.current
  val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
  var selectedTab by remember { mutableStateOf(0) } // 0: Users, 1: Broadcast, 2: Content/Drive, 3: Settings

  // User Filter & Search State
  var searchQuery by remember { mutableStateOf("") }
  var userFilterStatus by remember(initialFilter) { mutableStateOf(initialFilter) } // ALL, PENDING, APPROVED, EXPIRED

  // Admin Password Edit State
  var currentAdminPass by remember { mutableStateOf(getAdminMasterPassword(context)) }
  var newAdminPass by remember { mutableStateOf("") }
  var showAdminPassEdit by remember { mutableStateOf(false) }

  // Verified Cloud Internet Wait State
  var cloudWaitVisible by remember { mutableStateOf(false) }
  var cloudWaitIsOffline by remember { mutableStateOf(false) }
  var cloudWaitTitle by remember { mutableStateOf("☁️ Cloud වෙත යවමින්...") }
  var cloudWaitMessage by remember { mutableStateOf("") }
  var activeCloudJob by remember { mutableStateOf<Job?>(null) }
  var cloudErrorAlert by remember { mutableStateOf<Pair<String, String>?>(null) }

  cloudErrorAlert?.let { (errTitle, errMessage) ->
    AlertDialog(
      onDismissRequest = { cloudErrorAlert = null },
      icon = {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = "Cloud Error",
          tint = Color(0xFFDC2626),
          modifier = Modifier.size(28.dp)
        )
      },
      title = {
        Text(
          text = errTitle,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = Color(0xFF991B1B)
        )
      },
      text = {
        Text(
          text = errMessage,
          fontSize = 12.sp,
          color = Color(0xFF334155),
          lineHeight = 17.sp
        )
      },
      confirmButton = {
        Button(
          onClick = { cloudErrorAlert = null },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.testTag("admin_cloud_error_ok_button")
        ) {
          Text("හරි (OK)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      },
      properties = DialogProperties(securePolicy = AppSecurityManager.getSecureFlagPolicy()),
      modifier = Modifier.testTag("admin_cloud_error_dialog")
    )
  }

  fun <T> runVerifiedAdminCloudTask(
    title: String,
    taskBlock: suspend () -> Result<T>,
    onVerifiedSuccess: (T) -> Unit,
    onNonNetworkFailure: (Throwable?) -> Unit = { err ->
      if (CloudAuthManager.isPermissionDeniedError(err)) {
        val detailPath = (err as? CloudAuthManager.CloudDeleteFailureException)?.documentPath
        val pathLine = if (!detailPath.isNullOrBlank()) "\nCloud Path: $detailPath" else ""
        cloudErrorAlert =
          "🚫 Cloud අවසර ප්‍රතික්ෂේප විය (PERMISSION_DENIED)" to
            "Cloud Firestore ආරක්ෂක නීති (Security Rules) මඟින් මෙම ක්‍රියාව ප්‍රතික්ෂේප කර ඇත (PERMISSION_DENIED).$pathLine\n\nවෙනස්කම් සුරැකී නැත."
      }
      Toast.makeText(
        context,
        "⚠️ Cloud ක්‍රියාවලිය අසාර්ථකයි: ${err?.localizedMessage ?: "දෝෂයකි"}",
        Toast.LENGTH_LONG
      ).show()
    }
  ) {
    if (cloudWaitVisible) return
    cloudWaitTitle = title
    cloudWaitIsOffline = !CloudAuthManager.hasProperInternet(context)
    cloudWaitMessage = if (cloudWaitIsOffline) {
      "අන්තර්ජාල සබඳතාව අවශ්‍යයි! නියමිත මට්ටමේ අන්තර්ජාල සබඳතාවක් ලැබෙන තෙක් කැරකෙමින් රැඳී සිටී..."
    } else {
      "Cloud Server සමඟ සම්බන්ධ වී 100% තහවුරු කරමින්..."
    }
    cloudWaitVisible = true
    activeCloudJob = coroutineScope.launch {
      try {
        val result = CloudAuthManager.awaitProperInternetAndRun(
          context = context,
          onStatusUpdate = { waiting, msg ->
            cloudWaitIsOffline = waiting
            cloudWaitMessage = msg
          },
          block = taskBlock
        )
        cloudWaitVisible = false
        result.onSuccess { data ->
          onVerifiedSuccess(data)
        }.onFailure { err ->
          onNonNetworkFailure(err)
        }
      } catch (_: CancellationException) {
        cloudWaitVisible = false
      } catch (t: Throwable) {
        cloudWaitVisible = false
        onNonNetworkFailure(t)
      } finally {
        activeCloudJob = null
      }
    }
  }

  CloudInternetWaitDialog(
    visible = cloudWaitVisible,
    isWaitingForInternet = cloudWaitIsOffline,
    title = cloudWaitTitle,
    statusMessage = cloudWaitMessage,
    onCancel = {
      activeCloudJob?.cancel()
      activeCloudJob = null
      cloudWaitVisible = false
      Toast.makeText(context, "ක්‍රියාවලිය නවත්වන ලදී. Cloud වෙත යොමු නොවුණි.", Toast.LENGTH_SHORT).show()
    }
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      securePolicy = AppSecurityManager.getSecureFlagPolicy()
    )
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.65f))
        .padding(horizontal = 10.dp, vertical = 20.dp),
      contentAlignment = Alignment.Center
    ) {
      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        border = BorderStroke(1.5.dp, Color(0xFFF59E0B)), // Gold Border
        modifier = Modifier
          .fillMaxWidth()
          .fillMaxHeight(0.95f)
      ) {
        Column(
          modifier = Modifier.fillMaxSize()
        ) {
          // ------------------------------------------------------------------
          // 1. TOP HEADER BANNER (Admin Identity & Quick Controls)
          // ------------------------------------------------------------------
          Surface(
            color = Color(0xFF0F172A), // Midnight Navy
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
              ) {
                Surface(
                  shape = CircleShape,
                  color = Color(0xFF1E3A8A),
                  border = BorderStroke(1.5.dp, Color(0xFFFBBF24)),
                  modifier = Modifier.size(44.dp)
                ) {
                  Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.AdminPanelSettings,
                      contentDescription = "Admin",
                      tint = Color(0xFFFBBF24),
                      modifier = Modifier.size(26.dp)
                    )
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "👑 ඇඩ්මින් පාලක මධ්‍යස්ථානය",
                      fontWeight = FontWeight.Bold,
                      fontSize = 15.sp,
                      color = Color.White
                    )
                  }
                  Text(
                    text = "අකිල ප්‍රභාත් දිසානායක • 0772843861 / prabathakila450@gmail.com",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                // Cloud Sync Refresh Button
                OutlinedButton(
                  onClick = {
                    runVerifiedAdminCloudTask(
                      title = "☁️ Cloud දත්ත යාවත්කාලීන කරමින්...",
                      taskBlock = { CloudAuthManager.fetchAllUsersFromCloudStrict(context) },
                      onVerifiedSuccess = { cloudUsers ->
                        cloudUsers.forEach { cloudUser ->
                          val normCloud = CloudAuthManager.normalizePhoneKey(cloudUser.usernameOrPhone)
                          val existingIdx = registeredUsers.indexOfFirst {
                            (cloudUser.cloudDocId.isNotBlank() && it.cloudDocId == cloudUser.cloudDocId) ||
                              (normCloud.isNotBlank() && CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normCloud)
                          }
                          if (existingIdx >= 0) {
                            val local = registeredUsers[existingIdx]
                            registeredUsers[existingIdx] = local.copy(
                              fullName = cloudUser.fullName.ifBlank { local.fullName },
                              password = cloudUser.password.ifBlank { local.password },
                              isApproved = cloudUser.isApproved,
                              approvalTimestamp = cloudUser.approvalTimestamp,
                              paymentStatus = cloudUser.paymentStatus,
                              requestedGradePackage = cloudUser.requestedGradePackage.ifBlank { local.requestedGradePackage },
                              approvedGrades = if (!cloudUser.isApproved) cloudUser.approvedGrades else if (cloudUser.approvedGrades.isNotEmpty()) cloudUser.approvedGrades else local.approvedGrades,
                              boundDeviceId = cloudUser.boundDeviceId,
                              boundDeviceName = cloudUser.boundDeviceName,
                              boundDate = cloudUser.boundDate,
                              slipImageUri = cloudUser.slipImageUri ?: local.slipImageUri,
                              requestDate = cloudUser.requestDate ?: local.requestDate,
                              requestTimestamp = cloudUser.requestTimestamp ?: local.requestTimestamp,
                              cloudDocId = cloudUser.cloudDocId.ifBlank { local.cloudDocId }
                            )
                          } else {
                            registeredUsers.add(cloudUser)
                          }
                        }
                        onUsersUpdated()
                        val pNow = registeredUsers.count { !it.isApproved && !isAuthorizedAdminUser(it.usernameOrPhone) }
                        Toast.makeText(
                          context,
                          "☁️ 100% නිවැරදිව Cloud යාවත්කාලීන විය! අනුමැතියට: $pNow",
                          Toast.LENGTH_SHORT
                        ).show()
                      }
                    )
                  },
                  enabled = !cloudWaitVisible,
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
                  border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier = Modifier.height(32.dp)
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = "Sync Cloud", modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(if (cloudWaitVisible) "..." else "Sync", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Logout Admin Button
                OutlinedButton(
                  onClick = {
                    onLogoutAdmin()
                    onDismiss()
                    Toast.makeText(context, "ඇඩ්මින් ගිණුමෙන් සාර්ථකව ඉවත් විය.", Toast.LENGTH_SHORT).show()
                  },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                  border = BorderStroke(1.dp, Color(0xFFEF4444)),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier = Modifier.height(32.dp)
                ) {
                  Icon(Icons.Default.ExitToApp, contentDescription = "Logout", modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("ඉවත්වන්න", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                  onClick = onDismiss,
                  modifier = Modifier.size(32.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White
                  )
                }
              }
            }
          }

          // ------------------------------------------------------------------
          // 2. SUMMARY KPI STATS ROW
          // ------------------------------------------------------------------
          val cleanDashboardUsers = remember(registeredUsers.toList()) {
            deduplicateUsersAndFilterConvertedInstalls(registeredUsers)
          }
          val totalUsers = cleanDashboardUsers.size
          val installedUsers = cleanDashboardUsers.count { it.isAutoTrackedInstallRecord() }
          val pendingUsers = cleanDashboardUsers.count { it.isPendingApprovalRequest() }
          val approvedUsers = cleanDashboardUsers.count { it.isApproved && !it.isApprovalExpired() && !isAuthorizedAdminUser(it.usernameOrPhone) }
          val expiredUsers = cleanDashboardUsers.count { it.isApprovalExpired() && !isAuthorizedAdminUser(it.usernameOrPhone) }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(0xFFF8FAFC))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            AdminKpiCard(
              title = "මුළු සිසුන්",
              count = "$totalUsers",
              bgColor = Color(0xFFEFF6FF),
              textColor = Color(0xFF1D4ED8),
              onClick = {
                selectedTab = 0
                userFilterStatus = "ALL"
              },
              modifier = Modifier.weight(1f)
            )
            AdminKpiCard(
              title = "ඩවුන්ලෝඩ්",
              count = "$installedUsers",
              bgColor = Color(0xFFE0F2FE),
              textColor = Color(0xFF0284C7),
              onClick = {
                selectedTab = 0
                userFilterStatus = "INSTALLED"
              },
              modifier = Modifier.weight(1f)
            )
            AdminKpiCard(
              title = "අනුමැතියට",
              count = "$pendingUsers",
              bgColor = Color(0xFFFEF2F2),
              textColor = Color(0xFFDC2626),
              onClick = {
                selectedTab = 0
                userFilterStatus = "PENDING"
              },
              modifier = Modifier.weight(1f)
            )
            AdminKpiCard(
              title = "සක්‍රීය",
              count = "$approvedUsers",
              bgColor = Color(0xFFECFDF5),
              textColor = Color(0xFF059669),
              onClick = {
                selectedTab = 0
                userFilterStatus = "APPROVED"
              },
              modifier = Modifier.weight(1f)
            )
            AdminKpiCard(
              title = "අවසන්",
              count = "$expiredUsers",
              bgColor = Color(0xFFFFF1F2),
              textColor = Color(0xFFBE123C),
              onClick = {
                selectedTab = 0
                userFilterStatus = "EXPIRED"
              },
              modifier = Modifier.weight(1f)
            )
          }

          // ------------------------------------------------------------------
          // 3. TABS NAVIGATION BAR
          // ------------------------------------------------------------------
          TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color(0xFFF1F5F9),
            contentColor = Color(0xFF1E3A8A)
          ) {
            Tab(
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              text = { Text("👥 පරිශීලකයින්", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            )
            Tab(
              selected = selectedTab == 1,
              onClick = { selectedTab = 1 },
              text = { Text("📢 නිවේදන", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            )
            Tab(
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              text = { Text("📁 අන්තර්ගත", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            )
            Tab(
              selected = selectedTab == 3,
              onClick = { selectedTab = 3 },
              text = { Text("⚙️ සැකසුම්", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            )
          }

          // ------------------------------------------------------------------
          // 4. TAB CONTENTS
          // ------------------------------------------------------------------
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(12.dp)
          ) {
            when (selectedTab) {
              0 -> {
                // USER MANAGEMENT & APPROVALS TAB
                UserManagementSection(
                  registeredUsers = registeredUsers,
                  searchQuery = searchQuery,
                  onSearchQueryChange = { searchQuery = it },
                  filterStatus = userFilterStatus,
                  onFilterStatusChange = { userFilterStatus = it },
                  onUsersUpdated = onUsersUpdated,
                  onPreviewReceipt = onPreviewReceipt,
                  onPreviewUserReceipt = onPreviewUserReceipt,
                  cloudWaitVisible = cloudWaitVisible,
                  onRunVerifiedCloudTask = { title, taskBlock, onSuccess ->
                    runVerifiedAdminCloudTask(
                      title = title,
                      taskBlock = taskBlock,
                      onVerifiedSuccess = { onSuccess() }
                    )
                  },
                  onDeleteUserWithErrorHandling = { targetUser ->
                    val targetPath = CloudAuthManager.resolvePrimaryDeleteDocumentPath(targetUser)
                    runVerifiedAdminCloudTask(
                      title = "🗑️ ගිණුම Cloud වෙතින් මකාදමමින්...",
                      taskBlock = { CloudAuthManager.deleteUserFromCloudVerified(context, targetUser) },
                      onVerifiedSuccess = {
                        registeredUsers.removeAll { CloudAuthManager.matchesDeletedUserRecord(it, targetUser) }
                        onUsersUpdated()
                        Toast.makeText(context, "${targetUser.fullName} ගිණුම 100% නිවැරදිව මකා දමන ලදී.", Toast.LENGTH_SHORT).show()
                      },
                      onNonNetworkFailure = { err ->
                        val detailPath = (err as? CloudAuthManager.CloudDeleteFailureException)?.documentPath ?: targetPath
                        if (CloudAuthManager.isPermissionDeniedError(err)) {
                          cloudErrorAlert =
                            "🚫 මකාදැමීමට අවසර නොමැත (PERMISSION_DENIED)" to
                              "පරිශීලකයා: ${targetUser.fullName} (${targetUser.usernameOrPhone})\n" +
                              "Cloud Path: $detailPath\n\n" +
                              "Cloud Firestore ආරක්ෂක නීති (Security Rules) මඟින් DELETE ක්‍රියාව ප්‍රතික්ෂේප කර ඇත (PERMISSION_DENIED: Missing or insufficient permissions).\n\n" +
                              "මෙම ගිණුම Cloud දත්ත සමුදායෙන් හෝ ලැයිස්තුවෙන් ඉවත් නොකරන ලදී."
                          Toast.makeText(
                            context,
                            "🚫 PERMISSION_DENIED: Cloud මකාදැමීමට අවසර නැත ($detailPath). ගිණුම ඉවත් නොකරන ලදී.",
                            Toast.LENGTH_LONG
                          ).show()
                        } else {
                          val errMsg = err?.localizedMessage ?: "නොදන්නා දෝෂයකි"
                          cloudErrorAlert =
                            "⚠️ Cloud මකාදැමීම අසාර්ථකයි" to
                              "පරිශීලකයා: ${targetUser.fullName} (${targetUser.usernameOrPhone})\n" +
                              "Cloud Path: $detailPath\n" +
                              "දෝෂය: $errMsg\n\n" +
                              "මෙම ගිණුම ලැයිස්තුවෙන් ඉවත් නොකරන ලදී."
                          Toast.makeText(
                            context,
                            "⚠️ මකාදැමීම අසාර්ථකයි ($errMsg). ගිණුම ඉවත් නොකරන ලදී.",
                            Toast.LENGTH_LONG
                          ).show()
                        }
                      }
                    )
                  }
                )
              }
              1 -> {
                // BROADCAST ANNOUNCEMENTS TAB
                AdminBroadcastSection(
                  adminBroadcastMessages = adminBroadcastMessages,
                  onSendBroadcast = onSendBroadcast
                )
              }
              2 -> {
                // CONTENT & GOOGLE DRIVE PDF HUB TAB
                AdminContentHubSection(
                  stagedContentItems = stagedContentItems,
                  onReleaseAllStaged = onReleaseAllStaged,
                  onOpenStagingDialog = onOpenStagingDialog,
                  onAddNewContentClick = onAddNewContentClick
                )
              }
              3 -> {
                // ADMIN SECURITY & SETTINGS TAB
                AdminSettingsSection(
                  currentPassword = currentAdminPass,
                  onPasswordChanged = { newPass ->
                    saveAdminMasterPassword(context, newPass)
                    currentAdminPass = newPass
                    // Update admin users in registeredUsers list
                    for (i in 0 until registeredUsers.size) {
                      val u = registeredUsers[i]
                      if (isAuthorizedAdminUser(u.usernameOrPhone)) {
                        registeredUsers[i] = u.copy(password = newPass)
                      }
                    }
                    onUsersUpdated()
                    Toast.makeText(context, "✅ ඇඩ්මින් මුරපදය සාර්ථකව වෙනස් විය!", Toast.LENGTH_SHORT).show()
                  }
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * KPI Metric Card
 */
@Composable
private fun AdminKpiCard(
  title: String,
  count: String,
  bgColor: Color,
  textColor: Color,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bgColor,
    onClick = { onClick?.invoke() },
    enabled = onClick != null,
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = count,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        color = textColor
      )
      Text(
        text = title,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Medium,
        color = textColor.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * USER MANAGEMENT & APPROVALS SECTION
 */
@Composable
private fun UserManagementSection(
  registeredUsers: SnapshotStateList<UserAccount>,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  filterStatus: String,
  onFilterStatusChange: (String) -> Unit,
  onUsersUpdated: () -> Unit,
  onPreviewReceipt: (String) -> Unit,
  onPreviewUserReceipt: (UserAccount) -> Unit,
  cloudWaitVisible: Boolean,
  onRunVerifiedCloudTask: (
    title: String,
    taskBlock: suspend () -> Result<Unit>,
    onVerifiedSuccess: () -> Unit
  ) -> Unit,
  onDeleteUserWithErrorHandling: (UserAccount) -> Unit = {}
) {
  val context = LocalContext.current
  val isCloudReady = remember { CloudAuthManager.isCloudAvailable(context) }
  var showManualApproveDialog by remember { mutableStateOf(false) }

  val cleanUsers = remember(registeredUsers.toList()) {
    deduplicateUsersAndFilterConvertedInstalls(registeredUsers)
  }

  val pCount = remember(cleanUsers) {
    cleanUsers.count { it.isPendingApprovalRequest() }
  }

  // Filtered and Priority-Sorted list (Real Pending Requests ALWAYS at the very top!)
  val filteredList = remember(cleanUsers, searchQuery, filterStatus) {
    cleanUsers.filter { user ->
      val matchesSearch = searchQuery.isBlank() ||
        user.fullName.contains(searchQuery, ignoreCase = true) ||
        user.usernameOrPhone.contains(searchQuery, ignoreCase = true) ||
        user.school.contains(searchQuery, ignoreCase = true) ||
        user.requestedGradePackage.contains(searchQuery, ignoreCase = true)

      val matchesFilter = when (filterStatus) {
        "INSTALLED" -> user.isAutoTrackedInstallRecord()
        "PENDING" -> user.isPendingApprovalRequest()
        "APPROVED" -> user.isApproved && !user.isApprovalExpired() && !isAuthorizedAdminUser(user.usernameOrPhone)
        "EXPIRED" -> user.isApprovalExpired() && !isAuthorizedAdminUser(user.usernameOrPhone)
        else -> true
      }

      matchesSearch && matchesFilter
    }.sortedWith(
      compareBy(
        // Priority 0: Real Pending approval students (ALWAYS at the TOP of screen!)
        // Priority 1: Expired students
        // Priority 2: Auto-tracked Downloaded / First Open users
        // Priority 3: Approved active students
        // Priority 4: Admins placed at bottom of student list
        { user ->
          if (user.isPendingApprovalRequest()) 0
          else if (user.isApprovalExpired() && !isAuthorizedAdminUser(user.usernameOrPhone)) 1
          else if (user.isAutoTrackedInstallRecord()) 2
          else if (user.isApproved && !isAuthorizedAdminUser(user.usernameOrPhone)) 3
          else 4
        },
        // Priority 1: Within each group, newest request timestamp first
        { user -> -(user.requestTimestamp ?: 0L) }
      )
    ).distinctBy { "${CloudAuthManager.normalizePhoneKey(it.usernameOrPhone)}_${it.id}" }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(bottom = 24.dp)
  ) {
    if (!isCloudReady) {
      item(key = "admin_cloud_warning") {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFFFEF2F2),
          border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "⚠️ මෙම APK ගොනුව තුළ Firebase Cloud (google-services.json) සක්‍රීය නැත! වෙනත් දුරකථනවල ඉල්ලීම් Cloud හරහා ලැබීමට google-services.json සහිතව APK එක Build කළ යුතුය.",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF991B1B),
            modifier = Modifier.padding(10.dp)
          )
        }
      }
    }

    // 0. Quick Add & Approve Student Button (for WhatsApp / Phone requests)
    item(key = "admin_manual_approve_btn") {
      Button(
        onClick = { showManualApproveDialog = true },
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(40.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Student", modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "➕ දුරකථන අංකයකින් ශිෂ්‍යයෙකු එක් කර අනුමත කරන්න (WhatsApp / Manual)",
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }

    // 1. Search Bar item (Fully scrollable)
    item(key = "admin_search_bar") {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        label = { Text("නම, දුරකථන අංකය හෝ Email සොයන්න...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF64748B)) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color(0xFF64748B))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("admin_user_search_field")
      )
    }

    // 2. Filter Chips item (Horizontally Scrollable inside vertical scroll)
    item(key = "admin_filter_chips") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        FilterChip(
          selected = filterStatus == "ALL",
          onClick = { onFilterStatusChange("ALL") },
          label = { Text("සියල්ල (${cleanUsers.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF1E3A8A),
            selectedLabelColor = Color.White
          )
        )
        FilterChip(
          selected = filterStatus == "INSTALLED",
          onClick = { onFilterStatusChange("INSTALLED") },
          label = {
            val instCount = cleanUsers.count { it.isAutoTrackedInstallRecord() }
            Text("📲 ඩවුන්ලෝඩ් ($instCount)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF0284C7),
            selectedLabelColor = Color.White
          )
        )
        FilterChip(
          selected = filterStatus == "PENDING",
          onClick = { onFilterStatusChange("PENDING") },
          label = {
            Text("⏳ අනුමැතියට ($pCount)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFFDC2626),
            selectedLabelColor = Color.White
          )
        )
        FilterChip(
          selected = filterStatus == "APPROVED",
          onClick = { onFilterStatusChange("APPROVED") },
          label = {
            val aCount = cleanUsers.count { it.isApproved && !it.isApprovalExpired() && !isAuthorizedAdminUser(it.usernameOrPhone) }
            Text("✅ සක්‍රීය (මාස 6) ($aCount)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF059669),
            selectedLabelColor = Color.White
          )
        )
        FilterChip(
          selected = filterStatus == "EXPIRED",
          onClick = { onFilterStatusChange("EXPIRED") },
          label = {
            val expCount = cleanUsers.count { it.isApprovalExpired() && !isAuthorizedAdminUser(it.usernameOrPhone) }
            Text("⚠️ මාස 6 අවසන් ($expCount)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFFB91C1C),
            selectedLabelColor = Color.White
          )
        )
      }
    }

    // 3. Prominent Alert Banner when Pending Requests Exist and not on PENDING tab
    if (pCount > 0 && filterStatus != "PENDING") {
      item(key = "admin_pending_alert") {
        Surface(
          onClick = { onFilterStatusChange("PENDING") },
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFFFEF2F2),
          border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Warning, contentDescription = "Pending Alert", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "🚨 නව අනුමැති ඉල්ලීම් $pCount ක් ඇත! (Click to View)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF991B1B)
              )
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = Color(0xFFDC2626)
            ) {
              Text(
                text = "පරීක්ෂා කරන්න ❯",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
        }
      }
    }

    // 4. Dedicated Banner when EXPIRED filter is selected
    if (filterStatus == "EXPIRED") {
      item(key = "admin_expired_alert") {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFFFFF1F2),
          border = BorderStroke(1.5.dp, Color(0xFFFDA4AF)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Warning, contentDescription = "Expired", tint = Color(0xFFE11D48), modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "⚠️ මාස 6 සම්පූර්ණ වූ සිසුන්ගේ වෙනම ලැයිස්තුව (Expired Students)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9F1239)
              )
              Text(
                text = "මෙම සිසුන්ගේ මාස 6ක (දින 180) කාලය සම්පූර්ණ වී ඇති බැවින් ඇප් එකට ලොග් වීම ස්වයංක්‍රීයව අත්හිටුවා ඇත. රු. 1000 ගෙවීමෙන් පසු 'මාස 6ක් අලුත් කරන්න' බොත්තම ඔබා නැවත සක්‍රීය කරන්න.",
                fontSize = 9.5.sp,
                color = Color(0xFFBE123C)
              )
            }
          }
        }
      }
    }

    // 5. User List Cards or Empty View
    if (filteredList.isEmpty()) {
      item(key = "admin_empty_state") {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "පරිශීලකයින් කිසිවෙකු හමු නොවීය.",
            fontSize = 13.sp,
            color = Color(0xFF64748B)
          )
        }
      }
    } else {
      items(filteredList, key = { "${CloudAuthManager.normalizePhoneKey(it.usernameOrPhone)}_${it.id}" }) { user ->
        AdminUserItemCard(
          user = user,
          onApprove = {
            val gradesToAssign = listOf("10", "11", "10 ශ්‍රේණිය", "11 ශ්‍රේණිය")
            val updatedUser = user.copy(
              isApproved = true,
              paymentStatus = "Approved",
              requestedGradePackage = "10 සහ 11 ශ්‍රේණි (Grade 10 & 11 O/L)",
              approvedGrades = gradesToAssign,
              approvalTimestamp = System.currentTimeMillis()
            )
            onRunVerifiedCloudTask(
              "✅ අනුමැතිය Cloud වෙත යවමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, updatedUser) }
            ) {
              val normKey = CloudAuthManager.normalizePhoneKey(updatedUser.usernameOrPhone)
              val idx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normKey
              }
              if (idx >= 0) registeredUsers[idx] = updatedUser else registeredUsers.add(0, updatedUser)
              onUsersUpdated()
              Toast.makeText(context, "✅ ${user.fullName} මාස 6කට 100% නිවැරදිව අනුමත කර Cloud වෙත යවන ලදී!", Toast.LENGTH_SHORT).show()
            }
          },
          onRevoke = {
            val updatedUser = user.copy(isApproved = false, paymentStatus = "Revoked")
            onRunVerifiedCloudTask(
              "⛔ අවලංගු කිරීම Cloud වෙත යවමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, updatedUser) }
            ) {
              val normKey = CloudAuthManager.normalizePhoneKey(updatedUser.usernameOrPhone)
              val idx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normKey
              }
              if (idx >= 0) registeredUsers[idx] = updatedUser
              onUsersUpdated()
              Toast.makeText(context, "${user.fullName} අනුමැතිය 100% නිවැරදිව අවලංගු කරන ලදී.", Toast.LENGTH_SHORT).show()
            }
          },
          onResetDeviceLock = {
            val updatedUser = user.copy(boundDeviceId = null, boundDeviceName = null, boundDate = null)
            onRunVerifiedCloudTask(
              "📱 Device Lock ඉවත් කිරීම Cloud වෙත යවමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, updatedUser) }
            ) {
              val normKey = CloudAuthManager.normalizePhoneKey(updatedUser.usernameOrPhone)
              val idx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normKey
              }
              if (idx >= 0) registeredUsers[idx] = updatedUser
              onUsersUpdated()
              Toast.makeText(context, "📱 ${user.fullName} ගේ Device Lock එක 100% නිවැරදිව ඉවත් කරන ලදී!", Toast.LENGTH_SHORT).show()
            }
          },
          onToggleGrade = { gradeNum ->
            val current = user.approvedGrades.toMutableList()
            if (current.contains(gradeNum)) {
              current.remove(gradeNum)
            } else {
              current.add(gradeNum)
            }
            val updatedUser = user.copy(approvedGrades = current)
            onRunVerifiedCloudTask(
              "📚 ශ්‍රේණි වෙනස Cloud වෙත යවමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, updatedUser) }
            ) {
              val normKey = CloudAuthManager.normalizePhoneKey(updatedUser.usernameOrPhone)
              val idx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normKey
              }
              if (idx >= 0) registeredUsers[idx] = updatedUser
              onUsersUpdated()
            }
          },
          onGrantOlCombo = {
            val updatedUser = user.copy(
              approvedGrades = listOf("10", "11", "10 ශ්‍රේණිය", "11 ශ්‍රේණිය"),
              isApproved = true,
              paymentStatus = "Approved",
              approvalTimestamp = System.currentTimeMillis()
            )
            onRunVerifiedCloudTask(
              "✅ 10+11 O/L අනුමැතිය Cloud වෙත යවමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, updatedUser) }
            ) {
              val normKey = CloudAuthManager.normalizePhoneKey(updatedUser.usernameOrPhone)
              val idx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normKey
              }
              if (idx >= 0) registeredUsers[idx] = updatedUser else registeredUsers.add(0, updatedUser)
              onUsersUpdated()
              Toast.makeText(context, "${user.fullName} හට 10+11 O/L ප්‍රවේශය (මාස 6 / දින 180) 100% නිවැරදිව ලබාදුනි!", Toast.LENGTH_SHORT).show()
            }
          },
          onGrantAllGrades = {
            val updatedUser = user.copy(
              requestedGradePackage = "10 සහ 11 ශ්‍රේණි (Grade 10 & 11 O/L)",
              approvedGrades = listOf("10", "11", "10 ශ්‍රේණිය", "11 ශ්‍රේණිය"),
              isApproved = true,
              paymentStatus = "Approved",
              approvalTimestamp = System.currentTimeMillis()
            )
            onRunVerifiedCloudTask(
              "✅ 10 සහ 11 ශ්‍රේණි (O/L) අනුමැතිය Cloud වෙත යවමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, updatedUser) }
            ) {
              val normKey = CloudAuthManager.normalizePhoneKey(updatedUser.usernameOrPhone)
              val idx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normKey
              }
              if (idx >= 0) registeredUsers[idx] = updatedUser else registeredUsers.add(0, updatedUser)
              onUsersUpdated()
              Toast.makeText(context, "${user.fullName} හට 10 සහ 11 ශ්‍රේණි (O/L) ප්‍රවේශය (මාස 6 / දින 180) 100% නිවැරදිව ලබාදුනි!", Toast.LENGTH_SHORT).show()
            }
          },
          onDelete = {
            onDeleteUserWithErrorHandling(user)
          },
          onPreviewReceipt = { _ ->
            onPreviewUserReceipt(user)
          }
        )
      }
    }
  }

  if (showManualApproveDialog) {
    var manualName by remember { mutableStateOf("") }
    var manualPhone by remember { mutableStateOf("") }
    var manualSchool by remember { mutableStateOf("") }
    var manualPackage by remember { mutableStateOf("10 සහ 11 ශ්‍රේණි (Grade 10 & 11 O/L)") }
    var isSavingManual by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { if (!isSavingManual) showManualApproveDialog = false },
      title = {
        Text(
          text = "➕ ශිෂ්‍යයෙකු අතින් එක් කර අනුමත කරන්න",
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          color = Color(0xFF0F172A)
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "WhatsApp හරහා ඉල්ලුම් කළ ශිෂ්‍යයාගේ නම සහ දුරකථන අංකය ඇතුළත් කර අනුමත කරන්න. ශිෂ්‍යයා ඇප් එක විවෘත කළ විට 10 සහ 11 ශ්‍රේණි (O/L) දෙකටම එකවර ප්‍රවේශය හිමි වේ.",
            fontSize = 11.sp,
            color = Color(0xFF475569)
          )
          OutlinedTextField(
            value = manualName,
            onValueChange = { manualName = it },
            label = { Text("ශිෂ්‍යයාගේ නම (Name)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = manualPhone,
            onValueChange = { manualPhone = it },
            label = { Text("WhatsApp දුරකථන අංකය (Phone Number)") },
            placeholder = { Text("07XXXXXXXX") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = manualSchool,
            onValueChange = { manualSchool = it },
            label = { Text("පාසල (School)") },
            placeholder = { Text("පාසලේ නම") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFFEFF6FF),
            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("පැකේජය: 10 සහ 11 ශ්‍රේණි O/L සම්පූර්ණ ප්‍රවේශය", fontSize = 11.sp, color = Color(0xFF1E3A8A), fontWeight = FontWeight.Bold)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val cleanPhone = manualPhone.trim()
            if (cleanPhone.isBlank()) {
              Toast.makeText(context, "කරුණාකර දුරකථන අංකය ඇතුළත් කරන්න", Toast.LENGTH_SHORT).show()
              return@Button
            }
            val now = System.currentTimeMillis()
            val normPhone = CloudAuthManager.normalizePhoneKey(cleanPhone)
            val existingIdx = registeredUsers.indexOfFirst {
              CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normPhone
            }
            val grades = getApprovedGradesForPackage(manualPackage)
            val approvedAcc = if (existingIdx >= 0) {
              registeredUsers[existingIdx].copy(
                fullName = manualName.trim().ifBlank { registeredUsers[existingIdx].fullName },
                school = manualSchool.trim().ifBlank { registeredUsers[existingIdx].school },
                isApproved = true,
                paymentStatus = "Approved",
                requestedGradePackage = manualPackage,
                approvedGrades = grades,
                approvalTimestamp = now
              )
            } else {
              UserAccount(
                id = now.toString(),
                fullName = manualName.trim().ifBlank { cleanPhone },
                usernameOrPhone = cleanPhone,
                password = "1234",
                isApproved = true,
                paymentStatus = "Approved",
                requestedGradePackage = manualPackage,
                approvedGrades = grades,
                boundDeviceId = null,
                boundDeviceName = null,
                approvalTimestamp = now,
                requestDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(now)),
                requestTimestamp = now,
                school = manualSchool.trim()
              )
            }
            showManualApproveDialog = false
            onRunVerifiedCloudTask(
              "✅ ශිෂ්‍ය ගිණුම Cloud වෙත අනුමත කරමින්...",
              { CloudAuthManager.syncUserToCloudVerified(context, approvedAcc) }
            ) {
              val matchIdx = registeredUsers.indexOfFirst {
                CloudAuthManager.normalizePhoneKey(it.usernameOrPhone) == normPhone
              }
              if (matchIdx >= 0) {
                registeredUsers[matchIdx] = approvedAcc
              } else {
                registeredUsers.add(0, approvedAcc)
              }
              onUsersUpdated()
              Toast.makeText(context, "✅ ${approvedAcc.fullName} 100% නිවැරදිව අනුමත කර Cloud වෙත යවන ලදී!", Toast.LENGTH_LONG).show()
            }
          },
          enabled = !isSavingManual && !cloudWaitVisible,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
          shape = RoundedCornerShape(8.dp)
        ) {
          Text(if (isSavingManual) "සුරකිමින්..." else "✅ අනුමත කරන්න (Approve)")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showManualApproveDialog = false },
          enabled = !isSavingManual
        ) {
          Text("අවලංගු කරන්න")
        }
      },
      properties = DialogProperties(securePolicy = AppSecurityManager.getSecureFlagPolicy())
    )
  }
}

/**
 * Individual User Card in Admin List
 */
@Composable
private fun AdminUserItemCard(
  user: UserAccount,
  onApprove: () -> Unit,
  onRevoke: () -> Unit,
  onResetDeviceLock: () -> Unit,
  onToggleGrade: (String) -> Unit,
  onGrantOlCombo: () -> Unit,
  onGrantAllGrades: () -> Unit,
  onDelete: () -> Unit,
  onPreviewReceipt: (String) -> Unit
) {
  val context = LocalContext.current
  val isAdminAccount = isAuthorizedAdminUser(user.usernameOrPhone)
  val isInstalledOnly = user.isAutoTrackedInstallRecord()
  var showPassword by remember { mutableStateOf(false) }
  var showApproveConfirmDialog by remember { mutableStateOf(false) }
  var showRevokeConfirmDialog by remember { mutableStateOf(false) }
  var showDeleteConfirmDialog by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isAdminAccount) Color(0xFFEFF6FF) else if (isInstalledOnly) Color(0xFFF0F9FF) else if (user.isApproved) Color(0xFFF0FDF4) else Color(0xFFFFFBEB),
    border = BorderStroke(
      1.dp,
      if (isAdminAccount) Color(0xFFBFDBFE) else if (isInstalledOnly) Color(0xFF7DD3FC) else if (user.isApproved) Color(0xFF86EFAC) else Color(0xFFFDE68A)
    ),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      // User Info Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Surface(
            shape = CircleShape,
            color = if (isAdminAccount) Color(0xFF1E3A8A) else if (isInstalledOnly) Color(0xFF0284C7) else if (user.isApproved) Color(0xFF059669) else Color(0xFFD97706),
            modifier = Modifier.size(34.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isAdminAccount) Icons.Default.AdminPanelSettings else if (isInstalledOnly) Icons.Default.PhoneAndroid else if (user.isApproved) Icons.Default.Verified else Icons.Default.Person,
                contentDescription = "User",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
          }

          Spacer(modifier = Modifier.width(8.dp))

          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = user.fullName,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF0F172A)
              )
              Spacer(modifier = Modifier.width(6.dp))
              val isExpired = user.isApprovalExpired()
              val remainingDays = user.getRemainingApprovalDays()
              Surface(
                shape = RoundedCornerShape(4.dp),
                color = when {
                  isAdminAccount -> Color(0xFFDBEAFE)
                  isInstalledOnly -> Color(0xFFE0F2FE)
                  isExpired -> Color(0xFFFEE2E2)
                  user.isApproved -> Color(0xFFDCFCE7)
                  else -> Color(0xFFFEF3C7)
                }
              ) {
                Text(
                  text = when {
                    isAdminAccount -> "👑 ඇඩ්මින්"
                    isInstalledOnly -> "📲 ඩවුන්ලෝඩ් කළ අය"
                    isExpired -> "⚠️ මාස 6 අවසන් (රු. 1000)"
                    user.isApproved -> "✅ අනුමතයි (${remainingDays}d)"
                    else -> "⏳ අනුමැතියට"
                  },
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                  color = when {
                    isAdminAccount -> Color(0xFF1D4ED8)
                    isInstalledOnly -> Color(0xFF0369A1)
                    isExpired -> Color(0xFFB91C1C)
                    user.isApproved -> Color(0xFF15803D)
                    else -> Color(0xFFB45309)
                  },
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
              }
            }

            if (isInstalledOnly) {
              Text(
                text = "📱 උපාංගය: ${user.boundDeviceName ?: "Android Device"} • ID: ${user.usernameOrPhone}",
                fontSize = 10.5.sp,
                color = Color(0xFF0369A1)
              )
              Text(
                text = "ℹ️ තත්ත්වය: යෙදුම ඩවුන්ලෝඩ් කර විවෘත කර ඇත (තවම ලියාපදිංචි වී නැත)",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF475569)
              )
            } else {
              Text(
                text = "📞 WhatsApp: ${user.usernameOrPhone}",
                fontSize = 11.sp,
                color = Color(0xFF475569)
              )
              if (!isAdminAccount) {
                Text(
                  text = "🏫 පාසල: ${user.school.ifBlank { "සඳහන් කර නැත" }}",
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Medium,
                  color = if (user.school.isNotBlank()) Color(0xFF1E3A8A) else Color(0xFF94A3B8)
                )
              }
            }
          }
        }

        // WhatsApp Direct Link Button for Student Contact (Only for registered student requests, not install placeholders)
        if (!isAdminAccount && !isInstalledOnly && user.usernameOrPhone.isNotBlank()) {
          Surface(
            onClick = {
              val cleanNumber = user.usernameOrPhone.replace("+", "").replace(" ", "").trim()
              val targetPhone = if (cleanNumber.startsWith("0")) "94" + cleanNumber.substring(1) else cleanNumber
              val whatsappMsg = "ආයුබෝවන් ${user.fullName}, O/L Study Portal ඇප් එකේ ඔබගේ අනුමැති ඉල්ලීම සම්බන්ධවයි!"
              val encodedMsg = Uri.encode(whatsappMsg)
              val wpUri = Uri.parse("https://api.whatsapp.com/send?phone=$targetPhone&text=$encodedMsg")
              val intent = Intent(Intent.ACTION_VIEW, wpUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              try {
                context.startActivity(intent)
              } catch (_: Exception) {
                Toast.makeText(context, "WhatsApp සොයාගත නොහැකි විය.", Toast.LENGTH_SHORT).show()
              }
            },
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFFDCFCE7),
            border = BorderStroke(1.dp, Color(0xFF86EFAC))
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Phone, contentDescription = "WhatsApp Student", tint = Color(0xFF16A34A), modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("WhatsApp", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Password & Package Info
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Key, contentDescription = "Password", tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "මුරපදය: " + if (showPassword) user.password else "••••••••",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF334155)
          )
          Spacer(modifier = Modifier.width(4.dp))
          IconButton(
            onClick = { showPassword = !showPassword },
            modifier = Modifier.size(20.dp)
          ) {
            Icon(
              imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = "Toggle Pass",
              tint = Color(0xFF64748B),
              modifier = Modifier.size(13.dp)
            )
          }
        }

        val displayPkg = if (user.requestedGradePackage.contains("06") || user.requestedGradePackage.contains("සියලු") || user.requestedGradePackage.isBlank()) {
          "10 සහ 11 ශ්‍රේණි (Grade 10 & 11 O/L)"
        } else {
          user.requestedGradePackage
        }
        Text(
          text = "📦 $displayPkg",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF1E3A8A),
          maxLines = 1
        )
      }

      // Dates Information (Request Date, Approved Date, 6-Month Expiry Date)
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
      ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
          // 1. Request or Install Date
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = if (isInstalledOnly) "📲 ඩවුන්ලෝඩ් කළ දිනය (Installed):" else "📅 ඉල්ලුම් කළ දිනය (Request):",
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Medium,
              color = Color(0xFF475569)
            )
            Text(
              text = user.getRequestDateFormatted(),
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF0F172A)
            )
          }

          // 2. Approved Date & 6-Month Expiry Date (if approved)
          if (user.isApproved || user.approvalTimestamp != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "📅 අනුමත කළ දිනය (Approved):",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF166534)
              )
              Text(
                text = user.getApprovedDateFormatted(),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF166534)
              )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "⏳ මාස 6 අවසන් දිනය (Expiry):",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (user.isApprovalExpired()) Color(0xFFB91C1C) else Color(0xFFD97706)
              )
              Text(
                text = user.getExpiryDateFormatted(),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (user.isApprovalExpired()) Color(0xFFB91C1C) else Color(0xFFD97706)
              )
            }
          }
        }
      }

      // Device Lock Status Row
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (user.boundDeviceId != null) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PhoneAndroid, contentDescription = "Device", tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Lock: ${user.boundDeviceName ?: "Android Device"}",
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF2563EB)
            )
          }

          OutlinedButton(
            onClick = onResetDeviceLock,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            modifier = Modifier.height(24.dp)
          ) {
            Icon(Icons.Default.LockOpen, contentDescription = "Unlock", modifier = Modifier.size(11.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("🔓 Reset Device Lock", fontSize = 9.sp, fontWeight = FontWeight.Bold)
          }
        } else {
          Text(
            text = "🔓 Device Lock: Not Bound Yet (ඕනෑම දුරකථනයකින් ප්‍රවේශ විය හැක)",
            fontSize = 9.sp,
            color = Color(0xFF64748B)
          )
        }
      }

      // Clickable Compact Bank Slip Bar inside THIS student's details box (Student-isolated preview)
      val studentSlipUri = user.slipImageUri?.takeIf { it.isNotBlank() }
      if (studentSlipUri != null) {
        Spacer(modifier = Modifier.height(6.dp))
        val slipThumbnailBitmap = remember(user.id, user.usernameOrPhone, studentSlipUri) {
          if (studentSlipUri.startsWith("data:image")) {
            try {
              val b64 = studentSlipUri.substringAfter("base64,", "")
              if (b64.isNotBlank()) {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
              } else null
            } catch (_: Throwable) {
              null
            }
          } else null
        }
        Surface(
          onClick = { onPreviewReceipt(studentSlipUri) },
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFFEFF6FF),
          border = BorderStroke(1.2.dp, Color(0xFF3B82F6)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0xFFDBEAFE))
                  .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
              ) {
                if (slipThumbnailBitmap != null) {
                  Image(
                    bitmap = slipThumbnailBitmap,
                    contentDescription = "${user.fullName} Bank Slip",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                } else {
                  AsyncImage(
                    model = studentSlipUri,
                    contentDescription = "${user.fullName} Bank Slip",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "🧾 බැංකු රිසිට්පත (Bank Slip)",
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF1E3A8A)
                )
                Text(
                  text = "${user.fullName} • විශාල කර බලන්න",
                  fontSize = 9.5.sp,
                  color = Color(0xFF2563EB),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = Color(0xFF1D4ED8)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.Visibility,
                  contentDescription = "Open Slip",
                  tint = Color.White,
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "බලන්න",
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
              }
            }
          }
        }
      } else if (!isAdminAccount && !isInstalledOnly) {
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0xFFFEF3C7),
          border = BorderStroke(1.dp, Color(0xFFFCD34D)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "⚠️ බැංකු රිසිට්පත අමුණා නොමැත",
              fontSize = 9.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF92400E)
            )
          }
        }
      }

      if (!isInstalledOnly) {
        // Grade Permissions Matrix (10 & 11 O/L)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "අනුමත ශ්‍රේණි (Grade Access - O/L සම්පූර්ණ ප්‍රවේශය):",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF334155)
        )
        Spacer(modifier = Modifier.height(4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("10", "11").forEach { gradeNum ->
            val isGranted = user.isApproved || user.approvedGrades.any { it.contains(gradeNum) }
            Surface(
              onClick = { onToggleGrade(gradeNum) },
              shape = RoundedCornerShape(8.dp),
              color = if (isGranted) Color(0xFF15803D) else Color(0xFFE2E8F0),
              border = BorderStroke(1.dp, if (isGranted) Color(0xFF16A34A) else Color(0xFFCBD5E1)),
              modifier = Modifier.weight(1f)
            ) {
              Row(
                modifier = Modifier.padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = if (isGranted) Icons.Default.Check else Icons.Default.Lock,
                  contentDescription = null,
                  tint = if (isGranted) Color.White else Color(0xFF64748B),
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "$gradeNum ශ්‍රේණිය",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                  color = if (isGranted) Color.White else Color(0xFF475569)
                )
              }
            }
          }
        }

        // Quick Combo Button
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(
            onClick = onGrantOlCombo,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            modifier = Modifier.height(24.dp)
          ) {
            Text("⭐ 10+11 O/L සම්පූර්ණ ප්‍රවේශය (Full Access)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
          }
        }
      }

      // Action Buttons Row (Approve, Revoke, Delete)
      if (!isAdminAccount) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = Color(0xFFE2E8F0))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (isInstalledOnly) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color(0xFFE0F2FE),
              border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
              modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
              Text(
                text = "📲 නව ඩවුන්ලෝඩ් වාර්තාවකි — ලියාපදිංචි වූ විට ස්වයංක්‍රීයව යාවත්කාලීන වේ.",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0369A1),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
              )
            }
          } else if (!user.isApproved || user.isApprovalExpired()) {
            Button(
              onClick = { showApproveConfirmDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = if (user.isApprovalExpired()) Color(0xFFDC2626) else Color(0xFF059669)),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(30.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
              Icon(Icons.Default.Check, contentDescription = "Approve", modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (user.isApprovalExpired()) "🔄 මාස 6ක් අලුත් කරන්න (රු. 1000)" else "අනුමත කරන්න (මාස 6 / රු. 1000)",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
            }
          } else {
            OutlinedButton(
              onClick = { showRevokeConfirmDialog = true },
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD97706)),
              border = BorderStroke(1.dp, Color(0xFFFBBF24)),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(30.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text("අනුමැතිය අවලංගු කරන්න", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
          }

          IconButton(
            onClick = { showDeleteConfirmDialog = true },
            modifier = Modifier.size(28.dp)
          ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }

  // Approve User Confirmation Dialog
  if (showApproveConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showApproveConfirmDialog = false },
      icon = {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = "Approve",
          tint = Color(0xFF059669),
          modifier = Modifier.size(28.dp)
        )
      },
      title = {
        Text(
          text = "✅ අනුමත කිරීමට ස්ථීරද?",
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = Color(0xFF0F172A)
        )
      },
      text = {
        Text(
          text = "${user.fullName} (${user.usernameOrPhone}) පරිශීලකයා අනුමත කිරීමට ඔබට ස්ථීරද?\n(Are you sure you want to approve this user?)",
          fontSize = 13.sp,
          color = Color(0xFF334155)
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showApproveConfirmDialog = false
            onApprove()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("ඔව් (Yes)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showApproveConfirmDialog = false },
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("නැත (Cancel)", fontSize = 12.sp)
        }
      },
      properties = DialogProperties(securePolicy = AppSecurityManager.getSecureFlagPolicy())
    )
  }

  // Revoke Approval Confirmation Dialog
  if (showRevokeConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showRevokeConfirmDialog = false },
      icon = {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = "Warning",
          tint = Color(0xFFD97706),
          modifier = Modifier.size(28.dp)
        )
      },
      title = {
        Text(
          text = "⚠️ අනුමැතිය අවලංගු කිරීමට ස්ථීරද?",
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = Color(0xFF0F172A)
        )
      },
      text = {
        Text(
          text = "${user.fullName} (${user.usernameOrPhone}) පරිශීලකයාගේ ඇඩ්මින් අනුමැතිය අවලංගු කිරීමට ස්ථීරද?",
          fontSize = 13.sp,
          color = Color(0xFF334155)
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRevokeConfirmDialog = false
            onRevoke()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("ස්ථීරයි", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showRevokeConfirmDialog = false },
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("අවලංගු කරන්න", fontSize = 12.sp)
        }
      },
      properties = DialogProperties(securePolicy = AppSecurityManager.getSecureFlagPolicy())
    )
  }

  // Delete User Account Confirmation Dialog
  if (showDeleteConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirmDialog = false },
      icon = {
        Icon(
          imageVector = Icons.Default.Delete,
          contentDescription = "Delete",
          tint = Color(0xFFEF4444),
          modifier = Modifier.size(28.dp)
        )
      },
      title = {
        Text(
          text = "🗑️ ගිණුම මකා දැමීමට ස්ථීරද?",
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = Color(0xFF0F172A)
        )
      },
      text = {
        Text(
          text = "${user.fullName} (${user.usernameOrPhone}) ගිණුම පද්ධතියෙන් සම්පූර්ණයෙන්ම මකා දැමීමට ස්ථීරද?",
          fontSize = 13.sp,
          color = Color(0xFF334155)
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirmDialog = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("ස්ථීරයි", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showDeleteConfirmDialog = false },
          shape = RoundedCornerShape(8.dp)
        ) {
          Text("අවලංගු කරන්න", fontSize = 12.sp)
        }
      },
      properties = DialogProperties(securePolicy = AppSecurityManager.getSecureFlagPolicy())
    )
  }
}

/**
 * ADMIN BROADCAST SECTION
 */
@Composable
private fun AdminBroadcastSection(
  adminBroadcastMessages: SnapshotStateList<AdminBroadcastMessage>,
  onSendBroadcast: (title: String, message: String, priority: BroadcastPriority, targetGrade: String) -> Unit
) {
  val context = LocalContext.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    // Broadcast Composer Box
    AdminBroadcastComposerBox(
      onSendMessage = onSendBroadcast
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text(
      text = "📢 සක්‍රීය නිවේදන (${adminBroadcastMessages.size}):",
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = Color(0xFF0F172A)
    )
    Spacer(modifier = Modifier.height(8.dp))

    if (adminBroadcastMessages.isEmpty()) {
      Text(
        text = "දැනට කිසිදු නිවේදනයක් නිකුත් කර නොමැත.",
        fontSize = 11.sp,
        color = Color(0xFF64748B)
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        adminBroadcastMessages.forEach { msg ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(msg.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0F172A))
                Spacer(modifier = Modifier.height(2.dp))
                Text(msg.message, fontSize = 11.sp, color = Color(0xFF475569))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "🎯 ඉලක්ක ශ්‍රේණිය: ${msg.targetGrade} • ${msg.timestamp}",
                  fontSize = 9.sp,
                  color = Color(0xFF94A3B8)
                )
              }
              IconButton(
                onClick = {
                  AdminBroadcastManager.deleteMessage(context, msg.id, adminBroadcastMessages)
                  Toast.makeText(context, "නිවේදනය ඉවත් කරන ලදී", Toast.LENGTH_SHORT).show()
                }
              ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

/**
 * ADMIN CONTENT & GOOGLE DRIVE PDF HUB SECTION
 */
@Composable
private fun AdminContentHubSection(
  stagedContentItems: SnapshotStateList<StagedContentItem>?,
  onReleaseAllStaged: () -> Unit,
  onOpenStagingDialog: () -> Unit,
  onAddNewContentClick: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    if (stagedContentItems != null) {
      AdminStagingCardSection(
        stagedItems = stagedContentItems,
        onReleaseAll = onReleaseAllStaged,
        onOpenStagingDialog = onOpenStagingDialog,
        onAddNewContentClick = onAddNewContentClick
      )
      Spacer(modifier = Modifier.height(16.dp))
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = Color(0xFFF8FAFC),
      border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.CloudUpload, contentDescription = "Content", tint = Color(0xFF2563EB))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "📁 නව අන්තර්ගත එක්කිරීම (Add New Content)",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color(0xFF0F172A)
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "ඕනෑම විෂයකට අදාළ කෙටි සටහන්, පසුගිය විභාග ප්‍රශ්න පත්‍ර හෝ Google Drive PDF සබැඳි සෘජුවම ඇප් එකට එක් කරන්න.",
          fontSize = 11.sp,
          color = Color(0xFF475569)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Button(
          onClick = onAddNewContentClick,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
          Icon(Icons.Default.CloudUpload, contentDescription = "Add Content")
          Spacer(modifier = Modifier.width(8.dp))
          Text("නව අන්තර්ගතයක් එක් කරන්න", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

/**
 * ADMIN SECURITY & SETTINGS SECTION
 */
@Composable
private fun AdminSettingsSection(
  currentPassword: String,
  onPasswordChanged: (String) -> Unit
) {
  val context = LocalContext.current
  var newPasswordInput by remember { mutableStateOf("") }
  var confirmPasswordInput by remember { mutableStateOf("") }
  var showNewPass by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = Color(0xFFF8FAFC),
      border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.AdminPanelSettings, contentDescription = "Security", tint = Color(0xFF1E3A8A))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "👑 ඇඩ්මින් තොරතුරු (Admin Credentials)",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color(0xFF0F172A)
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("• ප්‍රධාන ඇඩ්මින්: අකිල ප්‍රභාත් දිසානායක", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
        Text("• බලයලත් දුරකථන අංකය: 0772843861", fontSize = 11.sp, color = Color(0xFF334155))
        Text("• බලයලත් Email: prabathakila450@gmail.com", fontSize = 11.sp, color = Color(0xFF334155))
        Text("• වත්මන් ඇඩ්මින් මුරපදය: $currentPassword", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = Color(0xFFE2E8F0))
        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "🔑 ඇඩ්මින් මුරපදය වෙනස් කරන්න (Change Admin Password)",
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = Color(0xFF0F172A)
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = newPasswordInput,
          onValueChange = { newPasswordInput = it },
          label = { Text("නව මුරපදය (New Password)") },
          singleLine = true,
          visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showNewPass = !showNewPass }) {
              Icon(if (showNewPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle")
            }
          },
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = confirmPasswordInput,
          onValueChange = { confirmPasswordInput = it },
          label = { Text("නව මුරපදය නැවත ඇතුළත් කරන්න") },
          singleLine = true,
          visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
          onClick = {
            if (newPasswordInput.isBlank()) {
              Toast.makeText(context, "කරුණාකර නව මුරපදයක් ඇතුළත් කරන්න.", Toast.LENGTH_SHORT).show()
            } else if (newPasswordInput != confirmPasswordInput) {
              Toast.makeText(context, "මුරපද එකිනෙකට නොගැලපේ!", Toast.LENGTH_SHORT).show()
            } else {
              onPasswordChanged(newPasswordInput.trim())
              newPasswordInput = ""
              confirmPasswordInput = ""
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A8A)),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
          Icon(Icons.Default.Key, contentDescription = "Save")
          Spacer(modifier = Modifier.width(6.dp))
          Text("නව මුරපදය සුරකින්න", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = Color(0xFFE2E8F0))
        Spacer(modifier = Modifier.height(16.dp))

        // GitHub Release Link Manager
        var githubUrlInput by remember { mutableStateOf(getSavedGitHubShareUrl(context)) }
        Text(
          text = "📦 GitHub Release / Direct APK Share Link",
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = Color(0xFF0F172A)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "අලුතින් Push කරන GitHub Release APK ලින්ක් එක පහතින් යාවත්කාලීන කරන්න. Share කිරීමේදී පරිශීලකයින්ට මෙම ලින්ක් එක යොමු වේ.",
          fontSize = 10.5.sp,
          color = Color(0xFF64748B)
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = githubUrlInput,
          onValueChange = { githubUrlInput = it },
          label = { Text("GitHub Release Direct APK Link") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
          onClick = {
            if (githubUrlInput.isNotBlank()) {
              saveGitHubShareUrl(context, githubUrlInput.trim())
              Toast.makeText(context, "✅ GitHub Share ලින්ක් එක සාර්ථකව යාවත්කාලීන විය!", Toast.LENGTH_SHORT).show()
            } else {
              Toast.makeText(context, "කරුණාකර වලංගු ලින්ක් එකක් ඇතුළත් කරන්න.", Toast.LENGTH_SHORT).show()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
          Icon(Icons.Default.CloudUpload, contentDescription = "Update Link", modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("GitHub ලින්ක් එක යාවත්කාලීන කරන්න (Update Share Link)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = { openDirectDownloadUrl(context, NEW_DIRECT_DOWNLOAD_URL) },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, Color(0xFF1E3A8A)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1E3A8A)),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("admin_new_direct_download_button")
        ) {
          Icon(Icons.Default.Download, contentDescription = "Direct Download", modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("⬇️ Direct Download APK (සෘජු බාගත කිරීම)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }
  }
}
