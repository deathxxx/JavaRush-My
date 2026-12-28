# Course terminal startup files of the JavaRush / CodeGym IDE plugin for zsh on macOS and Linux: .zshenv,
# .zprofile, .zshrc and .zlogin of the folder the plugin gives a tab as ZDOTDIR. The plugin writes them into
# the IDE system folder and rewrites them whenever they differ from the copies inside the plugin: do not edit.
#
# A zsh tab of the course project that starts in the project root or in the folder of another task (IDE 2026.3
# gives every new tab the folder it computed once, IJPL-248746) starts with
#   ZDOTDIR     = this folder,
#   JR_ZDOTDIR  = the ZDOTDIR the tab had before: the shell integration folder of the IDE or the user's own one
#                 (none: the home folder),
#   JR_TASK_DIR = the folder of the current task.
# Each file here sources the file of the same name from JR_ZDOTDIR with ZDOTDIR pointing there, as zsh itself
# would have, and follows ZDOTDIR if that file moved it. .zshrc hands ZDOTDIR over for good (the .zshrc of the
# IDE sources the user's .zshrc, restores the user's ZDOTDIR and adds its integration) and only then goes to
# JR_TASK_DIR. ASCII only, LF only.

__jr_zdotdir=${ZDOTDIR-}
if [[ -n "${JR_ZDOTDIR-}" ]]; then
  ZDOTDIR=$JR_ZDOTDIR
else
  builtin unset ZDOTDIR
fi
if [[ "${ZDOTDIR:-$HOME}" != "$__jr_zdotdir" && -f "${ZDOTDIR:-$HOME}/.zshenv" ]]; then
  builtin source "${ZDOTDIR:-$HOME}/.zshenv"
fi
if [[ -n "${ZDOTDIR-}" ]]; then
  JR_ZDOTDIR=$ZDOTDIR
else
  builtin unset JR_ZDOTDIR
fi
ZDOTDIR=$__jr_zdotdir
builtin unset __jr_zdotdir
