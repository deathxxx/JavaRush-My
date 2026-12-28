# .zlogin of the course terminal startup files for zsh: what they are for is written in .zshenv. Normally not
# read: .zshrc hands ZDOTDIR over for good, and zsh reads .zlogin from there. A safety net, as the .zlogin of
# the IDE: a login shell that has not read .zshrc sources .zlogin of JR_ZDOTDIR. ASCII only, LF only.

__jr_zdotdir=${ZDOTDIR-}
if [[ -n "${JR_ZDOTDIR-}" ]]; then
  ZDOTDIR=$JR_ZDOTDIR
else
  builtin unset ZDOTDIR
fi
if [[ "${ZDOTDIR:-$HOME}" != "$__jr_zdotdir" && -f "${ZDOTDIR:-$HOME}/.zlogin" ]]; then
  builtin source "${ZDOTDIR:-$HOME}/.zlogin"
fi
builtin unset JR_ZDOTDIR JR_TASK_DIR __jr_zdotdir
