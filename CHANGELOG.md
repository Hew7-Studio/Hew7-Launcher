# Hew7 changelog

## 2.1.5 (new license)

**License:** from now on Hew7 is free software under the GNU General Public License, version 3 only
(GPL-3.0-only), with additional terms under its section 7 (see ADDITIONAL-TERMS.md): copies and
changed versions must say "Based on Hew7 Launcher by Hew7 Studio" with a link to the repository,
must not pass themselves off as the original, and get no rights to the Hew7 names or logos.
Versions up to and including 2.1.4 stay under the Apache License 2.0. Settings › About › Licences
shows the new license.

**Tidier code:** fixes for the warnings Android's code checker raised; nothing changes on screen.

## 2.1.4 (weather you can trust)

**Falling things follow the weather:** snow only falls when it's really snowing, on the home screen
and the screensaver, Christmas included. While it rains or storms, only rain shows: no snow, leaves,
petals or powder. On dry winter days the home screen keeps its winter tint without falling snow.

## 2.1.3 (time left)

**Time left in Up next:** short videos near their end say "1 min left" instead of "0 min left",
and a whole hour reads "1 h left".

## 2.1.2 (lighter in the background)

**Less memory behind other apps:** Hew7 lets go of cached wallpapers, artwork and festive visitors
when an app comes to the front, and keeps a smaller picture cache on the home screen, so the app
you're watching has more room on a TV with 2 GB.

**Close all apps:** in the Machine Room, the selected Close all apps button is no longer cut off at
the bottom.

## 2.1.1 (Settings fixes)

