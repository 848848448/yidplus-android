## New in 2.32.2
- **Updates now reach the app:** the app checks for a new version every time it opens (no more waiting hours), always asks fresh so an old cached answer cannot hide a release, and shows the latest version it found next to "Check for updates". If one update source is behind, the newest one wins.

## New in 2.32.1
- **Admin crash fixed:** opening Admin no longer throws you out of the app. The PIN screen now opens properly; enter your PIN once and the Admin panel works.

## New in 2.32.0
- **Everything since 2.31.8, in one update:** the new splash/startup, Shorts next-video autoplay (pause holds only that video), All tab newest-first with endless loop, remove-channel crash fix, freshest-first, creator and Saved looping, Site Tools fix, and crash fixes — plus everything below.
- **Opens into Chats:** the app now always opens straight into Chats, never Settings or the last screen.
- **Shorts:** one plain row — All, For You, Following, Saved — with Categories under it.
- **Channels:** each channel shows once, counts match the list, and the remove list is clean and sorted.
- **Settings:** cleaned up, duplicated rows removed.
- **Admin:** enter your PIN once and stats, App updates and Outside videos work; no more fake zeros or stuck checking.
- **Sign in first:** opening the app signed out now shows a full-screen Sign in / Sign up page only, like WhatsApp — no bottom bar and no Settings until you are signed in. There is no guest mode in the app.
- **Sign in with Google, in the app:** tapping **Sign in with Google** now opens Google's own account picker right inside the app, showing every Google account on your phone — pick one and you are in, no browser. Signing in with email and password works exactly as before.
- **Sign-in that sticks:** fixed "Signed in, but the session didn't stick" — your sign-in is now saved properly for 180 days, and a slow or degraded server answer no longer signs you out or blocks a good sign-in. If the site cannot confirm your account for a moment, the app stays open and checks again when you come back.
- **Ads, the new way only:** a Sponsored slide can appear in Shorts (at most 1 after every 12 videos, none in the first 8, at least 4 minutes apart, never 2 in a row, at most 3 a day), plus a Channel Banner and one gold Sponsored Channel in Channels. Never in Chats. Settings now has **Advertise With Us**.
- **Storage and data, like WhatsApp:** see how much space your chat, channel and status media takes with a clear bar, review and delete files larger than 5 MB, set a keep limit, clear media, and choose media auto-download for mobile data, Wi-Fi and roaming. Shorts has its own separate cache that is not counted or cleared there, and Shorts always loads when you open it.
- **Shorts never ends:** at the oldest video Shorts loops back to the start instead of stopping. A sponsored slide never loops, a broken video stays put for you to swipe past, and swiping back and forth no longer counts the same video again toward when an ad may appear.
- **Fixes from a full check:** switching accounts while the site is slow no longer signs the other account out; signing out really signs out everywhere in the app; clearing media no longer breaks photo and video caching; round video messages start playing when tapped; and several rare crashes from lists changing under your finger (Chats, Channels, Shorts, photo viewer) are fixed.

## 2.31.4

- Video channels: the owner or an admin can now remove a video channel from Channels -> Videos. After confirming, the channel disappears from the list and from Shorts.
- Removed video channels: a new page in the Admin hub lists removed video channels, each with an Unblock button to restore it.
- Removed video channels no longer appear in the video channels list or in Shorts.

## 2.31.3

- Admin hub now shows the real live numbers instead of zeros, and shows an error when the numbers cannot be loaded.
- Channels: the Videos list now scrolls through every video channel instead of stopping after 60.
- Channels: hiding and unhiding a channel from the app now works, and the change shows right away.
- Ads control: the edit dialog for an ads cap now opens with the current value already filled in.
- Update reminder: when a newer version is available, the app shows an update prompt with the new version and its notes, up to 3 times a day, until you update.
- Shorts: videos and posters now load again instead of staying black.

## 2.31.2

- Admin settings now show the real saved values: toggles use the same values the web admin uses, so features that are on no longer show as OFF, and absent settings use the web default instead of false.
- Admin hub numbers are now the live numbers from the server (shorts, messages, sessions, music and open reports) instead of zeros, and feature switches save "on"/"off" as the web admin expects.
- Growth chart labels, call types and call times now use the fields the server sends.
- Site Tools shows an error instead of switches when its settings cannot be loaded, and ads caps show "Not set" when no cap is saved.
- Returning from an Admin sub-screen keeps your place in the list instead of jumping to the top.
- Admin screens have even spacing between cards.

