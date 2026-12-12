# Shared by Hew7-Setup.sh and Hew7-Undo.sh (Mac, Linux, or an Android phone with Termux).
# The same steps as the Windows .ps1 scripts, and the same backup file, so either can undo the other.
# Not meant to be run on its own.

HEW7=dev.hew7.launcher
# Google TV's home screen and its setup, and the older Android TV home screen (Sony, Philips, Nvidia...).
GOOGLE_HOME="com.google.android.apps.tv.launcherx com.google.android.tungsten.setupwraith com.google.android.tvlauncher"
DIR=$(cd "$(dirname "$0")" && pwd)
DRY_RUN=0

die() { echo "Error: $*" >&2; exit 1; }
step() { echo "- $*"; }

find_adb() {
    if command -v adb >/dev/null 2>&1; then ADB=$(command -v adb); return; fi
    for p in "$DIR/platform-tools/adb" "$HOME/Library/Android/sdk/platform-tools/adb" "$HOME/Android/Sdk/platform-tools/adb"; do
        if [ -x "$p" ]; then ADB=$p; return; fi
    done
    die "adb wasn't found. Mac: 'brew install android-platform-tools'. Android phone (Termux): 'pkg install android-tools'. Linux: your package manager's android-tools / adb."
}

# Connects to the TV and sets TARGET.
connect_tv() {
    case "$1" in *:*) TARGET=$1 ;; *) TARGET="$1:5555" ;; esac
    echo "Connecting to $TARGET ..."
    i=0
    while [ $i -lt 30 ]; do
        "$ADB" connect "$TARGET" >/dev/null 2>&1
        if [ "$("$ADB" -s "$TARGET" get-state 2>/dev/null)" = "device" ]; then return; fi
        [ $i -eq 0 ] && echo "Waiting for the TV. If it asks 'Allow USB debugging?', choose 'Always allow from this computer' and OK."
        sleep 2
        i=$((i + 1))
    done
    die "Couldn't connect to $TARGET. Check the IP address, that the TV is on, and that USB debugging is enabled (Settings > System > Developer options)."
}

# Reads from the TV (always runs, also in a dry run). Strips the \r older TVs add.
q() { "$ADB" -s "$TARGET" shell "$@" 2>/dev/null | tr -d '\r'; }

# Changes something on the TV (or only prints it in a dry run).
tv() {
    if [ "$DRY_RUN" = 1 ]; then echo "  [dry run] adb shell $*"; return 0; fi
    "$ADB" -s "$TARGET" shell "$@" >/dev/null 2>&1 || true
}

# Is this exact package installed (or, with -d, installed and disabled)?
has_pkg() {
    if [ "$1" = "-d" ]; then q pm list packages -d "$2" | grep -qxF "package:$2"
    else q pm list packages "$1" | grep -qxF "package:$1"; fi
}

# One backup per TV, named after its address (the same file name the Windows scripts use).
backup_file() { echo "$DIR/hew7-tv-backup-$(echo "$TARGET" | tr ':.' '--').json"; }

# A string value from the backup (written by these scripts or by the Windows ones).
json_get() { tr -d '\r' < "$2" | sed -n "s/.*\"$1\": *\"\\([^\"]*\\)\".*/\\1/p" | head -n 1; }

# The packages listed in the backup's googleHomeDisabled array, one per line.
json_disabled() {
    tr -d '\r\n' < "$1" | sed -n 's/.*"googleHomeDisabled": *\[\([^]]*\)\].*/\1/p' | tr ',' '\n' | tr -d ' "\t'
}
