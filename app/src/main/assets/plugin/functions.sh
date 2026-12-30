#!/system/bin/sh
# LIGHT Vanguard plugin installer functions.
# Modeled after the Magisk / KernelSU / AxManager module installer contract:
# functions.sh is sourced, then install_plugin <autoEnable> runs customize.sh sourced
# with MODPATH, TMPDIR, ZIPFILE, ARCH, IS64BIT, API, MODID, MODNAME, MODAUTH set.

ui_print() {
  echo "$1"
}

abort() {
  ui_print "$1"
  [ -n "$MODPATH" ] && rm -rf "$MODPATH"
  [ -n "$TMPDIR" ] && rm -rf "$TMPDIR"
  exit 1
}

print_title() {
  local len line1len line2len bar
  line1len=$(echo -n "$1" | wc -c)
  line2len=$(echo -n "$2" | wc -c)
  len=$line2len
  [ "$line1len" -gt "$line2len" ] && len=$line1len
  len=$((len + 2))
  bar=$(printf "%${len}s" | tr ' ' '*')
  ui_print "$bar"
  ui_print " $1 "
  [ "$2" ] && ui_print " $2 "
  ui_print "$bar"
}

grep_prop() {
  local REGEX="s/^$1=//p"
  shift
  local FILES="$@"
  [ -z "$FILES" ] && FILES='/system/build.prop'
  cat $FILES 2>/dev/null | tr -d '\r' | sed -n "$REGEX" | head -n 1
}

grep_get_prop() {
  result=$(grep_prop "$@")
  if [ -z "$result" ]; then
    getprop "$1"
  else
    echo "$result"
  fi
}

api_level_arch_detect() {
  API=$(grep_get_prop ro.build.version.sdk)
  ABI=$(grep_get_prop ro.product.cpu.abi)
  if [ "$ABI" = "arm64-v8a" ]; then
    ARCH=arm64
    ABI32=armeabi-v7a
    IS64BIT=true
  elif [ "$ABI" = "x86_64" ]; then
    ARCH=x64
    ABI32=x86
    IS64BIT=true
  elif [ "$ABI" = "armeabi-v7a" ]; then
    ARCH=arm
    ABI32=armeabi-v7a
    IS64BIT=false
  elif [ "$ABI" = "x86" ]; then
    ARCH=x86
    ABI32=x86
    IS64BIT=false
  elif [ "$ABI" = "riscv64" ]; then
    ARCH=riscv64
    ABI32=riscv32
    IS64BIT=true
  fi
}

set_perm() {
  chown "$2":"$3" "$1" 2>/dev/null
  chmod "$4" "$1" || return 1
  [ -n "$5" ] && chcon "$5" "$1" 2>/dev/null
  return 0
}

set_perm_recursive() {
  find "$1" -type d 2>/dev/null | while read -r dir; do
    set_perm "$dir" "$2" "$3" "$4" "$6"
  done
  find "$1" -type f -o -type l 2>/dev/null | while read -r file; do
    set_perm "$file" "$2" "$3" "$5" "$6"
  done
}

install_plugin() {
  local AUTO_ENABLE=$1
  [ -n "$AXERONDIR" ] || abort "! AXERONDIR is not set"
  [ -n "$TMPDIR" ] || abort "! TMPDIR is not set"
  TMPDIR="$TMPDIR/install"
  rm -rf "$TMPDIR"
  mkdir -p "$TMPDIR"
  cd "$TMPDIR" || exit 1

  api_level_arch_detect

  TMPPROP=$TMPDIR/module.prop
  unzip -o "$ZIPFILE" module.prop -d "$TMPDIR" >&2
  [ ! -f "$TMPPROP" ] && abort "! Error: module.prop not detected!"

  local MODROOT="$AXERONDIR/plugins"
  local MODROOT_UPDATE="$AXERONDIR/plugins_update"
  MODID=$(grep_prop id "$TMPPROP")
  MODNAME=$(grep_prop name "$TMPPROP")
  MODAUTH=$(grep_prop author "$TMPPROP")
  MODPLUGIN=$(grep_prop axeronPlugin "$TMPPROP")
  [ -z "$MODPLUGIN" ] && MODPLUGIN=$(grep_prop lightPlugin "$TMPPROP")

  # The id names the plugin folder that gets rm -rf'd below: reject empty, "/" or "..".
  echo "$MODID" | grep -qE '^[a-zA-Z][a-zA-Z0-9._-]+$' || abort "! Invalid module id: '$MODID'"

  [ -z "$MODPLUGIN" ] && abort "! This ZIP is not a compatible plugin (module.prop has no axeronPlugin)"
  case "$MODPLUGIN" in
    *[!0-9]*) abort "! Invalid axeronPlugin value: '$MODPLUGIN'" ;;
  esac
  [ "$MODPLUGIN" -gt "$AXERONVER" ] && abort "! This plugin needs a newer plugin host (>= $MODPLUGIN)"

  MODPATH=$MODROOT/$MODID
  MODPATH_UPDATE=$MODROOT_UPDATE/$MODID

  export AXERON_PLUGIN="$MODID"

  rm -rf "$MODPATH"
  mkdir -p "$MODPATH"

  print_title "$MODNAME" "by $MODAUTH"
  print_title "Powered by LIGHT Vanguard"

  unzip -o "$ZIPFILE" customize.sh -d "$MODPATH" >&2

  if ! grep -q '^SKIPUNZIP=1$' "$MODPATH/customize.sh" 2>/dev/null; then
    ui_print "- Extracting plugin files"
    unzip -o "$ZIPFILE" -x 'META-INF/*' -d "$MODPATH" >&2
    set_perm_recursive "$MODPATH" "$(id -u)" "$(id -g)" 0755 0755
  fi

  # customize.sh is sourced, not executed: it must use abort instead of exit.
  [ -f "$MODPATH/customize.sh" ] && . "$MODPATH/customize.sh"

  rm -rf "$MODPATH/customize.sh" "$MODPATH/README.md" "$MODPATH/.git"*
  cd /
  rm -rf "$TMPDIR"

  rm -rf "$MODPATH_UPDATE"
  mkdir -p "$MODPATH_UPDATE"
  touch "$MODPATH/update"
  touch "$MODPATH_UPDATE/update_install"
  if [ "$AUTO_ENABLE" = "true" ]; then
    rm -f "$MODPATH/disable"
  else
    touch "$MODPATH/disable"
  fi

  ui_print "- Done"
}
