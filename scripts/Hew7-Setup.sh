#!/bin/sh
# Sets up Hew7 on an Android TV / Google TV over the network, from a Mac, Linux, or an Android
# phone (Termux). The same steps as Hew7-Setup.ps1 on Windows; see README.md.
#
#   sh Hew7-Setup.sh YOUR-TV-IP [--reinstall] [--apk FILE] [--dry-run]
#
# Saves the TV's current settings first; Hew7-Undo.sh (or Hew7-Undo.ps1) puts them back.
# --reinstall also updates an installed Hew7 to the APK in this folder.

[ $# -ge 1 ] || { echo "Usage: sh Hew7-Setup.sh YOUR-TV-IP [--reinstall] [--apk FILE] [--dry-run]"; exit 1; }
. "$(dirname "$0")/hew7-common.sh"
TV_IP=$1; shift
APK=""; REINSTALL=0
while [ $# -gt 0 ]; do
    case "$1" in
        --reinstall) REINSTALL=1 ;;
        --dry-run) DRY_RUN=1 ;;
        --apk) shift; APK=$1 ;;
        *) die "Unknown option $1" ;;
    esac
    shift
done

echo "Hew7 is provided 'as is', without warranty, and you use it at your own risk: this script"
echo "changes your TV's settings over ADB (see Disclaimer in README.md and the GPL-3.0 in LICENSE)."
echo ""
if [ -z "$APK" ]; then
    # The release download (Hew7.Launcher-2.1.4.apk...), newest first; Hew7.apk also works.
    APK=$(ls -t "$DIR"/Hew7.Launcher-*.apk 2>/dev/null | head -n 1)
    [ -n "$APK" ] || APK="$DIR/Hew7.apk"
fi

find_adb
connect_tv "$TV_IP"
echo "Connected to $(q getprop ro.product.model) (Android $(q getprop ro.build.version.release))."

# 1. Save the TV's current settings (only the first time, so a second run doesn't overwrite the originals).
BACKUP=$(backup_file)
if [ ! -f "$BACKUP" ]; then
    first=${GOOGLE_HOME%% *}
    if has_pkg -d "$first" && has_pkg "$HEW7"; then
        echo "  Note: Hew7 already looks set up on this TV, so the saved 'original' settings may not be the real originals."
    fi
    disabled=""
    for p in $GOOGLE_HOME; do has_pkg -d "$p" && disabled="$disabled${disabled:+, }\"$p\""; done
    home=$(q cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1)
    if [ "$DRY_RUN" = 1 ]; then step "[dry run] would save current settings to $BACKUP"
    else
        cat > "$BACKUP" <<EOF
{
    "target": "$TARGET",
    "savedAt": "$(date +%Y-%m-%dT%H:%M:%S)",
    "screenOffTimeout": "$(q settings get system screen_off_timeout)",
    "screensaver": "$(q settings get secure screensaver_components)",
    "googleHomeDisabled": [$disabled],
    "homeActivity": "$home"
}
EOF
        step "Saved the TV's current settings to $(basename "$BACKUP")"
    fi
else
    step "A backup already exists ($(basename "$BACKUP")); keeping the original one"
fi

# 2. Install.
installed=0; has_pkg "$HEW7" && installed=1
if [ $installed = 0 ] || [ $REINSTALL = 1 ]; then
    [ -f "$APK" ] || die "No Hew7 APK found. Put Hew7.Launcher-<version>.apk from the GitHub release in $DIR."
    step "Installing Hew7"
    if [ "$DRY_RUN" = 0 ]; then "$ADB" -s "$TARGET" install -r "$APK" || die "Installing failed."; fi
    [ $installed = 1 ] && echo "  Note: reinstalling stops Hew7 Helper; switch it off and on again afterwards."
else
    step "Hew7 is already installed (use --reinstall to install it again)"
fi

# 3. Permissions.
step "Giving Hew7 its permissions"
tv pm grant $HEW7 android.permission.DUMP
tv pm grant $HEW7 android.permission.PACKAGE_USAGE_STATS
tv appops set $HEW7 GET_USAGE_STATS allow
tv appops set $HEW7 WRITE_SETTINGS allow
# TCL TVs: lets Android restart Hew7 Helper by itself after Hew7 updates or the TV restarts.
tv appops set $HEW7 APP_AUTO_START allow
tv pm grant $HEW7 android.permission.ACCESS_FINE_LOCATION
# Now playing: Notification access, used only to read what's playing or paused in each app.
tv cmd notification allow_listener $HEW7/$HEW7.NowPlayingListener

# 4. Screensaver.
step "Making Hew7 Weather the screensaver"
tv settings put secure screensaver_components $HEW7/$HEW7.dream.WeatherDream
tv settings put secure screensaver_enabled 1

# 5. Home screen.
step "Making Hew7 the home screen"
tv cmd package set-home-activity $HEW7/.MainActivity
step "Turning off Google TV's home screen so Home opens Hew7"
for p in $GOOGLE_HOME; do has_pkg "$p" && tv pm disable-user --user 0 "$p"; done
tv input keyevent KEYCODE_HOME

# 6. Hew7 Helper: the person switches it on.
step "Opening Accessibility settings on the TV"
tv am start -a android.settings.ACCESSIBILITY_SETTINGS
echo ""
echo "Done. On the TV, select 'Hew7 Helper' and switch it on."
echo "To undo everything later: sh Hew7-Undo.sh $TV_IP"
echo "For safety, turn USB debugging off in the TV's Developer options when you're done."
