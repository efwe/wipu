#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

# Use the Gradle project version for the build and transported image.
version=$(./gradlew --console=plain -q properties | awk '$1 == "version:" { print $2 }')
if [[ ! "$version" =~ ^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$ ]]; then
  echo "Invalid container image version: $version" >&2
  exit 1
fi
image="localhost/wipu:$version"
remote=fw@hilda.123k.org
archive_dir=$(mktemp -d)
trap 'rm -rf -- "$archive_dir"' EXIT

# Build and transport before interrupting the running service.
./gradlew clean quarkusBuild \
  -Dquarkus.package.jar.enabled=true \
  -Dquarkus.container-image.build=true \
  -Dquarkus.container-image.builder=podman \
  "-Dquarkus.container-image.image=$image"

podman save -o "$archive_dir/wipu-quarkus.tar" "$image"
ssh "$remote" mkdir -p /home/fw/wipu/images
scp "$archive_dir/wipu-quarkus.tar" "$remote:/home/fw/wipu/images/wipu-quarkus.tar"

# Load and tag as fw (the unit's Podman user).
ssh "$remote" bash -se -- "$image" <<'REMOTE'
podman load -i /home/fw/wipu/images/wipu-quarkus.tar
podman tag "$1" localhost/wipu:latest
REMOTE

# Use a separate terminal session so sudo can prompt for a password.
ssh -t "$remote" 'sudo systemctl restart wipu.service && systemctl is-active wipu.service'
