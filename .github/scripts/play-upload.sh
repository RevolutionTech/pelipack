#!/usr/bin/env bash
# Uploads an app bundle to the internal testing track of Google Play (Play Developer API v3).
#
# Usage: play-upload.sh <bundle.aab> <release-notes.txt>
# Environment: PLAY_ACCESS_TOKEN (OAuth token with the androidpublisher scope), APP_ID, VERSION,
#   PLAY_RELEASE_STATUS (optional, default "completed"; use "draft" while the Play app is still a draft).
set -euo pipefail

bundle=$1
notes_file=$2
: "${PLAY_ACCESS_TOKEN:?}" "${APP_ID:?}" "${VERSION:?}"
status=${PLAY_RELEASE_STATUS:-completed}

api="https://androidpublisher.googleapis.com/androidpublisher/v3/applications/$APP_ID"
upload_api="https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/$APP_ID"

# The token goes through a curl config on stdin, so it never appears in a process list or in the log.
call() {
  printf 'header = "Authorization: Bearer %s"\n' "$PLAY_ACCESS_TOKEN" |
    curl --fail-with-body --silent --show-error --config - "$@"
}

edit_id=$(call --request POST "$api/edits" | jq -r .id)
echo "Opened edit $edit_id"

version_code=$(call --request POST \
  --header "Content-Type: application/octet-stream" \
  --data-binary "@$bundle" \
  "$upload_api/edits/$edit_id/bundles?uploadType=media" | jq -r .versionCode)
echo "Uploaded $bundle as version code $version_code"

track_body=$(jq -n \
  --arg name "$VERSION" \
  --arg code "$version_code" \
  --arg status "$status" \
  --rawfile notes "$notes_file" \
  '{track: "internal", releases: [{
      name: $name,
      versionCodes: [$code],
      status: $status,
      releaseNotes: [{language: "en-US", text: $notes}]
  }]}')
call --request PUT \
  --header "Content-Type: application/json" \
  --data "$track_body" \
  "$api/edits/$edit_id/tracks/internal" > /dev/null
echo "Set the internal track to $VERSION ($status)"

call --request POST "$api/edits/$edit_id:commit" > /dev/null
echo "Committed edit $edit_id"
