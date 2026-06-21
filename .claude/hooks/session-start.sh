#!/bin/bash
# Session-start hook for Claude Code on the web.
#
# Installs mise and the tools declared in mise.toml so that java and scala are
# on PATH for the rest of the session. Skips silently when not running in a
# remote Claude session.
set -euo pipefail

if [ "${CLAUDE_CODE_REMOTE:-}" != "true" ]; then
  exit 0
fi

REPO_ROOT="${CLAUDE_PROJECT_DIR:-$(pwd)}"
MISE_BIN="$HOME/.local/bin/mise"
MISE_SHIMS="$HOME/.local/share/mise/shims"

install_mise_via_canonical() {
  curl -fsSL https://mise.run | sh
}

install_mise_via_github() {
  local version asset url tmp
  version=$(curl -fsSI https://github.com/jdx/mise/releases/latest \
              | grep -i '^location:' \
              | sed -E 's@.*tag/v([0-9.]+).*@\1@' \
              | tr -d '\r\n ')
  if [ -z "$version" ]; then
    echo "Could not discover latest mise version from GitHub" >&2
    return 1
  fi
  asset="mise-v${version}-linux-x64.tar.gz"
  url="https://github.com/jdx/mise/releases/download/v${version}/${asset}"
  tmp=$(mktemp -d)
  echo "Downloading mise ${version} from GitHub releases..."
  curl -fsSL "$url" -o "$tmp/mise.tar.gz"
  tar -xzf "$tmp/mise.tar.gz" -C "$tmp"
  mkdir -p "$HOME/.local/bin"
  install -m 0755 "$tmp/mise/bin/mise" "$MISE_BIN"
  rm -rf "$tmp"
}

if ! command -v mise >/dev/null 2>&1 && [ ! -x "$MISE_BIN" ]; then
  echo "Installing mise..."
  install_mise_via_canonical || install_mise_via_github
fi

export PATH="$HOME/.local/bin:$MISE_SHIMS:$PATH"

echo "Installing tools from mise.toml..."
cd "$REPO_ROOT"
mise install --yes

if [ -n "${CLAUDE_ENV_FILE:-}" ]; then
  {
    echo "export PATH=\"\$HOME/.local/bin:\$HOME/.local/share/mise/shims:\$PATH\""
  } >> "$CLAUDE_ENV_FILE"
fi

echo "Tool versions:"
mise current || true
echo "session-start hook complete."
