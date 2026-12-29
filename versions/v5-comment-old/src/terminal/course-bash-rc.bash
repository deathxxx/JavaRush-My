# Course terminal rc file of the JavaRush / CodeGym IDE plugin. The plugin writes it into the IDE system folder
# and rewrites it whenever it differs from the copy inside the plugin: do not edit.
#
# Git Bash tabs of the course project on Windows start as   bash.exe --rcfile <this file> -i
# with JR_INTEGRATION_SCRIPT = the bash integration script of the running IDE and, if the tab has to move,
# JR_TASK_DIR = the folder of the current task. This file:
#  1. rewrites the IDE's _INTELLIJ_FORCE_* variables so that the integration script applies them right in
#     Git Bash: it reads them with "read" without -r, which eats backslashes, and glues a Windows ';' list to
#     a POSIX ':' PATH. PATH gets a POSIX list, other Windows paths get forward slashes (C:/...);
#  2. goes to JR_TASK_DIR if it is an existing folder (new tabs start in the project root: the plugin no longer
#     gives the IDE a folder on Windows, as IDE 2026.3 remembers the first answer for all later tabs);
#  3. sources the integration script at top level (it finds its neighbours by BASH_SOURCE and handles
#     LOGIN_SHELL itself) or, without one, reads the startup files the same way it would.
# ASCII only, LF only: Git Bash reads this file as is.

# One Windows path to POSIX without cygpath: C:\a\b -> /c/a/b. Result in __jr_out.
__jr_posix_entry() {
  local p=${1//\\//}
  case $p in
    [A-Za-z]: | [A-Za-z]:/*)
      local d=${p:0:1}
      __jr_out="/${d,,}${p:2}"
      ;;
    *) __jr_out=$p ;;
  esac
}

# One Windows path to POSIX: cygpath if there is one, else __jr_posix_entry. Result in __jr_out.
__jr_posix_path() {
  __jr_out=
  if command -v cygpath > /dev/null 2>&1; then
    __jr_out=$(cygpath -u -- "$1" 2> /dev/null) || __jr_out=
  fi
  if [ -z "$__jr_out" ]; then
    __jr_posix_entry "$1"
  fi
}

# Windows ';' list to POSIX ':' list: empty entries dropped, a leading or trailing separator kept
# (the IDE ends a prepended value with one). Result in __jr_out.
__jr_posix_list() {
  local list=$1 rest entry joined= converted= lead= trail=
  case $list in \;*) lead=: ;; esac
  case $list in *\;) trail=: ;; esac
  rest="$list;"
  while [ -n "$rest" ]; do
    entry=${rest%%;*}
    rest=${rest#*;}
    if [ -n "$entry" ]; then
      joined=${joined:+$joined;}$entry
    fi
  done
  if [ -z "$joined" ]; then
    __jr_out=
    return
  fi
  if command -v cygpath > /dev/null 2>&1; then
    converted=$(cygpath -u -p -- "$joined" 2> /dev/null) || converted=
  fi
  if [ -z "$converted" ]; then
    rest="$joined;"
    while [ -n "$rest" ]; do
      entry=${rest%%;*}
      rest=${rest#*;}
      __jr_posix_entry "$entry"
      converted=${converted:+$converted:}$__jr_out
    done
  fi
  __jr_out=$lead$converted$trail
}

# _INTELLIJ_FORCE_SET_*, _INTELLIJ_FORCE_PREPEND_*, _INTELLIJ_FORCE_APPEND_*: PATH to a POSIX list,
# a value that starts as a Windows path (C:\..., \\server\...) to forward slashes, the rest as is.
__jr_fix_force_variables() {
  local name value
  for name in "${!_INTELLIJ_FORCE_@}"; do
    value=${!name}
    case $name in
      _INTELLIJ_FORCE_SET_PATH | _INTELLIJ_FORCE_PREPEND_PATH | _INTELLIJ_FORCE_APPEND_PATH)
        case $value in
          *\\* | *\;* | [A-Za-z]:*)
            __jr_posix_list "$value"
            export "$name=$__jr_out"
            ;;
        esac
        ;;
      _INTELLIJ_FORCE_SET_* | _INTELLIJ_FORCE_PREPEND_* | _INTELLIJ_FORCE_APPEND_*)
        case $value in
          [A-Za-z]:\\* | \\\\*) export "$name=${value//\\//}" ;;
        esac
        ;;
    esac
  done
}

__jr_fix_force_variables

if [ -n "${JR_TASK_DIR-}" ]; then
  __jr_posix_path "$JR_TASK_DIR"
  if [ -d "$__jr_out" ] && builtin cd -- "$__jr_out" 2> /dev/null; then
    unset OLDPWD
  fi
fi

__jr_script=${JR_INTEGRATION_SCRIPT-}
unset JR_INTEGRATION_SCRIPT JR_TASK_DIR __jr_out
unset -f __jr_posix_entry __jr_posix_path __jr_posix_list __jr_fix_force_variables

if [ -n "$__jr_script" ] && [ -r "$__jr_script" ]; then
  source "$__jr_script"
elif [ -n "${LOGIN_SHELL-}" ]; then
  unset LOGIN_SHELL
  if [ -f /etc/profile ]; then
    source /etc/profile
  fi
  if [ -f ~/.bash_profile ]; then
    source ~/.bash_profile
  elif [ -f ~/.bash_login ]; then
    source ~/.bash_login
  elif [ -f ~/.profile ]; then
    source ~/.profile
  fi
elif [ -f ~/.bashrc ]; then
  source ~/.bashrc
fi
unset __jr_script
