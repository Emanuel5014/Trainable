#!/bin/sh
# Rebuilds app/src/main/assets/web/vendor/m3e.js: the M3E web components (https://github.com/matraic/m3e, MIT) the
# web dashboard uses, with Lit inside, as one file the phone serves itself (the dashboard has no build step and
# loads nothing from the internet). Run it to change the version or the list of components below.
#   tools/web_m3e_bundle.sh [version]
set -e
VERSION="${1:-2.13.9}"
OUT="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets/web/vendor/m3e.js"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
cd "$WORK"
npm init -y >/dev/null
npm i --silent "@m3e/web@$VERSION" lit tslib esbuild
cat > entry.js <<'JS'
import "@m3e/web/theme";
import "@m3e/web/button";
import "@m3e/web/icon-button";
import "@m3e/web/button-group";
import "@m3e/web/segmented-button";
import "@m3e/web/fab";
import "@m3e/web/chips";
import "@m3e/web/nav-bar";
import "@m3e/web/nav-rail";
import "@m3e/web/loading-indicator";
import "@m3e/web/progress-indicator";
import "@m3e/web/shape";
import "@m3e/web/switch";
import "@m3e/web/checkbox";
import "@m3e/web/tooltip";
import "@m3e/web/tabs";
import "@m3e/web/card";
import "@m3e/web/divider";
import "@m3e/web/badge";
import "@m3e/web/snackbar";
import "@m3e/web/dialog";
import "@m3e/web/menu";
import "@m3e/web/form-field";
import "@m3e/web/select";
import "@m3e/web/option";
JS
npx esbuild entry.js --bundle --format=esm --minify --target=es2022 --legal-comments=none \
  --banner:js="/* @m3e/web $VERSION (MIT, github.com/matraic/m3e) with lit (BSD-3-Clause). Built by tools/web_m3e_bundle.sh */" \
  --outfile="$OUT"
