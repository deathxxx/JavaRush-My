# .zshrc of the course terminal startup files for zsh: what they are for is written in .zshenv. Sources .zshrc
# of JR_ZDOTDIR (the user's .zshrc and the integration of the IDE), leaves ZDOTDIR as that file left it, so that
# zsh reads .zlogin from there, and only then goes to JR_TASK_DIR. ASCII only, LF only.

__jr_zdotdir=${ZDOTDIR-}
# /etc/zshrc of macOS points HISTFILE into ZDOTDIR, that is into this folder: where it would have been without
# the plugin (the .zshrc of the IDE then corrects it, as usual).
if [[ -n "$__jr_zdotdir" && "${HISTFILE-}" == "$__jr_zdotdir/.zsh_history" ]]; then
  HISTFILE="${JR_ZDOTDIR:-$HOME}/.zsh_history"
fi
if [[ -n "${JR_ZDOTDIR-}" ]]; then
  ZDOTDIR=$JR_ZDOTDIR
else
  builtin unset ZDOTDIR
fi
if [[ "${ZDOTDIR:-$HOME}" != "$__jr_zdotdir" && -f "${ZDOTDIR:-$HOME}/.zshrc" ]]; then
  builtin source "${ZDOTDIR:-$HOME}/.zshrc"
fi
# A plain cd, as typed: chpwd hooks of the user's .zshrc (nvm, direnv) see the task folder; cd - leads back.
if [[ -n "${JR_TASK_DIR-}" && -d "$JR_TASK_DIR" ]]; then
  builtin cd -- "$JR_TASK_DIR" 2> /dev/null || builtin :
fi
builtin unset JR_ZDOTDIR JR_TASK_DIR __jr_zdotdir
