# .zprofile of the course terminal startup files for zsh: what they are for is written in .zshenv. Read by a
# login shell (macOS): sources .zprofile of JR_ZDOTDIR the same way. ASCII only, LF only.

__jr_zdotdir=${ZDOTDIR-}
if [[ -n "${JR_ZDOTDIR-}" ]]; then
  ZDOTDIR=$JR_ZDOTDIR
else
  builtin unset ZDOTDIR
fi
if [[ "${ZDOTDIR:-$HOME}" != "$__jr_zdotdir" && -f "${ZDOTDIR:-$HOME}/.zprofile" ]]; then
  builtin source "${ZDOTDIR:-$HOME}/.zprofile"
fi
if [[ -n "${ZDOTDIR-}" ]]; then
  JR_ZDOTDIR=$ZDOTDIR
else
  builtin unset JR_ZDOTDIR
fi
ZDOTDIR=$__jr_zdotdir
builtin unset __jr_zdotdir
