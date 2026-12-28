# Course terminal rc file of the JavaRush / CodeGym IDE plugin for bash on macOS and Linux. The plugin writes it
# into the IDE system folder and rewrites it whenever it differs from the copy inside the plugin: do not edit.
#
# A bash tab of the course project that starts in the project root or in the folder of another task (IDE 2026.3
# gives every new tab the folder it computed once, IJPL-248746) starts as   bash --rcfile <this file> -i
# with JR_INTEGRATION_SCRIPT = the bash integration script the IDE gave the tab as --rcfile (none if the shell
# integration of the IDE is off), LOGIN_SHELL = 1 for a login shell, as the IDE sets it, and JR_TASK_DIR = the
# folder of the current task. This file:
#  1. sources the integration script at top level, as bash would have sourced it as --rcfile (it reads the
#     startup files by LOGIN_SHELL itself and finds its neighbours by BASH_SOURCE) or, without one, reads the
#     startup files the same way;
#  2. only then goes to JR_TASK_DIR if it is an existing folder.
# bash 3.2 (/bin/bash of macOS): no bash 4 constructs. ASCII only, LF only.

__jr_script=${JR_INTEGRATION_SCRIPT-}
__jr_dir=${JR_TASK_DIR-}
unset JR_INTEGRATION_SCRIPT JR_TASK_DIR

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

if [ -n "$__jr_dir" ] && [ -d "$__jr_dir" ] && builtin cd -- "$__jr_dir" 2> /dev/null; then
  builtin unset OLDPWD
fi
builtin unset __jr_script __jr_dir
