#!/system/bin/sh
# Stops every process belonging to plugin id $1 (AXERON_PLUGIN marker in /proc/*/environ).
ID="$1"
[ -n "$ID" ] || exit 1

scan_pids() {
  for e in /proc/[0-9]*/environ; do
    [ -r "$e" ] || continue
    p=${e#/proc/}
    p=${p%/environ}
    [ "$p" = "$$" ] && continue
    if tr '\0' '\n' < "$e" 2>/dev/null | grep -qx "AXERON_PLUGIN=$ID"; then
      echo "$p"
    fi
  done
}

for p in $(scan_pids); do
  kill -TERM "$p" 2>/dev/null
done
sleep 1
for p in $(scan_pids); do
  kill -KILL "$p" 2>/dev/null
done
echo "stopped $ID"
