#!/usr/bin/env bash
# Renames this template (example app: "Message Board") to a new app.
# Usage: scripts/new-app.sh <slug> "<Display Name>"     e.g. scripts/new-app.sh recipe-box "Recipe Box"
# Run once, right after creating a repo from the template. Then replace the example `post` domain.
set -euo pipefail
cd "$(dirname "$0")/.."

SLUG="${1:?usage: scripts/new-app.sh <slug> \"<Display Name>\"}"
NAME="${2:?usage: scripts/new-app.sh <slug> \"<Display Name>\"}"
[[ "$SLUG" =~ ^[a-z][a-z0-9-]*$ ]] || { echo "slug must be lowercase letters, digits, dashes"; exit 1; }
[ -d backend/src/main/java/com/messageboard ] || { echo "already renamed"; exit 1; }

PKG="${SLUG//-/}"                                                         # recipe-box -> recipebox
PASCAL=$(echo "$SLUG" | sed -E 's/(^|-)([a-z])/\U\2/g')                    # recipe-box -> RecipeBox
LOWER_NAME=$(echo "$NAME" | tr '[:upper:]' '[:lower:]')

for root in backend/src/main/java backend/src/test/java; do
  git mv "$root/com/messageboard" "$root/com/$PKG"
done
git mv "backend/src/main/java/com/$PKG/MessageBoardApplication.java" "backend/src/main/java/com/$PKG/${PASCAL}Application.java"
git mv "backend/src/test/java/com/$PKG/MessageBoardFlowIT.java" "backend/src/test/java/com/$PKG/${PASCAL}FlowIT.java"

git ls-files -z | grep -zvE '(^|/)(package-lock\.json|mvnw(\.cmd)?)$|^scripts/new-app\.sh$|^\.claude/skills/new-app/' \
  | xargs -0 grep -lIZE 'essage[ -]?[Bb]oard' 2>/dev/null \
  | xargs -0 -r sed -i \
      -e "s/MessageBoardApplication/${PASCAL}Application/g" \
      -e "s/MessageBoardFlowIT/${PASCAL}FlowIT/g" \
      -e "s/com\.messageboard/com.${PKG}/g" \
      -e "s/message-board/${SLUG}/g" \
      -e "s/messageboard/${PKG}/g" \
      -e "s/Message Board/${NAME}/g" \
      -e "s/message board/${LOWER_NAME}/g"

(cd frontend && npm pkg set name="${SLUG}-frontend" >/dev/null && npm install --package-lock-only --silent >/dev/null 2>&1 || true)

for f in CLAUDE.md README.md; do sed -i '/<!-- template-only:start -->/,/<!-- template-only:end -->/d' "$f"; cat -s "$f" > "$f.tmp" && mv "$f.tmp" "$f"; done

# The generator belongs to the template only.
git rm -rq scripts/new-app.sh .claude/skills/new-app
rmdir scripts .claude/skills .claude 2>/dev/null || true

left=$(git grep -nIiE 'message.?board' -- . ':!*package-lock.json' || true)
[ -z "$left" ] || { echo "WARNING: leftover references:"; echo "$left"; }
echo "Renamed to $NAME ($SLUG, package com.$PKG). Next: replace the example 'post' domain."