## 2.31.1

- Channels: hide or unhide one channel at a time. The Channels admin screen now lists every channel, including hidden ones (marked Hidden), and each channel has a Hide / Unhide button.
- Admin: the app admin now matches the web admin. New native screens: Growth, Featured posts, Shorts, Statuses and Music moderation, Chat watch, AI settings, Access control, Hide / restore everything, Ads submissions, God-mode feed, Calls, Diagnostics, Health, Export, Site tools, Block IP, and User detail.

## 2.31.0

- Admin: native App settings, App updates and Ads control screens for the owner, in the app instead of the web admin panel.
- App updates: see the test and stable builds, add or remove testers, load the latest build, and release a newer test build to everyone.
- Ads control: master switch, per-placement switches, house ads, self-serve and reports switches, and overlay caps.
- Channels: hide all or restore all channels, and set a channel's privacy (public or followers only), from the Channels admin page.
- Channels list: the Channels screen now loads every channel, like the website, instead of stopping at 400.
- Channels sorting: the Channels screen now offers both orders with a sort switch, by name (A-Z) and by newest video first. The default order is unchanged.
- Shorts: when the last video in the catalog ends, playback now wraps to the first video instead of replaying the last one.

## 2.30.0

- Sign-in is now required in the app.
- Staged update delivery for testers.
- Internal improvements.

## 2.29.0

- Voice notes keep playing when you leave the chat or turn the screen off
- Composer: formatting buttons (bold, italic, strikethrough, monospace) for selected text, and @-mention autocomplete in group chats
- Forwarding a photo, video or file now offers an "Add a caption..." field, pre-filled with the original caption
- Settings: a new "Invite a friend" row in Help to share YID PLUS with someone

## 2.28.0

- The app now counts daily app visits (an anonymous install id, once per app open) so the visitor statistics cover app users as well as the website.

## 2.27.0

- Channels: the verified badge is now green like WhatsApp
- Channel pages: a clean, plain header with a large photo — no more gradient banner
- Channel directory rows now show only the follower count
- Pin your favourite channels to the top of the list
- Mute notifications for individual Telegram channels
- Forward a channel post into any chat, with its media

## 2.26.0

- Message reminders now work: long-press a message and tap "Remind me"
- Chat list: chats with Hebrew or Yiddish names now stay left-aligned, like in every other app
- Video notes: correct round size with the video visible — no more oversized black circle
- Tapping a location now opens a location screen inside the app instead of the system app picker
- Contact and group info: video tiles show a preview frame, and the layout overlap is fixed
- The top bar is now white like WhatsApp today, and the search and selection bars use neutral colours
- Chat filters are now All, Unread, Favorites and Groups
- Contacts without a photo get the grey silhouette avatar
- Calls list: green direction arrows and a cleaner list without dividers
- The long-press menu and the attach menu are now bottom sheets, as are mute, disappearing messages, member actions and the theme and text-size pickers
- Chat header: a video-call button now sits next to the voice-call button
- Group "Owner" and "Admin" are shown as plain green text
- Reactions now sit on the edge of the message bubble

## 2.25.0

