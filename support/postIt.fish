#!/usr/bin/env fish
# `postIt.fish`: POST a GPX track with metadata via multipart form using `xh`.

function _usage
    echo "Usage: `postIt <metadata.json> <track.gpx>`"
    echo "Env:"
    echo "  POSTIT_URL   (required, exported)"
    echo "  POSTIT_AUTH  (required, exported)"
end

if test (count $argv) -ne 2
    _usage
    exit 2
end

set -l metadata_file $argv[1]
set -l gpx_file $argv[2]

if not test -f $metadata_file
    echo "Error: metadata file not found: $metadata_file" 1>&2
    exit 2
end

if not test -f $gpx_file
    echo "Error: gpx file not found: $gpx_file" 1>&2
    exit 2
end

if test -z "$POSTIT_URL"; or test -z "$POSTIT_AUTH"
    echo "Set and export POSTIT_URL and POSTIT_AUTH before running postIt." >&2
    exit 2
end

set -l url "$POSTIT_URL"
set -l auth "$POSTIT_AUTH"

set -l metadata (cat $metadata_file | string collect)

xh -v \
  --auth-type basic \
  --auth $auth \
  --form POST $url \
  metadata=$metadata \
  gpx@$gpx_file

