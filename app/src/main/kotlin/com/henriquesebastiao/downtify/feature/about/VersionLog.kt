package com.henriquesebastiao.downtify.feature.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.henriquesebastiao.downtify.BuildConfig
import com.henriquesebastiao.downtify.R
import com.henriquesebastiao.downtify.core.designsystem.component.DowntifyIcons
import com.henriquesebastiao.downtify.core.designsystem.component.Tag
import com.henriquesebastiao.downtify.core.designsystem.component.TagTone
import com.henriquesebastiao.downtify.core.designsystem.theme.Spacing
import com.henriquesebastiao.downtify.ui.common.PuffSheet

internal data class VersionEntry(
    val version: String,
    val headline: String,
    val added: String? = null,
    val improved: String? = null,
    val fixed: String? = null,
)

// Bundle the notes with the APK so the log works offline and only covers shipped changes.
internal val versionLog = listOf(
    VersionEntry(
        "0.11.69", "Vehicle mode",
        added = "Turn on Vehicle mode in Appearance for big artwork and one-tap controls in landscape. Turn upright or tap Close to return.",
        improved = "Pages, settings, lyrics and the queue glide into place with the same motion as the mini player.",
    ),
    VersionEntry(
        "0.11.68", "Faster offline downloads",
        added = "Pause and resume albums, playlists and Liked Songs from the progress ring or Downloads. Partial files stay on your phone.",
        improved = "Downloads write in blocks and avoid scanning your entire offline library after every song.",
    ),
    VersionEntry(
        "0.11.67", "Smoother lyrics",
        improved = "The glow glides across each word and absorbs small playback timing corrections while keeping the original word timings.",
    ),
    VersionEntry(
        "0.11.66", "A tidier Settings page",
        improved = "Find preferences in three groups: Personal, Listening, and App & server.",
    ),
    VersionEntry(
        "0.11.65", "Arrange your bottom bar",
        improved = "Drag shortcuts between your bar and available buttons, reorder them and save a layout with one to five buttons.",
    ),
    VersionEntry(
        "0.11.64", "Background downloads",
        improved = "Save playlists while using other apps and see live transfer speeds on your playlist, in Downloads and in the download notification.",
    ),
    VersionEntry(
        "0.11.63", "Your library order",
        improved = "Reorder all five Library tabs in Appearance and swipe again while the previous page is still moving.",
    ),
    VersionEntry(
        "0.11.62", "App icon studio",
        improved = "Choose a Simply Sound icon from all eight Theme Studio palettes, or colour the background, ring and play symbol yourself.",
    ),
    VersionEntry(
        "0.11.61", "Download progress",
        improved = "A ring around the download icon fills as songs are saved on your phone.",
    ),
    VersionEntry(
        "0.11.60", "Server downloads",
        improved = "See your account’s server storage, retry individual failures or retry them together. Admin accounts show unlimited usage and their own queue.",
    ),
    VersionEntry(
        "0.11.59", "Local Files",
        improved = "Open audio files directly or choose Library → + to add songs from your phone. Play them locally, add them to playlists or upload a copy to your server.",
    ),
    VersionEntry(
        "0.11.58", "Landscape player",
        improved = "Rotate your phone for side-by-side artwork and larger playback controls. Smaller Android Auto screens now have quicker access to playlists.",
    ),
    VersionEntry(
        "0.11.57", "Swipe down to close playlists",
        improved = "Pull down on the playlist header or from the top of the song list to close. Refresh is beside the menu.",
    ),
    VersionEntry(
        "0.11.56", "Friends leaderboard",
        improved = "Compare plays and listening time with friends from the new Leaderboard in Listening stats.",
    ),
    VersionEntry(
        "0.11.55", "Download preferences",
        improved = "Manage automatic downloads for Liked songs and set an offline download speed limit in Settings → Downloads.",
    ),
    VersionEntry(
        "0.11.54", "Home",
        improved = "Removed the extra Your shows shortcut below Similar tracks. Podcasts is still available at the top of Home.",
    ),
    VersionEntry(
        "0.11.53", "Round buttons",
        improved = "Back buttons stay round when you press them, with a soft ripple to show the tap.",
    ),
    VersionEntry(
        "0.11.52", "Account settings",
        improved = "Sign out now has its own row at the bottom of Settings → Account.",
    ),
    VersionEntry(
        "0.11.51", "Room navigation",
        improved = "The Rooms back and collapse buttons stay at the top left, even on unfolded phones and tablets.",
    ),
    VersionEntry(
        "0.11.50", "Edge-to-edge backgrounds",
        improved = "Your wallpaper now continues behind the title and status bar on AI DJ, Downloads and other pages, even as you scroll.",
    ),
    VersionEntry(
        "0.11.49", "Match local music",
        improved = "Open a Spotify playlist link and tap Find on this phone. Review matching local songs together and import them in playlist order.",
    ),
    VersionEntry(
        "0.11.48", "Your bottom bar",
        improved = "Choose and reorder two to five shortcuts in Settings → Appearance → Bottom bar. Add AI DJ, Downloads or Friends and keep the same layout on your other Android devices.",
    ),
    VersionEntry(
        "0.11.47", "Swipe through your Library",
        improved = "Swipe left or right between Songs, Albums, Artists, Playlists and Liked songs. Swipe from the left edge to open the side menu.",
    ),
    VersionEntry(
        "0.11.46", "Theme sync",
        improved = "Turn on Sync this image in Theme Studio to use a photo or GIF on your other Android devices. Updating an unrelated setting keeps your newer theme intact.",
    ),
    VersionEntry(
        "0.11.45", "Your Library",
        improved = "Choose Songs, Albums, Artists, Playlists or Liked songs as your starting tab in Settings → Appearance → Library opens on.",
    ),
    VersionEntry(
        "0.11.44", "Automatic lyric timing",
        improved = "Lyrics follow the playback clock more closely when you open the player or seek. Updated servers can correct timing against the recording automatically.",
    ),
    VersionEntry(
        "0.11.43", "Back to Home",
        improved = "Fixed a blank screen when you tap your profile picture quickly after leaving AI DJ or another page.",
    ),
    VersionEntry(
        "0.11.42", "App icons",
        improved = "Choose a new app icon and drawer name in Appearance, or crop your own picture and name a home screen shortcut.",
    ),
    VersionEntry(
        "0.11.41", "Chat studio",
        improved = "Open Chat studio from a conversation to preview animated wallpapers, import a GIF, tune bubble colours and adjust text size. Each chat can have its own look.",
    ),
    VersionEntry(
        "0.11.40", "Music in Friends",
        improved = "The mini player stays with you in chats. Tap shared songs to play, pause or resume. Photos, GIFs and videos reuse downloads while the conversation is open.",
    ),
    VersionEntry(
        "0.11.39", "AI DJ sign-in",
        improved = "Connect ChatGPT once across devices with the updated server. Sign-in copies just the letters and numbers and keeps your code visible in supported browsers.",
    ),
    VersionEntry(
        "0.11.38", "Weekly charts",
        improved = "Your top songs this week fits two columns on wider screens. Long song titles and artist names stay inside their own column.",
    ),
    VersionEntry(
        "0.11.37", "Keep music playing",
        improved = "Turn on Keep music playing in Settings → Playback to listen while recording voice notes. This also lets audio from other apps play alongside your music.",
    ),
    VersionEntry(
        "0.11.36", "Smoother DJ chat",
        improved = "The microphone and Send stay in place as you type. The waveform, attachments and playback bar ease in and out as you use them.",
    ),
    VersionEntry(
        "0.11.35", "Live listening",
        improved = "See moving bars beside the song a friend is playing, in Friends and in your chat. Retry failed photos, check playlist runtimes and fan counts in Search, and use bottom tabs on foldables.",
    ),
    VersionEntry(
        "0.11.34", "Playlists and friends",
        improved = "Find public playlists in Search. See cover art on shared music, choose colours for each chat and invite friends when starting a jam. Finished playlists show a simple song count.",
    ),
    VersionEntry(
        "0.11.33", "Your AI DJ",
        improved = "Tap the mic to dictate a message, then edit it before sending. The player sits above the chat bar. Name your DJ in Settings → AI.",
    ),
    VersionEntry(
        "0.11.32", "A fresh start on each tab",
        improved = "Switch between Home, Search and Library to start at the top again. Back from a playlist or album still returns you to your place.",
    ),
    VersionEntry(
        "0.11.31", "Covers in motion",
        improved = "Tap a playlist, album or podcast show to see its cover grow into the page. Go back and it settles into the tile you opened.",
    ),
    VersionEntry(
        "0.11.30", "Swipe to open the menu",
        improved = "Swipe right across Home, Search or Library to open the side menu. On Home, swipe back to All first. A scrolled carousel moves back to the start before the next swipe opens the menu.",
    ),
    VersionEntry(
        "0.11.29", "Smaller chat bubbles",
        improved = "Friends chats group messages by sender and day. Times fit beside your message when there’s room, and the double ticks turn green when your friend has read it.",
    ),
    VersionEntry(
        "0.11.28", "Now Playing gestures",
        improved = "Swipe up from the mini player to expand the artwork and pull down to bring it back. The profile drawer no longer interrupts the swipe.",
    ),
    VersionEntry(
        "0.11.27", "Mini player",
        improved = "Messages and Undo now appear above the mini player or keyboard. Search and Similar results scroll clear of the controls.",
    ),
    VersionEntry(
        "0.11.26", "AI DJ chat",
        improved = "The AI DJ message box now sits just above the keyboard while you type and stays clear of the mini player when the keyboard closes.",
    ),
    VersionEntry(
        "0.11.25", "Listen together",
        improved = "Scroll down in a room for lyrics, the shared queue and artist details. Tap a library song to play it for everyone or use Add to queue from its menu. Jump back in now shows up to two recent playlists and four songs.",
    ),
    VersionEntry(
        "0.11.24", "Smoother lyrics",
        improved = "Follow each word with a soft white glow. The preview scrolls smoothly as lines wrap. Seek, skip tracks or pause beneath the lyrics, even in full screen.",
    ),
    VersionEntry(
        "0.11.23", "Playlist progress",
        improved = "See how many songs have downloaded on the server. Pull down in a playlist to refresh its tracks and progress. Active imports update while you watch.",
    ),
    VersionEntry(
        "0.11.22", "Compact downloads",
        improved = "Storage usage and your limit sit together. Smaller covers and tighter rows fit more downloads on screen. Server details take up less space too.",
    ),
    VersionEntry(
        "0.11.21", "Friends on air",
        added = "A green dot shows when a friend is online. Their profile shows the song playing now or the last song they played. Turn off Share listening activity in Edit profile to hide both.",
        improved = "Send songs through chat or the share menu.",
    ),
    VersionEntry(
        "0.11.20", "Simpler glasses controls",
        improved = "Simply Sound no longer requests the glasses microphone or takes over the capture button. Bluetooth playback controls work as before. Meta manages the Music shortcut and default apps.",
    ),
    VersionEntry(
        "0.11.19", "Swipe between pages",
        improved = "Swiping across songs no longer adds them to your queue by default. Use Add to queue in the song menu, or turn on Swipe to add to queue in Settings → Playback.",
    ),
    VersionEntry(
        "0.11.18", "Menus match your theme",
        fixed = "Audio output, the sleep timer and other player menus keep your app colours, even when the album art changes.",
    ),
    VersionEntry(
        "0.11.17", "Simpler sign-up",
        added = "Choose an email and username, then enter your password twice before we send your verification code.",
        improved = "Username fields stay clear of the @ symbol. You can still paste a full handle, and profiles keep the @.",
    ),
    VersionEntry(
        "0.11.16", "Ask for music",
        added = "Connect your glasses in Devices and try a spoken request for a song, artist, album or playlist from your library. You choose when the glasses listen.",
        improved = "Add friend shows a small spinner in the middle while results load.",
    ),
    VersionEntry(
        "0.11.15", "Smoother side menu",
        improved = "A shorter swipe from a wider area near the edge opens the menu. Rows that fit on screen let the swipe through.",
        fixed = "The menu slides into place without bouncing or restarting when you tap your profile picture twice.",
    ),
    VersionEntry(
        "0.11.14", "Simpler device controls",
        added = "Set a glasses control to resume music or switch playlists. On Android 10 and up, try the optional Meta AI connection in Developer Mode.",
        improved = "Every Settings page has a short description. Devices keeps audio output and PC sign-in within reach.",
    ),
    VersionEntry(
        "0.11.13", "More to explore on Home",
        added = "Browse trending songs, your most played tracks from the last seven days, artists and podcasts. Pick a song to find similar tracks.",
        improved = "Your two most recently played playlists lead Jump back in. Carousel edges fade gently as you reach the end.",
    ),
    VersionEntry(
        "0.11.12", "AI DJ",
        improved = "Open Settings → AI to manage ChatGPT, listening history, liked songs and suggested replies. The clock in AI DJ still opens your previous chats.",
        fixed = "Reopening ChatGPT sign-in now resumes your connection. A previous request can finish before the DJ handles your next message.",
    ),
    VersionEntry(
        "0.11.11", "Theme studio and settings",
        added = "Import animated GIFs, share your look with friends and resize the app from 75% to 125%. Personal background images stay on your device.",
        improved = "Find Sign out and Updates in Settings. New downloads default to a 10 GB limit. Notification controls have a new song preview and matching buttons.",
    ),
    VersionEntry(
        "0.11.10", "Email verification",
        added = "New listeners enter a six-digit email code before requesting approval. You can correct the address or ask for a fresh code.",
    ),
    VersionEntry(
        "0.11.9", "Friends",
        improved = "Tap anywhere on a friend’s row to open your chat. Tap their photo or name in the chat to view their profile.",
    ),
    VersionEntry(
        "0.11.8", "Glasses controls",
        improved = "The playback guide follows your button choices. Hold actions now work with slower releases, and a new playback command cancels a pending tap.",
    ),
    VersionEntry(
        "0.11.7", "Devices",
        added = "Open Settings → Devices to scan a PC sign-in code, choose your audio output or link Bluetooth glasses. Check the active audio route and customise media buttons that reach Android.",
    ),
    VersionEntry(
        "0.11.6", "A better chat",
        improved = "The message field sits just above the keyboard. Tap + for a compact row of photos, GIFs, videos and songs. One tick means sent, two mean delivered, and blue ticks mean seen.",
    ),
    VersionEntry(
        "0.11.5", "Listening now",
        added = "See who’s online and what friends are playing in Friends, chats and profiles. Change who can see your activity with Share live activity in Edit profile.",
    ),
    VersionEntry(
        "0.11.4", "Follow the words",
        added = "A soft glow follows each word in synced lyrics. Tap the expand icon in Lyrics to fill the screen with the words and cover art. Timing is estimated when only line times are available.",
    ),
    VersionEntry(
        "0.11.3", "Bring your own tracks",
        added = "Open a Spotify album or playlist and add original audio from your device, including tracks Spotify leaves out of shared links.",
    ),
    VersionEntry(
        "0.11.2", "More below Now Playing",
        added = "Scroll down for live lyrics, more songs and the story behind the artist. Tap the lyrics for the full view.",
    ),
    VersionEntry(
        "0.11.1", "Explore an artist’s releases",
        added = "Browse albums, EPs and singles beyond your library. Open a release to see its tracks and download the missing ones to your server.",
    ),
    VersionEntry(
        "0.11.0", "Friends and room invites",
        added = "Tap a message or room notification to open the chat. Join or decline an invitation right there.",
        improved = "Friends with an active room invitation move to the top of your list.",
        fixed = "Signing in with a pending account now shows its approval status.",
    ),
    VersionEntry(
        "0.10.48", "Easier account details",
        improved = "Type your date of birth as eight digits and the slashes appear automatically. Usernames now show an @ for you.",
    ),
    VersionEntry(
        "0.10.47", "A simpler Friends screen",
        improved = "Tap the small person with a plus in the top right of Friends to find someone by username.",
    ),
    VersionEntry(
        "0.10.46", "Easier updates",
        added = "Catch up on changes after each update, even when you’re offline.",
        improved = "Simply Sound checks for updates when you open it. See the size and follow the download while your music plays.",
    ),
    VersionEntry(
        "0.10.45", "AI DJ conversations",
        added = "Reopen previous chats and playlist drafts. Tap the waveform to choose what AI DJ uses.",
        improved = "AI DJ stays ready when you return. Connect copies your one-time code and opens OpenAI for you.",
    ),
    VersionEntry(
        "0.10.44", "Your listening history",
        added = "Your listening history, recent picks, queue and personal preferences follow your server account.",
        improved = "New accounts start with an empty history. Jump back in only shows music you’ve played.",
    ),
    VersionEntry(
        "0.10.43", "Invite friends to listen",
        added = "Invite friends directly from Rooms. Join or decline in the app and see everyone’s profile photos.",
        improved = "Rooms now uses the album colours, artwork and playback controls from Now Playing.",
    ),
    VersionEntry(
        "0.10.42", "Listen together",
        improved = "Rooms puts the album cover and host controls up front. Open the queue, add a song or see who’s listening with a tap.",
    ),
    VersionEntry(
        "0.10.41", "Chat with AI DJ",
        added = "Ask music questions, tap quick replies and attach songs from your library. Play recommendations in chat and review a mix before saving it.",
    ),
    VersionEntry(
        "0.10.40", "Account details",
        added = "Manage your name, username, email and date of birth in Settings. If you don’t have an email yet, you can add one when the app opens.",
    ),
    VersionEntry(
        "0.10.39", "Animated profile banners",
        added = "Choose a GIF with the banner pencil. Preview it while you crop, then see it loop on your profile and in the side menu.",
    ),
    VersionEntry(
        "0.10.38", "Your personal AI DJ",
        added = "Connect ChatGPT from AI DJ in the side menu. Choose your sources, refine the mix and review up to 100 songs before saving.",
    ),
    VersionEntry(
        "0.10.37", "See what plays next",
        improved = "Tap the arrows to shuffle, loop one song or play in order. The active mode lights up across your music screens.",
        fixed = "Changing mode keeps your song, queue and playback position.",
    ),
    VersionEntry(
        "0.10.36", "Share music with friends",
        improved = "Search your friends, send songs, albums and playlists to recent chats, or copy a link and share it in another app.",
    ),
    VersionEntry(
        "0.10.35", "One player for every home screen",
        improved = "Resize the widget in either direction. It picks up the colours of your cover art and makes room for playable albums as it grows.",
    ),
    VersionEntry(
        "0.10.34", "Log in with your phone",
        improved = "Choose QR code on the web login screen, scan with your camera and check the device and matching number before approving.",
    ),
    VersionEntry(
        "0.10.33", "Forgot your password?",
        improved = "Request a six-digit code at your linked email address and choose a new password on servers with email recovery enabled.",
    ),
    VersionEntry(
        "0.10.32", "Undo a queue addition",
        improved = "Swiped a song by mistake? Tap Undo on the Added to queue message to remove just that copy.",
    ),
    VersionEntry(
        "0.10.31", "Quieter side menu",
        fixed = "Side menu shortcuts stay neutral when you tap them, with no green flash as the menu closes.",
    ),
    VersionEntry(
        "0.10.30", "Pull to refresh Friends",
        improved = "Swipe down at the top of Friends to check for new requests, messages and shared songs.",
    ),
    VersionEntry(
        "0.10.29", "Centred notification controls",
        improved = "Choose three or five buttons in Playback settings. The two outer buttons hide together when either action is unavailable.",
    ),
    VersionEntry(
        "0.10.28", "Open server downloads",
        fixed = "Tap a server download to see the song and its status. Play it or visit its album or artist once it appears in your library.",
    ),
    VersionEntry(
        "0.10.27", "Your listening stats",
        added = "Explore plays by date, replay your top songs and open your most played artists.",
        improved = "Listening stats now update as you listen, with a themed record and a clearer breakdown of plays, songs and artists.",
    ),
    VersionEntry(
        "0.10.26", "Mini-player progress",
        added = "A slim bar along the bottom of the mini-player shows how far you are through a song or episode.",
    ),
    VersionEntry(
        "0.10.25", "Simply Sound in Settings",
        improved = "Server settings, connection messages and appearance options now use the Simply Sound name in every language.",
    ),
    VersionEntry(
        "0.10.24", "More room for songs",
        improved = "Smaller covers and controls leave more room for song titles. Track menus stay centred as you play or pause.",
    ),
    VersionEntry(
        "0.10.23", "Original cover art",
        improved = "Album and playlist links show the original artwork when available. Missing covers use a collage of up to four track covers.",
    ),
    VersionEntry(
        "0.10.22", "Artists in Now Playing",
        added = "Tap the artist below a song title to open their profile. On collaborations, choose which artist to explore.",
    ),
    VersionEntry(
        "0.10.21", "Explore artists",
        added = "Search your library first, then explore artists, songs and releases beyond it. Open a release for the full tracklist.",
    ),
    VersionEntry(
        "0.10.20", "Swipe through Home",
        added = "Swipe left or right between All, Music, Podcasts and Audiobooks, or tap a tab to jump straight there.",
    ),
    VersionEntry(
        "0.10.19", "Playback and empty tabs",
        fixed = "Pausing keeps the audio output icon on the last connected device. Headphones no longer appear by default.",
        improved = "Empty Podcasts and Audiobooks tabs now share a centred layout with grey icons.",
    ),
    VersionEntry(
        "0.10.18", "Side menu",
        improved = "Side menu icons now use a softer grey in light and dark themes. The current page keeps its highlighted row.",
    ),
    VersionEntry(
        "0.10.17", "Conversations",
        added = "Share texts, emojis, GIFs, photos, videos and music in one chat with each friend.",
        improved = "Tap Add friend and start typing a username. See profile pictures and matching handles as you type.",
    ),
    VersionEntry(
        "0.10.16", "Your music profile",
        added = "Pin up to three songs, reorder them and play them together. Tap your listening totals for more detail. Sharing totals with friends is optional.",
        improved = "Pencils on your banner and profile picture open a crop preview. Drag and zoom to get the framing right.",
    ),
    VersionEntry(
        "0.10.15", "Theme studio",
        added = "Preview, save and share looks in Settings under Appearance. Pick colours, animated backgrounds or a private photo.",
        improved = "Adjust type size, rounded corners and whether the player follows your album art.",
    ),
    VersionEntry(
        "0.10.14", "Notification controls",
        added = "Choose Shuffle, Like song, Repeat song or None for each outer button in Settings under Playback.",
        fixed = "Previous, Play or Pause and Next keep their places. Tap Next on the final song to return to the start of the queue.",
    ),
    VersionEntry(
        "0.10.13", "Playlist controls",
        added = "Playlists have four-cover collages, custom photos, sharing and a menu to rename a playlist or start a Jam.",
        improved = "Smaller download controls and song rows. Home, Search and Library stay visible while browsing your library.",
    ),
    VersionEntry(
        "0.10.12", "Home screen widgets",
        added = "Add a compact player or a larger Now playing widget. Tap the cover to open the player, or use the larger widget to like songs and switch playback modes.",
    ),
    VersionEntry(
        "0.10.11", "Faster login",
        improved = "Connect goes straight to email and password. The login form hides the server address and keeps its usual colours after autofill.",
    ),
    VersionEntry(
        "0.10.10", "A clearer welcome",
        improved = "A larger Simply Sound logo on the server and welcome screens, with less padding and no ripples.",
    ),
    VersionEntry(
        "0.10.9", "Email sign-in",
        improved = "Log in with your email address and password. QR codes, pairing links and the camera permission have been removed. Existing sessions stay signed in.",
    ),
    VersionEntry(
        "0.10.8", "Simply Sound icon",
        improved = "The Simply Sound icon uses the same green as the Spotify style, with a black play symbol for clearer contrast.",
    ),
    VersionEntry(
        "0.10.7", "Launcher icons",
        fixed = "The Spotify style now has a green disc on a black background.",
        added = "Pin an optional home screen shortcut that follows the icon of Spotify installed on your phone.",
    ),
    VersionEntry(
        "0.10.6", "A lighter Library",
        added = "Tap + to create a playlist and pick songs, or add a song to a playlist from its menu.",
        improved = "Your profile, downloads and search stay at the top. Smaller artwork and tighter rows leave more room for music.",
    ),
    VersionEntry(
        "0.10.5", "Switching audio output",
        fixed = "The checkmark follows the device playing your music. Failed switches no longer leave an unwanted preference behind.",
        improved = "If a headset stays active, you can switch Android media output from the picker on supported phones.",
    ),
    VersionEntry(
        "0.10.4", "A more personal side menu",
        improved = "Your profile banner now tops the menu. Social and Your music group the shortcuts, with Settings at the bottom. Home tabs line up with the cards and Recently added fades where you can scroll.",
    ),
    VersionEntry(
        "0.10.3", "Profiles, Friends and Rooms",
        fixed = "The app now checks server support after a failed request and retries profile and friend list reads once when supported. Access errors no longer tell you to update the server.",
    ),
    VersionEntry(
        "0.10.2", "Offline release notes",
        added = "Read what changed in each update right here, even when you’re offline.",
    ),
    VersionEntry(
        "0.10.1", "Library tabs and side menu",
        added = "Liked songs has its own tab. Swipe in from the left edge to open the side menu.",
        improved = "Tabs slide smoothly and remember your place. The shuffle, sort and layout buttons are gone.",
    ),
    VersionEntry(
        "0.10.0", "Profiles, friends and rooms",
        added = "Personalise your profile with a banner, photo, bio and pinned song. Find friends by name and send them music.",
        fixed = "On the updated Simply Sound Server, all signed-in listeners can use Friends and host rooms without admin access.",
    ),
    VersionEntry(
        "0.9.1", "App name and icon",
        added = "Choose a launcher name and icon in Appearance. Switch back to Simply Sound at any time.",
    ),
    VersionEntry(
        "0.9.0", "Sign-in and account requests",
        added = "Request an account on supported servers. Once approved, sign in with your email or username.",
        improved = "The new setup screens let you enter a server address or scan a pairing code.",
    ),
    VersionEntry(
        "0.8.0", "Audio output and player gestures",
        added = "Choose a connected device from either player and see which output is active.",
        improved = "Swiping between tracks slides the artwork and title while the controls stay in place.",
    ),
    VersionEntry(
        "0.7.0", "Puffdeck became Simply Sound",
        improved = "A new icon, launch screen and notification artwork arrived with the new name. Existing accounts and downloads carried over.",
    ),
    VersionEntry(
        "0.6.1", "Docked navigation",
        fixed = "The navigation bar stays at the bottom even if you previously enabled the floating bar.",
    ),
    VersionEntry(
        "0.6.0", "Personalised Home and Now Playing",
        added = "Jump back in highlights albums and songs you play most. Reopening the app restores your queue paused.",
        improved = "Compact player controls combine shuffle and repeat. Lyrics, sharing and the queue moved into one menu.",
    ),
    VersionEntry(
        "0.5.3", "Home filters",
        added = "Switch between All, Music, Podcasts and Audiobooks. Discover stays in the All feed.",
        improved = "Liked songs moved into Library, freeing up space above the navigation bar.",
    ),
    VersionEntry(
        "0.5.2", "Sleep timer",
        improved = "Scroll the hours, minutes and seconds wheels to set an exact time. Reopen the timer to adjust or cancel it.",
    ),
    VersionEntry(
        "0.5.1", "Mini-player swipes",
        added = "Swipe left or right to change tracks, or swipe up to open Now Playing.",
        improved = "A wider mini-player puts audio output and playback controls next to the song title.",
    ),
    VersionEntry(
        "0.5.0", "First signed release",
        added = "Puffdeck introduced automatic GitHub updates, the Groove theme, listening stats and recent plays.",
    ),
)

