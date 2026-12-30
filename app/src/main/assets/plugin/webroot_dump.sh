#!/system/bin/sh
# Dumps every file under a plugin's webroot directory as base64 blocks for the app-side WebView.
cd "$1" || exit 1
find . -type f | while IFS= read -r f; do
  printf '@@FILE %s\n' "${f#./}"
  base64 "$f"
  echo '@@END'
done
