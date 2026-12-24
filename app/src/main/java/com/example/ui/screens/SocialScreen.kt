package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PostFeeling
import com.example.data.SocialMessage
import com.example.data.SocialPost
import com.example.data.SocialProfile
import com.example.ui.components.BundleAsyncImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBadge
import com.example.ui.components.openPhoneDialer
import com.example.ui.components.openSmsComposer
import com.example.ui.theme.LocalAmarGramColors
import com.example.ui.viewmodel.SocialUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialScreen(
    uiState: SocialUiState,
    initialTab: Int = 0,
    onNavigateBack: () -> Unit,
    onSaveProfile: (String?, String, String, String, String, Uri?, Uri?, Boolean) -> Unit,
    onSwitchProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onAddPost: (String, PostFeeling, Uri?) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onSendMessage: (String, String, Uri?) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dialerMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsMsg = stringResource(R.string.msg_sms_unavailable)

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var activeChatPeerId by remember { mutableStateOf<String?>(null) }
    var showCreatePost by remember { mutableStateOf(false) }
    var commentPostId by remember { mutableStateOf<String?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<SocialProfile?>(null) }

    val activeChatPeer = remember(activeChatPeerId, uiState.profiles) {
        activeChatPeerId?.let { id -> uiState.profiles.firstOrNull { it.id == id } }
    }

    if (activeChatPeer != null) {
        BackHandler { activeChatPeerId = null }
        val threadMessages = remember(uiState.messages, activeChatPeer.id) {
            uiState.messages.filter { it.threadPeerId == activeChatPeer.id }
        }
        SocialChatRoom(
            peer = activeChatPeer,
            currentProfile = uiState.currentProfile,
            messages = threadMessages,
            onBack = { activeChatPeerId = null },
            onCall = {
                if (activeChatPeer.phoneNumber.isNotBlank()) {
                    openPhoneDialer(context, activeChatPeer.phoneNumber) { onShowMessage(dialerMsg) }
                } else {
                    onShowMessage("এই প্রোফাইলে ফোন নম্বর যোগ করা হয়নি")
                }
            },
            onSms = {
                if (activeChatPeer.phoneNumber.isNotBlank()) {
                    openSmsComposer(context, activeChatPeer.phoneNumber, "আসসালামু আলাইকুম ${activeChatPeer.name}") {
                        onShowMessage(smsMsg)
                    }
                } else {
                    onShowMessage("এই প্রোফাইলে ফোন নম্বর যোগ করা হয়নি")
                }
            },
            onSend = { text, imgUri -> onSendMessage(activeChatPeer.id, text, imgUri) },
            onDeleteMessage = onDeleteMessage,
            modifier = modifier,
        )
        return
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("social_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ইউনিয়ন সমাজ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "প্রোফাইল, ছবি পোস্ট ও কথোপকথন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { showCreatePost = true },
                modifier = Modifier.testTag("social_header_add_post"),
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "নতুন ছবি পোস্ট", tint = MaterialTheme.colorScheme.primary)
            }
        }

        // Honest Local Storage Banner
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "ফোন স্টোরেজ মোড: আপনার প্রোফাইল, ছবি পোস্ট ও চ্যাট এই ফোনেই সেভ হচ্ছে। অন্য ফোনে লাইভ দেখাতে অনলাইন সার্ভার লাগবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        // Segmented Tabs
        val tabs = listOf("ফিড", "চ্যাট", "প্রোফাইল")
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            tabs.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    modifier = Modifier.testTag("social_tab_$index"),
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> SocialFeedTab(
                currentProfile = uiState.currentProfile,
                posts = uiState.posts,
                profiles = uiState.profiles,
                onOpenComposer = { showCreatePost = true },
                onOpenProfileTab = { selectedTab = 2 },
                onToggleLike = onToggleLike,
                onOpenComments = { commentPostId = it },
                onDeletePost = onDeletePost,
                onCallAuthor = { phone ->
                    if (phone.isNotBlank()) openPhoneDialer(context, phone) { onShowMessage(dialerMsg) }
                },
            )

            1 -> SocialChatListTab(
                profiles = uiState.profiles,
                currentProfile = uiState.currentProfile,
                messages = uiState.messages,
                onOpenChat = { peerId -> activeChatPeerId = peerId },
                onAddProfile = {
                    editingProfile = null
                    showProfileSheet = true
                },
            )

            2 -> SocialProfileTab(
                currentProfile = uiState.currentProfile,
                allProfiles = uiState.profiles,
                myPosts = uiState.posts.filter { it.authorId == uiState.currentProfile.id },
                onEditProfile = { prof ->
                    editingProfile = prof
                    showProfileSheet = true
                },
                onAddNewProfile = {
                    editingProfile = null
                    showProfileSheet = true
                },
                onSwitchProfile = onSwitchProfile,
                onDeleteProfile = onDeleteProfile,
                onOpenComposer = { showCreatePost = true },
                onDeletePost = onDeletePost,
            )
        }
    }

    if (showCreatePost) {
        CreatePostSheet(
            author = uiState.currentProfile,
            onDismiss = { showCreatePost = false },
            onSubmit = { text, feeling, uri ->
                onAddPost(text, feeling, uri)
                showCreatePost = false
            },
        )
    }

    val activeCommentPost = commentPostId?.let { id -> uiState.posts.firstOrNull { it.id == id } }
    if (activeCommentPost != null) {
        CommentsBottomSheet(
            post = activeCommentPost,
            onDismiss = { commentPostId = null },
            onAddComment = { text -> onAddComment(activeCommentPost.id, text) },
        )
    }

    if (showProfileSheet) {
        EditSocialProfileSheet(
            initialProfile = editingProfile,
            onDismiss = { showProfileSheet = false },
            onSave = { id, name, village, bio, phone, avatarUri, coverUri, setCurrent ->
                onSaveProfile(id, name, village, bio, phone, avatarUri, coverUri, setCurrent)
                showProfileSheet = false
            },
        )
    }
}

