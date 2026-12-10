#!/usr/bin/env bash
# Source this file before running Quarkus dev/test/native builds:
#   source scripts/podman-env.sh
# It points Testcontainers/Dev Services at the Podman socket. No Docker daemon is used.

if ! command -v podman >/dev/null 2>&1; then
  echo "podman is required but was not found in PATH" >&2
  return 1 2>/dev/null || exit 1
fi

PODMAN_SOCKET="$(podman info --format '{{.Host.RemoteSocket.Path}}' 2>/dev/null || true)"
if [ -z "${PODMAN_SOCKET}" ]; then
  PODMAN_SOCKET="${XDG_RUNTIME_DIR:-/run/user/$(id -u)}/podman/podman.sock"
fi

export DOCKER_HOST="unix://${PODMAN_SOCKET}"
export TESTCONTAINERS_RYUK_DISABLED=true

if [ ! -S "${PODMAN_SOCKET}" ]; then
  echo "Podman socket not found at ${PODMAN_SOCKET}" >&2
  echo "Start it with: systemctl --user enable podman.socket --now" >&2
  echo "Or: podman system service --time=0 unix://${PODMAN_SOCKET} &" >&2
  return 1 2>/dev/null || exit 1
fi

echo "DOCKER_HOST=${DOCKER_HOST}"
