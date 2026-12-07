#!/usr/bin/env bash
set -euo pipefail

platform=$1
game=$2
loader=$3

case "$platform" in
    modrinth) token=${MODRINTH_TOKEN:-}; secret=MODRINTH_TOKEN ;;
    curseforge) token=${CURSEFORGE_TOKEN:-}; secret=CURSEFORGE_TOKEN ;;
    *) printf 'Unknown release platform: %s\n' "$platform" >&2; exit 2 ;;
esac

if [[ -z "$token" ]]; then
    printf '::error::%s %s %s requires the %s repository secret. No file was uploaded.\n' "$platform" "$game" "$loader" "$secret" >&2
    exit 1
fi

check_catalog() {
    case "$platform" in
        modrinth)
            local api=https://api.modrinth.com/v2/tag
            local agent='Nova-Committee/Re-Avaritia (GitHub Actions release)'
            curl -fsS --max-time 30 -A "$agent" "$api/game_version" |
                jq -e --arg game "$game" 'any(.[]; .version == $game)' >/dev/null || return 1
            curl -fsS --max-time 30 -A "$agent" "$api/loader" |
                jq -e --arg loader "$loader" 'any(.[]; .name == $loader and (.supported_project_types | index("mod")))' >/dev/null
            ;;
        curseforge)
            local api=https://minecraft.curseforge.com/api/game
            local types
            types=$(printf 'X-Api-Token: %s\n' "$token" | curl -fsS --max-time 30 -H @- "$api/version-types?cache=true") || return 1
            printf 'X-Api-Token: %s\n' "$token" | curl -fsS --max-time 30 -H @- "$api/versions?cache=true" |
                jq -e --argjson types "$types" --arg game "$game" --arg loader "$loader" '
                    def ids($prefix): $types | map(select(.slug | startswith($prefix)) | .id);
                    ids("minecraft") as $games | ids("modloader") as $loaders |
                    any(.[]; .gameVersionTypeID as $id | ($games | index($id)) != null and .name == $game)
                    and any(.[]; .gameVersionTypeID as $id | ($loaders | index($id)) != null
                        and (.name | ascii_downcase | gsub("[^a-z0-9]"; "")) == $loader)
                ' >/dev/null
            ;;
    esac
}

if ! check_catalog; then
    printf '::error::Could not verify exact support on %s for Minecraft %s and %s. Check the catalog or API error above. No file was uploaded.\n' "$platform" "$game" "$loader" >&2
    exit 1
fi
printf 'Verified %s catalog support for Minecraft %s and %s.\n' "$platform" "$game" "$loader"
