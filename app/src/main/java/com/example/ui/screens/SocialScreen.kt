package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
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
import com.example.data.CloudChatThread
import com.example.data.EmergencyContact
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
    isAdminMode: Boolean,
    unionContacts: List<EmergencyContact>,
    initialTab: Int = 0,
    onNavigateBack: () -> Unit,
    onSaveProfile: (String?, String, String, String, String, Uri?, Uri?, Boolean) -> Unit,
    onAddPost: (String, PostFeeling, Uri?) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenPostComments: (String?) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onOpenChatWith: (String?) -> Unit,
    onSendChatMessage: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dialerMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsMsg = stringResource(R.string.msg_sms_unavailable)

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showCreatePost by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<SocialProfile?>(null) }

    val activePeerProfile = uiState.activeChatPeerUid?.let { uid ->
        uiState.profiles.firstOrNull { it.id == uid }
    }
    val activePeerName = activePeerProfile?.name
        ?: uiState.chatThreads.firstOrNull { it.peerUid == uiState.activeChatPeerUid }?.peerName
        ?: "ইউনিয়ন সদস্য"

    BackHandler {
        if (uiState.activeChatPeerUid != null && selectedTab == 1) {
            onOpenChatWith(null)
        } else {
            onNavigateBack()
        }
    }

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
            IconButton(
                onClick = {
                    if (uiState.activeChatPeerUid != null && selectedTab == 1) onOpenChatWith(null)
                    else onNavigateBack()
                },
                modifier = Modifier.testTag("social_back_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (uiState.activeChatPeerUid != null && selectedTab == 1) activePeerName else "ইউনিয়ন সমাজ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (uiState.activeChatPeerUid != null && selectedTab == 1) "লাইভ চ্যাট" else "প্রোফাইল, ছবি পোস্ট ও লাইভ চ্যাট",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (uiState.activeChatPeerUid == null || selectedTab != 1) {
                IconButton(
                    onClick = { showCreatePost = true },
                    modifier = Modifier.testTag("social_header_add_post"),
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "নতুন ছবি পোস্ট", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (uiState.activeChatPeerUid != null && selectedTab == 1) {
            LiveChatRoom(
                myUid = uiState.currentProfile.id,
                peerName = activePeerName,
                messages = uiState.activeChatMessages,
                onSend = { text -> onSendChatMessage(uiState.activeChatPeerUid, activePeerName, text) },
            )
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "অনলাইন লাইভ মোড চালু: আপনার ছবি পোস্ট, লাইক, কমেন্ট ও চ্যাট সব গ্রামবাসীর ফোনে সাথে সাথে সিঙ্ক হচ্ছে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            val tabs = listOf("ফিড", "লাইভ চ্যাট", "প্রোফাইল")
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
                    isAdminMode = isAdminMode,
                    posts = uiState.posts,
                    onOpenComposer = { showCreatePost = true },
                    onOpenProfileTab = { selectedTab = 2 },
                    onToggleLike = onToggleLike,
                    onOpenComments = { postId -> onOpenPostComments(postId) },
                    onDeletePost = onDeletePost,
                    onMessageAuthor = { authorUid ->
                        if (authorUid.isNotBlank() && authorUid != uiState.currentProfile.id) {
                            onOpenChatWith(authorUid)
                            selectedTab = 1
                        }
                    },
                )

                1 -> LiveChatListTab(
                    myUid = uiState.currentProfile.id,
                    profiles = uiState.profiles,
                    threads = uiState.chatThreads,
                    contacts = unionContacts,
                    onOpenChat = { peerUid -> onOpenChatWith(peerUid) },
                    onCall = { phone -> openPhoneDialer(context, phone) { onShowMessage(dialerMsg) } },
                    onSms = { name, phone -> openSmsComposer(context, phone, "আসসালামু আলাইকুম $name") { onShowMessage(smsMsg) } },
                )

                2 -> SocialSingleProfileTab(
                    currentProfile = uiState.currentProfile,
                    myPosts = uiState.posts.filter { it.authorId == uiState.currentProfile.id },
                    onEditProfile = { prof ->
                        editingProfile = prof
                        showProfileSheet = true
                    },
                    onOpenComposer = { showCreatePost = true },
                    onDeletePost = onDeletePost,
                    onSignOut = onSignOut,
                )
            }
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

    val activeCommentPost = uiState.activeCommentPostId?.let { id ->
        uiState.posts.firstOrNull { it.id == id }?.copy(comments = uiState.activeComments)
    }
    if (activeCommentPost != null) {
        CommentsBottomSheet(
            post = activeCommentPost,
            onDismiss = { onOpenPostComments(null) },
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
    isAdminMode: Boolean,
    posts: List<SocialPost>,
    onOpenComposer: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onMessageAuthor: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileAvatarCircle(localPath = currentProfile.avatarLocalPath, sizeDp = 42, onClick = onOpenProfileTab)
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
                        OutlinedButton(onClick = onOpenComposer, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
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
                    subtitle = "উপরের ‘ছবি আপলোড’ বাটনে ট্যাপ করে সবার সাথে প্রথম ছবি ও অনুভূতি শেয়ার করুন।",
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                val canDelete = isAdminMode || post.authorId == currentProfile.id
                SocialPostCard(
                    post = post,
                    canDelete = canDelete,
                    canMessage = post.authorId.isNotBlank() && post.authorId != currentProfile.id,
                    onLike = { onToggleLike(post.id) },
                    onComment = { onOpenComments(post.id) },
                    onDelete = { onDeletePost(post.id) },
                    onMessage = { onMessageAuthor(post.authorId) },
                )
            }
        }
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    canDelete: Boolean,
    canMessage: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onDelete: () -> Unit,
    onMessage: () -> Unit,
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
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val subtitle = buildString {
                        append(post.authorVillage)
                        if (post.feeling != PostFeeling.NONE) append(" • ${post.feeling.emoji} ${post.feeling.labelBn}")
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "পোস্ট মুছুন", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (post.text.isNotBlank()) Text(text = post.text, style = MaterialTheme.typography.bodyLarge)

            val file = post.localImagePath?.let { File(it) }?.takeIf { it.exists() }
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = "পোস্টের ছবি",
                    contentScale = ContentScale.Crop,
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
                        Text("পছন্দ (${post.likeCount})", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(onClick = onComment, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "মন্তব্য", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        Text("মন্তব্য", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (canMessage) {
                    IconButton(onClick = onMessage) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "মেসেজ করুন", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveChatListTab(
    myUid: String,
    profiles: List<SocialProfile>,
    threads: List<CloudChatThread>,
    contacts: List<EmergencyContact>,
    onOpenChat: (String) -> Unit,
    onCall: (String) -> Unit,
    onSms: (String, String) -> Unit,
) {
    val others = profiles.filter { it.id != myUid }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (threads.isNotEmpty()) {
            item { Text("সাম্প্রতিক কথোপকথন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(threads, key = { it.id }) { thread ->
                Surface(
                    onClick = { onOpenChat(thread.peerUid) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(thread.peerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(thread.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item { Text("ইউনিয়নের সদস্যবৃন্দ (${others.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (others.isEmpty()) {
            item {
                Text(
                    "এখনও অন্য কোনো সদস্য লগইন করেননি। আপনার পরিবারের বা গ্রামের কেউ লগইন করলেই এখানে দেখা যাবে এবং সরাসরি চ্যাট করা যাবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(others, key = { it.id }) { member ->
                Surface(
                    onClick = { onOpenChat(member.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileAvatarCircle(localPath = member.avatarLocalPath, sizeDp = 42)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(member.villageOrWard, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = { onOpenChat(member.id) }, shape = RoundedCornerShape(10.dp)) {
                            Text("চ্যাট")
                        }
                    }
                }
            }
        }

        item { Text("জনপ্রতিনিধি ও কর্মকর্তাগণ (সরাসরি কল)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
        items(contacts, key = { it.id }) { contact ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(contact.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(contact.roleOrSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onSms(contact.name, contact.phoneNumber) }) {
                        Icon(Icons.Outlined.Sms, contentDescription = "এসএমএস", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onCall(contact.phoneNumber) }) {
                        Icon(Icons.Filled.Call, contentDescription = "কল", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveChatRoom(
    myUid: String,
    peerName: String,
    messages: List<SocialMessage>,
    onSend: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "$peerName-এর সাথে কথোপকথন শুরু করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == myUid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.widthIn(max = 280.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                            if (!isMine && msg.timeLabel.isNotBlank()) {
                                Text(
                                    msg.timeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("মেসেজ লিখুন...") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.weight(1f).testTag("live_chat_input"),
            )
            Surface(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(48.dp).testTag("live_chat_send_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "পাঠান", modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun SocialSingleProfileTab(
    currentProfile: SocialProfile,
    myPosts: List<SocialPost>,
    onEditProfile: (SocialProfile) -> Unit,
    onOpenComposer: () -> Unit,
    onDeletePost: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
                            AsyncImage(model = coverFile, contentDescription = "কভার ছবি", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(150.dp))
                        } else {
                            BundleAsyncImage(resId = R.drawable.img_village_hero, contentDescription = "কভার ছবি", modifier = Modifier.fillMaxWidth().height(150.dp))
                        }
                        Box(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                            ProfileAvatarCircle(localPath = currentProfile.avatarLocalPath, sizeDp = 76, hasBorder = true)
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InlineBadge("ভেরিফায়েড একক প্রোফাইল", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(currentProfile.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(currentProfile.villageOrWard, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        if (currentProfile.bio.isNotBlank()) {
                            Text(currentProfile.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { onEditProfile(currentProfile) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("প্রোফাইল সাজান")
                            }
                            FilledTonalButton(onClick = onOpenComposer, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ছবি পোস্ট")
                            }
                        }
                        OutlinedButton(onClick = onSignOut, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("লগআউট করুন")
                        }
                    }
                }
            }
        }

        item { Text("আমার পোস্ট ও ছবি (${myPosts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp)) }

        if (myPosts.isEmpty()) {
            item { Text("এখনও কোনো পোস্ট করা হয়নি।", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.text.ifBlank { "ছবি পোস্ট" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("পছন্দ: ${post.likeCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            AsyncImage(model = file, contentDescription = "প্রোফাইল ছবি", contentScale = ContentScale.Crop, modifier = Modifier.size(sizeDp.dp).clip(CircleShape))
        } else {
            Icon(imageVector = Icons.Outlined.Person, contentDescription = "প্রোফাইল", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding((sizeDp * 0.24f).dp))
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
