#!/bin/sh
# Undoes Hew7-Setup.sh (or Hew7-Setup.ps1), putting the TV back as it was, from a Mac, Linux, or
# an Android phone (Termux). The same steps as Hew7-Undo.ps1 on Windows; see README.md.
#
#   sh Hew7-Undo.sh YOUR-TV-IP [--uninstall] [--dry-run]
#
# Without --uninstall, switch Hew7 Helper off yourself in Settings > Accessibility.

[ $# -ge 1 ] || { echo "Usage: sh Hew7-Undo.sh YOUR-TV-IP [--uninstall] [--dry-run]"; exit 1; }
. "$(dirname "$0")/hew7-common.sh"
TV_IP=$1; shift
UNINSTALL=0
while [ $# -gt 0 ]; do
    case "$1" in
        --uninstall) UNINSTALL=1 ;;
        --dry-run) DRY_RUN=1 ;;
        *) die "Unknown option $1" ;;
    esac
    shift
done

find_adb
connect_tv "$TV_IP"
BACKUP=$(backup_file)
[ -f "$BACKUP" ] || BACKUP=""

# 1. Google TV's home screen back on, unless it was already off before Setup.
step "Turning Google TV's home screen back on"
was_off=""; [ -n "$BACKUP" ] && was_off=$(json_disabled "$BACKUP")
for p in $GOOGLE_HOME; do
    if printf '%s\n' "$was_off" | grep -qxF "$p"; then echo "  ($p was already off before Setup; leaving it off)"; continue; fi
    tv pm enable "$p"
done
# The TV's own home screen chosen again (any maker's), if Setup saved which it was.
if [ -n "$BACKUP" ]; then
    home=$(json_get homeActivity "$BACKUP")
    case "$home" in
        *$HEW7*) ;;
        */*) step "Choosing the TV's own home screen again"; tv cmd package set-home-activity "$home" ;;
    esac
fi

# 2. Screensaver and timer.
if [ -n "$BACKUP" ]; then
    step "Putting back the screensaver and screen-off timer"
    saver=$(json_get screensaver "$BACKUP")
    if [ -n "$saver" ] && [ "$saver" != "null" ]; then tv settings put secure screensaver_components "$saver"
    else tv settings delete secure screensaver_components; fi
    timeout=$(json_get screenOffTimeout "$BACKUP")
    case "$timeout" in ''|*[!0-9]*) ;; *) tv settings put system screen_off_timeout "$timeout" ;; esac
else
    step "No backup from Setup was found: choose the screensaver and its timer in the TV's settings"
    tv settings delete secure screensaver_components
fi

# 3. Permissions (removed anyway if Hew7 is uninstalled).
if [ $UNINSTALL = 0 ]; then
    step "Taking back Hew7's extra permissions"
    tv pm revoke $HEW7 android.permission.DUMP
    tv pm revoke $HEW7 android.permission.PACKAGE_USAGE_STATS
    tv appops set $HEW7 GET_USAGE_STATS default
    tv appops set $HEW7 WRITE_SETTINGS default
    tv appops set $HEW7 APP_AUTO_START default
    tv pm revoke $HEW7 android.permission.ACCESS_FINE_LOCATION
    tv cmd notification disallow_listener $HEW7/$HEW7.NowPlayingListener
fi

# 4. Uninstall.
if [ $UNINSTALL = 1 ]; then
    step "Uninstalling Hew7"
    if [ "$DRY_RUN" = 1 ]; then echo "  [dry run] adb uninstall $HEW7"; else "$ADB" -s "$TARGET" uninstall $HEW7; fi
fi

tv input keyevent KEYCODE_HOME
echo ""
echo "Done."
[ $UNINSTALL = 0 ] && echo "Hew7 is still installed: switch 'Hew7 Helper' off in Settings > Accessibility, and uninstall Hew7 from Settings > Apps if you like."
exit 0
