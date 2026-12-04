package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StudentActiveNavPillGradient
import com.example.ui.theme.StudentNavDark
import com.example.ui.theme.StudentNavDarkEnd
import com.example.ui.theme.subjectGradientForKey

enum class AdminNavTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  DASHBOARD("Dashboard", Icons.Rounded.Home, Icons.Outlined.Home),
  STUDENTS("Students", Icons.Rounded.Group, Icons.Outlined.Group),
  ANALYTICS("Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
  SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

enum class StudentNavTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
  NOTES("Notes", Icons.Rounded.Description, Icons.Outlined.Description),
  VIDEOS("Videos", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
  MORE("More", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz),
}

@Composable
fun StudyHubBrandTopBar(
  isAdmin: Boolean,
  unreadNotifications: Int,
  avatarInitial: String,
  onMenuOrBackClick: (() -> Unit)? = null,
  onNotificationsClick: () -> Unit,
  onProfileClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (isAdmin && onMenuOrBackClick != null) {
      Surface(
        modifier =
          Modifier.size(44.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onMenuOrBackClick)
            .testTag("admin_menu_button"),
        color = PureWhite,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Menu,
            contentDescription = "Open Admin Menu",
            tint = DarkNavy,
          )
        }
      }
      Spacer(Modifier.width(10.dp))
    }

    StudyHubLogoBadge(size = 42.dp)
    Spacer(Modifier.width(8.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(color = DarkNavy, fontWeight = FontWeight.Bold)) {
              append("Next")
            }
            withStyle(SpanStyle(color = RoyalBlue, fontWeight = FontWeight.Bold)) {
              append("Gen")
            }
          },
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
        maxLines = 1,
      )
      if (isAdmin) {
        Spacer(Modifier.height(2.dp))
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(SoftLavender)
              .padding(horizontal = 10.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Admin Panel",
            style = MaterialTheme.typography.labelMedium,
            color = RoyalPurple,
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = RoyalPurple,
            modifier = Modifier.size(13.dp),
          )
        }
      } else {
        Text(
          text = "Learn Today, Lead Tomorrow.",
          style = MaterialTheme.typography.bodySmall,
          color = SlateText,
          maxLines = 1,
        )
        Box(
          modifier =
            Modifier.padding(top = 2.dp)
              .width(74.dp)
              .height(2.5.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(
                Brush.horizontalGradient(listOf(RoyalPurple, ElectricBlue.copy(alpha = 0.2f)))
              )
        )
      }
    }

    // Notification Bell
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
      Surface(
        modifier =
          Modifier.size(42.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onNotificationsClick)
            .testTag("notifications_button"),
        color = PureWhite,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Notifications,
            contentDescription = "Notifications",
            tint = DarkNavy,
            modifier = Modifier.size(21.dp),
          )
        }
      }
      if (unreadNotifications > 0) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .offset(x = (-2).dp, y = 2.dp)
              .size(19.dp)
              .clip(CircleShape)
              .background(DangerRed),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString(),
            color = PureWhite,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    Spacer(Modifier.width(8.dp))

    // User Avatar
    Box(
      modifier =
        Modifier.size(44.dp)
          .shadow(4.dp, CircleShape)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(RoyalPurple, RoyalBlue)))
          .clickable(onClick = onProfileClick)
          .testTag("profile_avatar_button"),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = avatarInitial.uppercase().take(1).ifBlank { if (isAdmin) "A" else "S" },
        color = PureWhite,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun SubScreenTopBar(
  title: String,
  subtitle: String? = null,
  onBackClick: () -> Unit,
  actions: @Composable () -> Unit = {},
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      modifier =
        Modifier.size(44.dp)
          .shadow(4.dp, RoundedCornerShape(14.dp))
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onBackClick)
          .testTag("back_button"),
      color = PureWhite,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back",
          tint = DarkNavy,
        )
      }
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = DarkNavy,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MutedSlate,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    actions()
  }
}

@Composable
fun AdminBottomNavBar(
  selectedTab: AdminNavTab,
  onSelectTab: (AdminNavTab) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    color = PureWhite,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AdminNavTab.entries.forEach { tab ->
        val selected = tab == selectedTab
        Column(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(16.dp))
              .clickable { onSelectTab(tab) }
              .padding(vertical = 6.dp)
              .testTag("admin_nav_${tab.name.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = if (selected) RoyalPurple else MutedSlate,
            modifier = Modifier.size(24.dp),
          )
          Spacer(Modifier.height(3.dp))
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) RoyalPurple else MutedSlate,
            maxLines = 1,
          )
          Spacer(Modifier.height(4.dp))
          Box(
            modifier =
              Modifier.width(34.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) RoyalPurple else Color.Transparent)
          )
        }
      }
    }
  }
}