**Up in Settings:** Up from the top settings goes back to the section you're in, in every section
(in Screensaver and Quick Settings it could land on another section). Inside a page (Seasonal
touches, Remote buttons, or one of About's) Up stops at the top: Back leaves the page.

**Hew7 Helper notice:** in Screensaver and Quick Settings its text no longer overlaps the Turn On
Hew7 Helper button, and the button's name stays readable when it's selected.

## 2.1.0 (seasonal touches)

**New Settings:** five sections across the top, in the Machine Room's style: Look, Home,
Screensaver, Quick Settings and About, with each section's settings below in two columns.
Seasonal touches is a page inside Look, and Remote buttons a page inside Quick Settings.

**Settings change only on purpose:** moving around Settings never changes anything. Press OK on a
setting, pick with Left and Right, then OK keeps it and Back puts it back.

**About:** the Hew7 logo and version, then What's new, All features, Privacy, Security, Licences,
and Help and feedback, each a short page to read. What's new covers only this version, for 14 days
after the update; then its features move into All features. A small dot on the weather pill (and
the Settings button, which reads "What's new") points to it until it has been read.

**Seasons:** the home screen takes on the season: a fresh tint and drifting petals in spring,
fireflies on summer evenings, an amber tint and falling leaves in autumn, a cool tint and snow in
winter. Leaves and petals are rendered in 3D and turn as they fall, and everything stays subtle.
The season follows your hemisphere (from the weather location, or chosen).

**Festive days:** on the screensaver, simple decorations peek in along the top for Christmas, New
Year, Diwali, Hanukkah and Lunar New Year; Halloween has a moon and bats, Eid a crescent moon and
stars, each with its own greeting. Christmas runs from 20 to 31 December and New Year through the
first week of January.

**Festivals for where you live:** Hew7 picks the main festivals for the country the weather lookup
finds (India: Diwali, Holi, Eid, Christmas and New Year; UK: Christmas, New Year and Halloween; and
so on). Choose another region in Settings › Look › Seasonal touches, or switch single festivals on
and off there. That page also has Seasonal touches (Auto, Seasons only, Off), On the home screen
(Tint and effects, or Tint only) and Hemisphere.

**Things settle:** after two minutes without a button press, falling snow, leaves and petals come
to rest on the dock, the weather pill and the screensaver's clock, text and glass. Any button shakes
them off, strong gusts sweep them away, and the weather pill shivers itself clear if they start to
cover its temperature.

**Festive visitors:** on festival days a little visitor sits on the weather pill and a small scene
plays on the screensaver: a reindeer and Santa's sleigh at Christmas, a penguin at New Year, a barn
owl beside a diya at Diwali, a cat in a witch's hat at Halloween, a lion dancer at Lunar New Year, a
camel at Eid, a painted elephant at Holi and a dreidel at Hanukkah. They are rendered in 3D, breathe,
blink and look up when you press a button.

**Smoother dock:** hold Left or Right to glide through your apps, with the click on every app; the
dock stops cleanly at the first and last app.

**Cleaner glass:** buttons and pills (Open, Close all apps, the dock's names) lost their grey
shadows, and the weather pill opens in the same glass as Settings and the Machine Room. The weather
pill now lines up with the top of the clock.

**Fixed:** holding Left on the first app in the dock could restart Hew7; Settings could open on the
first category when it was meant to open on Quick Settings.

## 2.0.2 — 24 November 2026 (security hardening)

**Running Apps closed the wrong app:** the list re-sorted itself by memory every few seconds, so
an app using about the same memory could slide under the highlight just before OK and be closed
instead. Apps now keep their places while the Machine Room is open.

**Running Apps:** only Hew7 Helper can now bring back Running Apps after closing apps; other apps
on the TV can no longer open it with a fake list of closed apps.

**Now playing history:** what apps played more than 14 days ago is now also deleted while Hew7
keeps running, not only when it starts.

**Security policy:** says that Hew7 Helper sees each remote button press (never stored or sent).

**Works in any language:** Hew7 Helper finds Force stop, OK, Restart, Power off, Display & sound
and Accounts by reading their names from the TV itself, in the TV's language, instead of looking
only for the English words (still used as a backup).

**Any Android TV's home screen:** the setup script now asks Android to make Hew7 the home screen,
which works whoever made the TV, and remembers the TV's own home screen so the undo script can
choose it again. Google TV's home screen is still switched off as before, and so is the older
Android TV home screen (Sony, Philips, Nvidia and others), which otherwise took Home back.

**Remote works straight after an update:** Hew7 sometimes started with nothing selected, so the
remote did nothing until Home was pressed. It now keeps trying for longer while the screen gets
ready.

**Panels stay above the dock:** with a Hew7 Helper notice showing, the Machine Room could cover
the apps; panels now scroll instead.

**Tested on Android TV 12, 13 and 14** (Google's emulators), including Hew7 Helper with the TV
set to German, as well as on a TCL Google TV (Android 11).

**Hew7 Helper comes back after updates:** on TCL TVs it stopped after every update because TCL
blocks apps from starting in the background. The setup script now allows Hew7's auto-start (the
undo script blocks it again), so Android brings the Helper back by itself.

**Updating:** install over 2.0.1, then run the setup script once more so it allows auto-start.
Until then, if a Helper notice appears, open Hew7, then switch Hew7 Helper off and on in the TV's
Settings › Accessibility.

## 2.0.1 — 22 November 2026 (security and stability fixes)

**Screensaver:** waking the TV from the screensaver no longer crashes it on some TVs.

**Closing several apps:** Hew7 Helper no longer skips an app when closing them one after another.

**Safer downloads:** wallpaper links are accepted only from Bing's own image paths (otherwise
Picsum is used), and every reply Hew7 downloads is limited to 1 MB.

**Build:** the Gradle download is checked against its published SHA-256, and the first unit test
was added.

**Updating:** install over 2.0.0, then switch Hew7 Helper off and on again in the TV's
Settings › Accessibility.

## 2.0.0 — 6 November 2026 (new design)

**Updating from 1.0.x:** Android stops Hew7 Helper when Hew7 is updated. Afterwards, go to the
TV's Settings › Accessibility › Hew7 Helper and switch it off and on again.

**Night glass look:** a new design throughout, with smoky glass panels, the Outfit display font
and softer text shadows. Inter is the new default font.

**Spotlight:** the home screen follows the app you select in the dock: a soft glow in the app's
colour, its artwork, and what it's doing.

**Now playing:** the Spotlight shows what's playing or paused in an app (title, artwork, progress
and time left), gathered from media sessions and media notifications. What each app last played
is remembered for 14 days; apps that share nothing show when you last opened them. With nothing
selected, whatever is playing right now is shown. Needs Notification access, which the setup
script gives (the Undo script takes it back).