@Composable
internal fun VersionLogSheet(onDismiss: () -> Unit) {
    PuffSheet(onDismiss) {
        Column(Modifier.fillMaxHeight(0.85f).navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = Spacing.screen, end = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.about_version_log),
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(painterResource(DowntifyIcons.Close), stringResource(R.string.action_close))
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                items(versionLog, key = { it.version }) { entry -> VersionCard(entry) }
            }
        }
    }
}

@Composable
private fun VersionCard(entry: VersionEntry) {
    val installed = entry.version == BuildConfig.VERSION_NAME
    var expanded by rememberSaveable { mutableStateOf(installed) }
    val rotation by animateFloatAsState(if (expanded) 90f else 0f, label = "Release details")
    val description = stringResource(if (expanded) R.string.version_log_expanded else R.string.version_log_collapsed)
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (installed) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (installed) scheme.onPrimaryContainer else scheme.onSurface,
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().semantics { stateDescription = description }
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(entry.version, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(entry.headline, style = MaterialTheme.typography.bodyMedium)
                }
                if (installed) Tag(stringResource(R.string.version_log_installed), tone = TagTone.OnColor, small = true)
                Icon(painterResource(DowntifyIcons.ChevronRight), null, Modifier.rotate(rotation))
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    entry.added?.let { Change(stringResource(R.string.version_log_new), it) }
                    entry.improved?.let { Change(stringResource(R.string.version_log_improved), it) }
                    entry.fixed?.let { Change(stringResource(R.string.version_log_fixed), it) }
                }
            }
        }
    }
}

@Composable
private fun Change(label: String, note: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(note, style = MaterialTheme.typography.bodyMedium)
    }
}