@Composable
fun StudentBottomNavBar(
  selectedTab: StudentNavTab,
  onSelectTab: (StudentNavTab) -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        .background(Brush.horizontalGradient(listOf(StudentNavDark, StudentNavDarkEnd)))
        .navigationBarsPadding()
        .padding(horizontal = 10.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      StudentNavTab.entries.forEach { tab ->
        val selected = tab == selectedTab
        Box(
          modifier =
            Modifier.weight(1f)
              .padding(horizontal = 4.dp)
              .clip(RoundedCornerShape(18.dp))
              .then(
                if (selected) Modifier.background(StudentActiveNavPillGradient) else Modifier
              )
              .clickable { onSelectTab(tab) }
              .padding(vertical = 9.dp)
              .testTag("student_nav_${tab.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
              contentDescription = tab.label,
              tint = if (selected) PureWhite else Color(0xFF94A3B8),
              modifier = Modifier.size(23.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = if (selected) PureWhite else Color(0xFF94A3B8),
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun SectionContainerCard(
  title: String,
  icon: ImageVector,
  actionText: String? = "View All",
  onActionClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(22.dp), spotColor = Color(0x181D4ED8)),
    shape = RoundedCornerShape(22.dp),
    color = PureWhite,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(RoyalPurple),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(Modifier.width(10.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = DarkNavy,
          modifier = Modifier.weight(1f),
        )
        if (!actionText.isNullOrBlank() && onActionClick != null) {
          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .background(SoftLavender)
                .clickable(onClick = onActionClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = actionText,
              style = MaterialTheme.typography.labelLarge,
              color = RoyalPurple,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = null,
              tint = RoyalPurple,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
      Spacer(Modifier.height(14.dp))
      content()
    }
  }
}

@Composable
fun GradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  isLoading: Boolean = false,
  gradient: Brush = Brush.horizontalGradient(listOf(ElectricBlue, RoyalPurple)),
) {
  Box(
    modifier =
      modifier
        .height(52.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(if (enabled) gradient else Brush.horizontalGradient(listOf(MutedSlate, MutedSlate)))
        .clickable(enabled = enabled && !isLoading, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(22.dp),
        color = PureWhite,
        strokeWidth = 2.5.dp,
      )
    } else {
      Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
      )
    }
  }
}

@Composable
fun SubjectIconForKey(iconKey: String): ImageVector =
  when (iconKey.lowercase()) {
    "math" -> Icons.Rounded.Calculate
    "science" -> Icons.Rounded.Science
    "english" -> Icons.AutoMirrored.Rounded.MenuBook
    "globe" -> Icons.Rounded.Public
    "language" -> Icons.Rounded.Translate
    "code" -> Icons.Rounded.Code
    else -> Icons.Rounded.Language
  }

@Composable
fun SubjectGradientCard(
  name: String,
  iconKey: String,
  colorKey: String,
  subtitle: String? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = Color(0x281D4ED8))
        .clip(RoundedCornerShape(18.dp))
        .background(subjectGradientForKey(colorKey))
        .clickable(onClick = onClick)
        .padding(12.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = SubjectIconForKey(iconKey),
        contentDescription = name,
        tint = PureWhite,
        modifier = Modifier.size(32.dp),
      )
      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = PureWhite.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Box(
          modifier = Modifier.size(20.dp).clip(CircleShape).background(PureWhite.copy(alpha = 0.9f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = DarkNavy,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  message: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().border(1.dp, CardBorderLight, RoundedCornerShape(20.dp)),
    shape = RoundedCornerShape(20.dp),
    color = PureWhite.copy(alpha = 0.92f),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier.size(56.dp).clip(CircleShape).background(SoftLavender),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(28.dp))
      }
      Spacer(Modifier.height(12.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = DarkNavy)
      Spacer(Modifier.height(4.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MutedSlate,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(Modifier.height(14.dp))
        Button(
          onClick = onAction,
          colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(actionLabel, color = PureWhite)
        }
      }
    }
  }
}

@Composable
fun LoadingStateBox(message: String = "Loading NextGen...") {
  Column(
    modifier = Modifier.fillMaxWidth().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    CircularProgressIndicator(color = RoyalPurple)
    Spacer(Modifier.height(12.dp))
    Text(message, style = MaterialTheme.typography.bodyMedium, color = SlateText)
  }
}

@Composable
fun ErrorStateCard(
  message: String,
  onRetry: (() -> Unit)? = null,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().border(1.dp, DangerRed.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
    shape = RoundedCornerShape(16.dp),
    color = Color(0xFFFEF2F2),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Something went wrong", style = MaterialTheme.typography.titleSmall, color = DangerRed)
        Text(message, style = MaterialTheme.typography.bodySmall, color = DarkNavy)
      }
      if (onRetry != null) {
        TextButton(onClick = onRetry) {
          Text("Retry", color = DangerRed, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun ConfirmDeleteDialog(
  title: String,
  message: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  isBusy: Boolean = false,
) {
  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = PureWhite,
          )
          Spacer(Modifier.width(8.dp))
          Text("Deleting...", color = PureWhite)
        } else {
          Text("Delete", color = PureWhite)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
    },
  )
}