**Follows the day:** the wallpaper warms in the hour around sunrise and sunset and dims at night,
with a warmer tint late at night. The home screen looks the same at night as during the day.

**Bigger clock and greeting.** The weather pill opens sideways to show the next hours and
tomorrow.

**Dock:** seven apps at a time, with page dots and a Play Store icon before them. The selected
app lifts out in 3D instead of an outline. The highlight moves to the 4th app, stays there while
the apps glide past, then moves on to the last one; Right on the last app no longer wraps round.
Hew7 TV is the first app when it's installed, otherwise Netflix.

**Screensaver:** in the style of the old night mode: a clock at the bottom left, a glass weather
pill at the top right and a glass card at the bottom right (Now playing, or the TV and network).
Everything drifts smoothly, and the text turns dark on bright pictures. Rain splashes on the glass
and snow settles on it.

**Settings:** a compact glass panel in the top-right corner instead of the full-screen pages.
Coloured categories (Appearance, Dock, Remote, Screensaver, Quick Settings, About); Left and Right
step through each setting's options one by one and apply as you go; Up and Down stay inside a
category. Remote buttons have their own category. Power has separate Sleep, Restart and Shut Down
buttons.

**Machine Room:** a live dashboard with CPU, memory, storage and network gauges, and Running Apps
in two columns right below. It opens on the first app, so closing one is a single OK.

**Hew7 Helper is quieter:** while it closes apps or opens a settings page, the TV's click sounds
are switched off, and the progress spinner shows on the button you pressed instead of a separate
"Closing…" box.

## 1.0.1 — 26 October 2026

**Hew7 Helper status everywhere it's needed:** Running Apps, Quick Settings, Power, Remote Buttons
and Screensaver (Sleep After) now say clearly when Hew7 Helper is off or has stopped (Android stops
it whenever Hew7 is updated), with a **Restart Hew7 Helper** / **Turn On Hew7 Helper** button and
step-by-step instructions. Features that need it explain what to do when tapped; Restart no longer
sends you to the TV's System settings.

**Setup script** finds the release download (`Hew7.Launcher-<version>.apk`) by itself.

## 1.0.0 — 25 October 2026 (first stable release)

**Home screen:** clock, date, weather and greeting with readable "ink" on any wallpaper; app dock
with 3D pop highlight, wrap-around, hidden Play Store tile, reorder and app menu; resting state;
Back from an app highlights it.

**Wallpapers and screensaver:** Bing daily or random 4K photos, decoded at screen size; weather
screensaver with effects on/off and a Start After timer.

**Screensaver energy saving**, both chosen on the Screensaver page:
- **Calm After** (15 min, 30 min, 1 hour, Never; default 30 min): the picture stops zooming and
  dims a little, the weather animation stops, and the scene is redrawn once a minute (the clock,
  with a small shift so nothing burns in) instead of every frame.
- **Sleep After** (1, 2, 4 hours, Never; default 2 hours): the TV goes to standby, as a press of
  the power button does. Uses Hew7 Helper when it's on.

**Panels:** Inputs (the TV's own menu), Machine Room with Running Apps (close one or all, in the
background), Hew7 Settings (theme, font, greetings, tiles, names, wallpapers, temperature,
transparency, screensaver, remote buttons, about) and Quick Settings (Display and Sound, Network,
Bluetooth and Remotes, Accessibility, Apps, All Settings, Accounts, Power with Restart and Shut
Down).

**Remote Buttons:** reads button names from the TV; Settings, Apps, Menu and Input defaults;
assign any button; app buttons (Netflix, YouTube, Prime Video…) open their apps from anywhere.

**Hew7 Helper (optional Accessibility service):** with an in-app consent screen first.

**Release:** open source under the Apache License 2.0 (the Hew7 names and logo stay trademarks
of Hew7 Studio); signed with the Hew7 Studio upload key; HTTPS only; no backups of app data;
test-only hooks removed; intro shows "Hew7" only.
