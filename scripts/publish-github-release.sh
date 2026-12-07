#!/usr/bin/env bash
set -euo pipefail

tag=$1
cd -- "$2"
sha256sum --check --strict SHA256SUMS.txt
mapfile -t jars < <(awk '{print $2}' SHA256SUMS.txt)
assets=("${jars[@]}" SHA256SUMS.txt)

if ! state=$(gh release view "$tag" --json isDraft,assets); then
    gh release create "$tag" --verify-tag --draft --generate-notes --title "Re:Avaritia ${tag#v}"
    state=$(gh release view "$tag" --json isDraft,assets)
fi

# A retry can complete a draft or add missing files to an existing release.
# Compare existing files before uploading anything so a retry preserves published bytes.
existing=$(jq -r '.assets[].name' <<< "$state")
if [[ -n "$existing" ]]; then
    while IFS= read -r asset; do
        if [[ ! -f "$asset" || ! " ${assets[*]} " == *" $asset "* ]]; then
            printf '::error::Unexpected asset on %s: %s\n' "$tag" "$asset" >&2
            exit 1
        fi
        if ! gh release download "$tag" --pattern "$asset" --output - | cmp -s -- "$asset" -; then
            printf '::error::Existing asset does not match the staged bytes on %s: %s\n' "$tag" "$asset" >&2
            exit 1
        fi
    done <<< "$existing"
fi

missing=()
for asset in "${assets[@]}"; do
    if ! grep -Fxq -- "$asset" <<< "$existing"; then
        missing+=("$asset")
    fi
done
if ((${#missing[@]})); then
    gh release upload "$tag" "${missing[@]}"
fi
expected=$(printf '%s\n' "${assets[@]}" | jq -Rs 'split("\n") | map(select(length > 0)) | sort')
state=$(gh release view "$tag" --json url,isDraft,assets)
if ! jq -e --argjson expected "$expected" '([.assets[].name] | sort) == $expected' <<< "$state" >/dev/null; then
    printf '::error::Release %s does not contain the complete staged asset set.\n' "$tag" >&2
    exit 1
fi
if [[ $(jq -r '.isDraft' <<< "$state") == true ]]; then
    gh release edit "$tag" --draft=false
    state=$(gh release view "$tag" --json url,isDraft,assets)
fi
jq -e 'select(.isDraft == false) | {url, assets: [.assets[].name]}' <<< "$state"