- קאָמפּאָוזער: שיק־/מיק־קנעפּל טוישט זיך מיט אַנימאַציע
- סעטטינגס: טעמע־טשוזער רעספּעקטירט איצט סיסטעם און צייט־פּלאַן; ואָלפּייפערס האָבן טונקעלע וערסיעס
- Shorts: וי־קנעפּל פּאָפּט, וי/פאָלג פֿאַרבן פֿון טעמע, שטאַרקער גראַדיענט
- ליסטעס: רייען אַנימירן וען מען סאָרטירט
- דעסטרוקטיווע אַקציעס (וװײַז, בלאַקיר, אאַז"וו) אין טעמע־רויט
- PDF־טעקעס עפֿענען זיך אינעווייניק אין דער אַפּ
- לינק־פֿאָרויסשוי: וען דער סערווער גיט גאָרנישט, לייענט דער קליענט אַליין די OpenGraph־טעגס
- HD־שיקן איז באַשטעטיקט: 2560px / קוואַליטעט 92 אַנשטאָט 1280 / 82
- מעסעדזש־רעמיינדערס: לאַנג־דריק → "Remind me" → נאָטיפֿיקאַציע (בעסט־עפֿאָרט צײַט, נישט אַ פּינקטלעךער אַלאַרם)
- זוך לויט דאַטע: קאַלענדאַר־קנעפּל אין טשאַט־זוך שפּרינגט צום ערשטן מעסעדזש פֿון דעם טאָג
- רופֿן: "Use less data for calls" — רופֿן אָנהייבן וי אַודיאָ נאָר

## New in 2.24.0 (WhatsApp-style green design)
- **WhatsApp-style green design:** green header by default, one green (#25D366) everywhere, chat bubbles 8dp, chat rows 72dp, drawer icons in one colour, settings as a flat list, segmented status rings, dark-mode fixes (date chip, highlight), and a page exit animation. Video notes pause/resume in place, loop, show a duration label, and stand alone without a bubble.
- **View-once send:** tap the eye chip in the media preview to send a photo or video that can be viewed only once.
- **Archived chats:** a new Archived chats screen in the drawer.
- **Media auto-download rules:** choose what downloads automatically for Photos, Videos and Audio on Mobile, Wi-Fi and Roaming.
- **Notification channels per type:** separate Messages, Group messages and Calls channels — sound and vibration are in Android channel settings.
- **Share into YidPlus:** share photos, videos and links into YidPlus from other apps.
- **Chat settings moved:** enter-to-send and text size are now in Settings → Chat.
- **Fixes:** a video note without media shows "Media unavailable" instead of crashing; #553 compile fixes.
- **Not in this release:** language picker (no translated strings exist yet), media-visibility toggle (chat media never reaches the gallery by design), video-note fullscreen (WhatsApp keeps it in the circle), composer animation and wallpaper dark variants — next small update.

## New in 2.23.0 (the green list: stickers, camera, cards and polish)
- **Stickers:** the sticker picker now has Recent and Favorites sections — long-press a sticker to favorite it, and your last-used stickers sit right at the top.
- **Status privacy:** a new "Who can see my status" setting (Settings → Privacy) picks the default audience for new statuses; you can still change it for each status as you post.
- **Contact and location cards:** shared contacts and locations now appear as proper tappable cards in the chat — tap a contact to call it, tap a location to open it in Maps.
- **In-app camera:** the camera button now opens the app's own camera (front/back flip, big shutter) instead of the phone's camera app, and the photo lands in the usual preview so you can add a caption before sending. Long-press the button for a video note, as before.
- **Emoji skin tones:** long-press a hand or person emoji to pick a skin tone — the app remembers your choice for each emoji.
- **Forward to several chats:** in the forward screen, long-press chats to select several of them, then tap "Forward to N chats" to send to all of them at once.
- **Polish:** the status and search screens now show loading skeletons instead of a blank screen or a premature "nothing found", empty screens have proper icons, in-chat search says "No results" when there are none, and the chat menu has a "Media, links and docs" shortcut.

## New in 2.22.0 (status fonts you can actually see)
- **Status fonts now really change on Yiddish text:** until now the "Aa" font button cycled through the phone's built-in fonts, which have no Yiddish/Hebrew letter shapes — so every "font" looked the same alef-beis. Now the app ships its own Hebrew fonts, so tapping the font button on a text status gives a clearly different look each time: a classic serif (Frank Ruhl), a bold display face, and a handwriting style.
- The font button itself now shows a Hebrew **א** so you can see the font before you pick it. Statuses you already posted keep their chosen font.

## New in 2.21.0 (test build — QR codes + text on photos)
- **QR code, like WhatsApp:** menu → **QR code** shows your own code (others scan it to start a chat with you) and a **Scan** tab to scan someone's. New chat (green button) → **Scan QR code** too.
- **Text on photos:** in the send preview, tap the **text (Aa)** button to type words that get placed on the picture (centered) before you send.

## New in 2.19.0 (test build — recents + chat texture)
- **Recent photos in the attach panel:** tap 📎 and the app now asks for photo access and shows a **Recent** strip of your latest pictures right there — tap one to send it, like WhatsApp.
- **Chat background isn't flat anymore:** a soft, faint WhatsApp-style doodle texture behind your messages (light and dark mode), so a chat feels less "dry".
- (Tip: you can already make text **bold**, _italic_ or ~strike~ by wrapping it — `*word*`, `_word_`, `~word~`, `` `code` `` — and it shows formatted.)

## New in 2.18.0 (test build — more features + polish)
- **Emoji search:** the emoji panel now has a search box — type a word (heart, fire, laugh, pray…) to find an emoji fast, like WhatsApp.
- **Broadcast is clearer:** the people you picked show as removable avatar chips above the message box, so you see exactly who gets it.
- **Status reactions easier to see:** the quick-reaction emojis in someone's status now sit on a soft dark pill, readable on bright photos.
- **Default reactions look nicer:** the 6 quick-reaction slots are now soft green tiles with a little edit badge.

## New in 2.17.0 (test build — a modern design pass across the app)
A big "make it beautiful, not dry" update based on your screen recordings:
- **Cleaner chat & channel lists:** removed the grey divider lines between rows (like modern WhatsApp), and the new-chat button now has a soft shadow so it floats.
- **Channels now read the right way:** Yiddish/Hebrew channel names sit on the right, matching the chat list (no more left-forced names).
- **Account switching refreshes everything:** switching to another account now reloads every screen for that account — no more leftover chats/channels/status from the previous one.
- **Photos you send show instantly:** a just-sent photo no longer appears as a dark/blank block while it uploads — your own photo shows right away, with a light placeholder.
- **Voice messages, WhatsApp-style:** a received voice note now shows the sender's photo with a little green mic badge.
- **Prettier side menu:** a soft green gradient header and colourful rounded icon tiles (instead of thin grey icons).
- **Group info buttons:** Message / Call / Video / Add are now soft green tiles, not flat grey boxes.
- **Attach (+) panel:** a **Recent photos** strip at the top — tap one to send it straight away.
- **Photo viewer:** a photo's caption now shows along the bottom, like WhatsApp.
- **Status editor:** bigger, clearer colour dots; plus a **Share** option on a video's ⋯ menu.

## New in 2.16.0 (test build — status + video note, matched to WhatsApp)
- **"Add status" is now WhatsApp's sheet:** tap Add status → a bottom sheet with **Text · Music · Layout · Voice · AI images**, then **Camera / Gallery** and a **Recents** row of your recent photos (tap one to post). (Music & AI images need server work — they say "coming soon".)
- **Video-note recorder rebuilt to match WhatsApp:** light screen, big round selfie preview, red timer, green progress, **slide up to lock** (hands-free), "‹ Slide to cancel", flip camera, and Delete / Stop / Send when locked. Lock and slide-to-cancel now trigger reliably.

## New in 2.15.0 (test build — fixes from your testing)
Fixes for the things you flagged:
- **Sending a photo:** the keyboard no longer pops up and blocks the Send button — you can send right away (caption is optional).
- **Tap a chat's photo:** the quick popup now opens reliably (Message / Call / Info).
- **Favorites:** you can now add/remove a favorite from the chat's ⋮ menu too (not only long-press), so it's easy to find.
- **@mentions** now work with Yiddish/Hebrew names (they show green and are tappable).
- Still improving the look of the Status composer and the video-note recorder — more to come.

## New in 2.14.0 (test build — work in progress)
Everything from 2.13.0 plus more to try:
- **Tap a chat's photo** in the list → a quick popup with the big photo and **Message / Call / Info** (tap the photo for full screen).
- **Status viewer menu** on someone's update now has **Message / Voice call / Video call** (plus Mute).
- **Default reactions:** Chat settings → **Default reactions** — tap any of the 6 to change your quick-reaction set.
- **Groups:** an **Add group description** prompt when a group has none (admins).
- **@mentions** now show in WhatsApp green.

## New in 2.13.0 (test build — work in progress)
This is a test build with a big batch of new things to try:
- **Status — more ways to post, like WhatsApp:** a **font** button (Aa) for text statuses (serif / mono / handwriting); a **voice** status (record and post, plays in the viewer); a **camera** button to shoot straight into a status; and **Layout** — pick 2–4 photos and they're combined into one collage status.
- **Photo editing before sending:** rotate a photo in the send preview, and an **HD** toggle to send photos in higher quality.
- **Favorites:** a Favorites filter at the top of Chats; star a chat from the selection bar.
- **Broadcast:** New message → **New broadcast** — pick several people, type once, and it's sent to each of them privately.
- From the earlier test build: WhatsApp-style **video-note recorder**, **Archive** chats, **Mark as unread**, status **quick-reactions** and **Mute**, and native admin **Health check / Attacks / IP logs**.
- Still being built for the full update: music & AI-image statuses, "message yourself", and more (these need server-side work).

## New in 2.11.0
- More of the owner admin panel is now native in the app (no website): Admin → More tools now has native **Sessions** (see who's signed in, sign out one person or everyone), **Banned devices** (view blocked IPs/devices and unban), and **Ad-Free** (the people who see no ads, with remove).

## New in 2.10.0
- Video notes now play reliably: a round video message shows its first frame and plays when you tap it, with sound and a progress ring around the circle. (They used to try to auto-play all at once and often never started on some phones.)
- Cleaner notifications, like WhatsApp: message previews are now one tidy line instead of long multi-line text, and a video note shows "📹 Video message".
- Add a chat to your home screen: open a chat → menu → Add to home screen to pin a shortcut that opens that chat directly.
- Mute someone's status: long-press a person in the Updates (Status) screen → Mute. Muted people move to a "Muted updates" section at the bottom, like WhatsApp.

## New in 2.9.0
- Storage and data: a new Settings → Storage and data screen shows how much space the downloaded photos, videos, GIFs and stickers take on your phone, with a one-tap "Clear media cache" to free it up (media downloads again when you reopen a chat; nothing is removed from your chats or the server).
- Export chat: open a chat → menu → Export chat to share the conversation as plain text (with dates and "time – name: message"), like WhatsApp's "Export chat".
- Scheduled dark mode: Settings → Appearance → Dark mode now has a "Timed" option — set when dark mode turns on and off (e.g. 19:00 to 07:00) and the app switches by itself.

## New in 2.8.0
- Enter key sends: a new switch in chat settings lets the Enter key send the message (on) or start a new line (off), just like WhatsApp.
- Status is reachable from everywhere: the small Status row at the top of the chat list now opens the full Updates screen too (not only the menu).

## New in 2.7.0
- Status is now a proper screen like WhatsApp: open it (the Status chip, or menu → Status) to see "My status", "Recent updates" and "Viewed updates" as a list with the story rings and time, and buttons to post a photo or text status — instead of jumping straight into someone's status.
- Video notes play right in the chat: the round video message now plays by itself, looping and muted, like WhatsApp; tap to open it full screen with sound.
- Each chat can have its own wallpaper (open the chat → menu → Wallpaper).
- Message info: long-press your own message → Info to see when it was sent and whether it was delivered/read (or how many saw it in a group).

## New in 2.6.0
- Chat lock: lock any single chat behind your fingerprint or PIN (open the chat → menu → Lock chat). Locked chats hide their last message in the list and ask to unlock when you open them.
- React with any emoji: the "+" on the reaction bar now opens a full emoji grid, not just the six quick ones.

## New in 2.5.0
- Roomier chat list, exactly like WhatsApp: bigger rows, bigger pictures and clearer text — not cramped.
- More than one account: add another account and switch between them from the menu, like WhatsApp.
- A Calls screen (menu → Calls): your recent calls with incoming / outgoing / missed, and a tap to call back.
- Share your location: the attach (+) menu now has Location — it sends a tappable map link to where you are.
- App lock: turn on Settings → Security → App lock to open YID PLUS with your fingerprint or PIN.
- GIFs: the attach (+) menu has a GIF search — pick one and it sends as an animated GIF.
- Video notes: record a short round video message, just like WhatsApp.
- "Online" is now real in groups too (it was sometimes showing people as online when they weren't).
- Known gap: calls, the GIF picker, video notes and the lock screen were checked by building and on an emulator; the camera, microphone and GIF search still need a real phone to confirm.

## New in 2.4.0
- Calls ring your phone even when the app is closed, with a full-screen Answer / Decline, like WhatsApp.
- Real "online" and exact "last seen today at 2:40 PM" in private chats, instead of a vague "last seen recently".
- Fixed: the voice-note button and some chat buttons had turned white-on-white (invisible) with the white bar — they're green and clear again.

## New in 2.3.2
- The WhatsApp 2024 look by default: a clean white top bar with a green title and green buttons, links and checkmarks (instead of a solid green bar), so the app matches today's WhatsApp. Dark mode keeps WhatsApp's dark bars. You can switch back to the solid green bar in Settings.

## New in 2.3.1
- A fresh WhatsApp-style look: the app now uses WhatsApp's own colours — the teal-green for bars, buttons and links, the green message bubbles, and the familiar dark mode — for one clean, consistent look on every screen.

## New in 2.3.0
- Calls are now native in the app: voice and video, 1-on-1 and group, built on the same calls the website uses — so an app call and a web call connect to each other. A full call screen: ringing, Accept/Decline, your camera in the corner, and buttons for mute, camera, flip camera, speaker and end, with a live timer. Group calls show everyone in a grid.
- Shorts play on by themselves: when a video ends it glides to the next one, like the website. The last one replays. A new switch in Settings → App ("Auto-play next Short") turns it off, and then a Short repeats until you swipe
- Shorts: "Who liked this" in a video's ⋯ menu opens the list of people who liked it, newest first, with their picture and name
- Admin: an "Outside videos" switch right in the app (Admin → Features) turns the source/outside videos in Shorts on or off, without opening the website admin

## New in 2.2.0
- Video channels, like the website: a "Video channels" block at the top of Channels (newest creators, "See all"), a Videos list with search, and each creator's page with their videos
- Shorts, Following: shows the videos of the people you follow. "Follow more people" in the top row opens a searchable list of creators with Follow buttons. With nobody followed, or followed people with no videos, it says so and offers "Find people to follow"
- Shorts: a video is collapsed only when another entry has exactly the same file link. Size, length or picture never remove a video, so the same video posted again under a different link can still show twice
- Status: the viewers list of your own status opens with who saw it
- Chats: Back while a chat is open no longer also closes the chat list's search or selection behind it
- Chats: in an open chat the arrow keys have fixed targets: Right reaches Attach, Left returns to the message field
- Join by invite link: the Back bar, label and field stay visible with the keyboard open, in portrait and in landscape
- Music shows only when the website's Music switch is on
- Known gaps:
  - The chat arrow keys were checked on an emulator with sample data. An earlier, intermittent miss could not be reproduced on demand, and nothing has been tried on a physical keypad phone
  - Join by invite link was checked with the standard Android keyboard on an emulator only; other keyboards were not tried
  - Video channels and playing a creator's video were checked on an emulator and against the live site as a guest, not on a physical phone
  - The admin website page (More on the website, Open the full admin panel) has not been checked with a real owner account inside the app
  - Voice message playback has not been checked with real audio

## New in 2.1.1
- Join by invite link: the page scrolls, so "Request to join" is always reachable on a small screen
- "Revoke link" sits with the invite dialog's buttons - never scrolled out of sight
- Everything from the 2.1.0 chat update:
- Chats like WhatsApp: the top bar is a search field, filter chips under it (Unread, Groups…), no pencil (the green button starts a new chat), more chats fit on a small screen
- WhatsApp-style search: recent searches, results grouped by Chats, Contacts, Groups, Channels and Messages, your word in bold
- Yiddish and Hebrew sit on the right, in the chat list and in messages
- Open chat: WhatsApp bubbles and date chips, long-press bar (Reply, Star, Copy, Forward, Delete) with reactions, photo albums like the site, opens at the first unread
- New Google icons, colour themes and dark mode on every bar, Undo after delete/archive
- Lighter on the server: the chat list refreshes every 20 s and chats load 100 messages at a time

## New in 2.0.3
- Notifications: each chat shows its own notification with the group photo; Reply and Mark as read work

## New in 2.0.2
- Chats open instantly; the list shows the real last message ("Yanky: text"), no more "System message"
- Every message shows: stickers, polls, voice, files, calls, deleted messages; links show a preview card, group links with Join
- Swipe a message to reply, like WhatsApp; tap a photo to open it big and zoom
- Notifications: the group's picture, Reply sends, Mark as read really marks it read
- Green new-chat button, statuses, YID PLUS AI, Saved items and History
- Native admin panel (users, reports, channels, broadcasts, switches); notifications page with pictures
- Text size, 7 colour themes, higher contrast; a cleaner look everywhere
- Fixed: updating carries on after you allow installs

## New in 2.0.1
- Chats like the website: new chat, group or channel, search, group info and members, mute, leave, reply, forward, edit, pin, reactions, voice notes, emoji, stickers, polls, attach photo, video or file
- Notifications per chat like WhatsApp, with Reply and Mark as read
- Channels: members' channels with follow, likes, comments and share; Telegram channels show a real picture on videos
- Shorts: upload, topics, creator pages; the same video never shows twice
- Photos and videos open full screen: swipe for the next one, pinch or double-tap to zoom, drag down to close
- Search, notifications bell and your profile menu at the top
- Full Settings like the site: edit profile and photo, privacy, security, notifications, blocked people and more; admins get the admin page
- New look: green top bar, clear lists, picture or initials for every name, dark mode
- Fixed: the app could close by itself while updating from the notification
