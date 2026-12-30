#!/system/bin/sh
# Scans installed plugins and running plugin processes.
PLUGINS_DIR="$1"
for d in "$PLUGINS_DIR"/*; do
  [ -d "$d" ] || continue
  id=${d##*/}
  printf '@@P %s\n' "$id"
  printf 'F disable=%s webui=%s action=%s service=%s uninstall=%s postfs=%s\n' \
    "$([ -f "$d/disable" ] && echo 1 || echo 0)" \
    "$([ -f "$d/webroot/index.html" ] && echo 1 || echo 0)" \
    "$([ -f "$d/action.sh" ] && echo 1 || echo 0)" \
    "$([ -f "$d/service.sh" ] && echo 1 || echo 0)" \
    "$([ -f "$d/uninstall.sh" ] && echo 1 || echo 0)" \
    "$([ -f "$d/post-fs-data.sh" ] && echo 1 || echo 0)"
  echo '@@PROP'
  [ -f "$d/module.prop" ] && base64 "$d/module.prop" 2>/dev/null
  echo '@@ENDP'
done
for e in /proc/[0-9]*/environ; do
  [ -r "$e" ] || continue
  p=${e#/proc/}
  p=${p%/environ}
  [ "$p" = "$$" ] && continue
  m=$(tr '\0' '\n' < "$e" 2>/dev/null | grep '^AXERON_PLUGIN=' | head -n 1)
  [ -n "$m" ] && printf '@@R %s %s\n' "${m#AXERON_PLUGIN=}" "$p"
done
echo '@@DONE'