@Composable
private fun SocialFeedTab(
    currentProfile: SocialProfile,
    posts: List<SocialPost>,
    profiles: List<SocialProfile>,
    onOpenComposer: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onCallAuthor: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Facebook-style Composer Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileAvatarCircle(
                            localPath = currentProfile.avatarLocalPath,
                            sizeDp = 42,
                            onClick = onOpenProfileTab,
                        )
                        Surface(
                            onClick = onOpenComposer,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f).testTag("social_composer_prompt"),
                        ) {
                            Text(
                                text = "আপনার মনের কথা বা ছবি শেয়ার করুন...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onOpenComposer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("social_upload_photo_quick"),
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ছবি আপলোড")
                        }
                        OutlinedButton(
                            onClick = onOpenComposer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("😊 অনুভূতি")
                        }
                    }
                }
            }
        }

        if (posts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = "এখনও কোনো পোস্ট নেই",
                    subtitle = "উপরের ‘ছবি আপলোড’ বাটনে ট্যাপ করে আপনার প্রথম ছবি ও অনুভূতি শেয়ার করুন।",
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                val authorPhone = profiles.firstOrNull { it.id == post.authorId }?.phoneNumber.orEmpty()
                SocialPostCard(
                    post = post,
                    authorPhone = authorPhone,
                    onLike = { onToggleLike(post.id) },
                    onComment = { onOpenComments(post.id) },
                    onDelete = { onDeletePost(post.id) },
                    onCall = { onCallAuthor(authorPhone) },
                )
            }
        }
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    authorPhone: String,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit,
) {
    val extraColors = LocalAmarGramColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileAvatarCircle(localPath = post.authorAvatarPath, sizeDp = 42)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (post.isExample) {
                            InlineBadge("নমুনা", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                    val subtitle = buildString {
                        append(post.authorVillage)
                        if (post.feeling != PostFeeling.NONE) {
                            append(" • ${post.feeling.emoji} ${post.feeling.labelBn}")
                        }
                        if (post.timeLabel.isNotBlank()) {
                            append(" • ${post.timeLabel}")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "পোস্ট মুছুন", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }

            if (post.text.isNotBlank()) {
                Text(text = post.text, style = MaterialTheme.typography.bodyLarge)
            }

            val file = post.localImagePath?.let { File(it) }?.takeIf { it.exists() }
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = "পোস্টের ছবি",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(14.dp)),
                )
            } else if (post.fallbackDrawableRes != null) {
                BundleAsyncImage(
                    resId = post.fallbackDrawableRes,
                    contentDescription = "পোস্টের ছবি",
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(14.dp)),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = onLike, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (post.likedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "পছন্দ",
                            tint = if (post.likedByMe) extraColors.emergency else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "ভালো লাগা (${post.likeCount})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (post.likedByMe) extraColors.emergency else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(onClick = onComment, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "মন্তব্য", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        Text("মন্তব্য (${post.comments.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (authorPhone.isNotBlank()) {
                    IconButton(onClick = onCall) {
                        Icon(Icons.Filled.Call, contentDescription = "কল করুন", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialChatListTab(
    profiles: List<SocialProfile>,
    currentProfile: SocialProfile,
    messages: List<SocialMessage>,
    onOpenChat: (String) -> Unit,
    onAddProfile: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedButton(
                onClick = onAddProfile,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("social_add_member_chat_btn"),
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("নতুন সদস্য / পরিচিত প্রোফাইল যোগ করুন")
            }
        }

        val peers = profiles.filter { it.id != currentProfile.id }
        if (peers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "চ্যাট করার জন্য এখনও অন্য প্রোফাইল নেই",
                    subtitle = "উপরের বাটন থেকে অন্য সদস্যের প্রোফাইল যোগ করুন। এই ফোনে নিজের ও অন্য প্রোফাইলের মধ্যে মেসেজ ও ছবি আদান-প্রদান করা যাবে।",
                )
            }
        } else {
            items(peers, key = { it.id }) { peer ->
                val lastMsg = messages.lastOrNull { it.threadPeerId == peer.id }
                Surface(
                    onClick = { onOpenChat(peer.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ProfileAvatarCircle(localPath = peer.avatarLocalPath, sizeDp = 48)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(peer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = lastMsg?.let { it.text.ifBlank { "📷 ছবি" } } ?: peer.villageOrWard,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "চ্যাট খুলুন", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialChatRoom(
    peer: SocialProfile,
    currentProfile: SocialProfile,
    messages: List<SocialMessage>,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onSms: () -> Unit,
    onSend: (String, Uri?) -> Unit,
    onDeleteMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }

    Column(modifier = modifier.fillMaxSize().widthIn(max = 840.dp)) {
        // Chat Room Header
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                ProfileAvatarCircle(localPath = peer.avatarLocalPath, sizeDp = 40)
                Column(modifier = Modifier.weight(1f)) {
                    Text(peer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(peer.villageOrWard, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                IconButton(onClick = onCall) {
                    Icon(Icons.Filled.Call, contentDescription = "কল", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onSms) {
                    Icon(Icons.Outlined.Sms, contentDescription = "এসএমএস", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Messages List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = "${peer.name}-কে প্রথম মেসেজ পাঠান",
                        subtitle = "নিচে লিখে অথবা ছবি নির্বাচন করে কথোপকথন শুরু করুন।",
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentProfile.id
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val file = msg.localImagePath?.let { File(it) }?.takeIf { it.exists() }
                                if (file != null) {
                                    AsyncImage(
                                        model = file,
                                        contentDescription = "মেসেজের ছবি",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.width(210.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                if (msg.text.isNotBlank()) {
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Surface(
                                        onClick = { onDeleteMessage(msg.id) },
                                        color = androidx.compose.ui.graphics.Color.Transparent,
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (pickedUri != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(
                            model = pickedUri,
                            contentDescription = "নির্বাচিত ছবি",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Text("ছবি সংযুক্ত হয়েছে", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { pickedUri = null }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "ছবি সরান")
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "ছবি পাঠান", tint = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("মেসেজ লিখুন...") },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = {
                            if (draft.isNotBlank() || pickedUri != null) {
                                onSend(draft, pickedUri)
                                draft = ""
                                pickedUri = null
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "পাঠান", modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialProfileTab(
    currentProfile: SocialProfile,
    allProfiles: List<SocialProfile>,
    myPosts: List<SocialPost>,
    onEditProfile: (SocialProfile) -> Unit,
    onAddNewProfile: () -> Unit,
    onSwitchProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenComposer: () -> Unit,
    onDeletePost: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Profile Header Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        val coverFile = currentProfile.coverLocalPath?.let { File(it) }?.takeIf { it.exists() }
                        if (coverFile != null) {
                            AsyncImage(
                                model = coverFile,
                                contentDescription = "কভার ছবি",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(150.dp),
                            )
                        } else {
                            BundleAsyncImage(
                                resId = R.drawable.img_village_hero,
                                contentDescription = "কভার ছবি",
                                modifier = Modifier.fillMaxWidth().height(150.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            ProfileAvatarCircle(localPath = currentProfile.avatarLocalPath, sizeDp = 76, hasBorder = true)
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(currentProfile.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(currentProfile.villageOrWard, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        if (currentProfile.bio.isNotBlank()) {
                            Text(currentProfile.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (currentProfile.phoneNumber.isNotBlank()) {
                            Text("ফোন: ${currentProfile.phoneNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onEditProfile(currentProfile) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("social_edit_my_profile_btn"),
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("প্রোফাইল সাজান")
                            }
                            FilledTonalButton(
                                onClick = onOpenComposer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ছবি পোস্ট")
                            }
                        }
                    }
                }
            }
        }

        // All Profiles Switcher
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("এই ফোনের প্রোফাইলসমূহ (${allProfiles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onAddNewProfile, shape = CircleShape) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন প্রোফাইল")
                }
            }
        }

        items(allProfiles, key = { it.id }) { prof ->
            Surface(
                onClick = { onSwitchProfile(prof.id) },
                shape = RoundedCornerShape(14.dp),
                color = if (prof.isCurrentUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, if (prof.isCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileAvatarCircle(localPath = prof.avatarLocalPath, sizeDp = 42)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prof.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(prof.villageOrWard, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (prof.isCurrentUser) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "সক্রিয়", tint = MaterialTheme.colorScheme.primary)
                    } else if (allProfiles.size > 1) {
                        IconButton(onClick = { onDeleteProfile(prof.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Text("আমার পোস্ট ও ছবি (${myPosts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        }

        if (myPosts.isEmpty()) {
            item {
                Text("এখনও এই প্রোফাইল থেকে কোনো পোস্ট করা হয়নি।", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(myPosts, key = { it.id }) { post ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val file = post.localImagePath?.let { File(it) }?.takeIf { it.exists() }
                        if (file != null) {
                            AsyncImage(model = file, contentDescription = "পোস্ট", contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                        } else if (post.fallbackDrawableRes != null) {
                            BundleAsyncImage(resId = post.fallbackDrawableRes, contentDescription = "পোস্ট", modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.text.ifBlank { "ছবি পোস্ট" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("ভালো লাগা: ${post.likeCount} • মন্তব্য: ${post.comments.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeletePost(post.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "পোস্ট মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatarCircle(
    localPath: String?,
    sizeDp: Int,
    hasBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val file = localPath?.let { File(it) }?.takeIf { it.exists() }
    val content: @Composable () -> Unit = {
        if (file != null) {
            AsyncImage(
                model = file,
                contentDescription = "প্রোফাইল ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(sizeDp.dp).clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = "প্রোফাইল",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding((sizeDp * 0.24f).dp),
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = if (hasBorder) BorderStroke(3.dp, MaterialTheme.colorScheme.surface) else null,
            modifier = Modifier.minimumInteractiveComponentSize().size(sizeDp.dp),
            content = content,
        )
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = if (hasBorder) BorderStroke(3.dp, MaterialTheme.colorScheme.surface) else null,
            modifier = Modifier.size(sizeDp.dp),
            content = content,
        )
    }
}
