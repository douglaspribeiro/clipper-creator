#!/usr/bin/env bash
# Build the project locally, then publish a linux/arm64 image to GHCR.
# Usage: ./scripts/push-docker.sh [--tag TAG]
#
# Prerequisites:
#   docker buildx create --use --name multi-arch-builder
#   echo "$GHCR_TOKEN" | docker login ghcr.io -u "$GHCR_USER" --password-stdin

set -euo pipefail

GHCR_USER="${GHCR_USER:-douglaspribeiro}"
IMAGE="${IMAGE:-ghcr.io/${GHCR_USER}/clipper-creator}"
PLATFORM="${PLATFORM:-linux/arm64}"
MAVEN_IMAGE="${MAVEN_IMAGE:-maven:3.9-eclipse-temurin-25}"
MAVEN_CACHE_DIR="${MAVEN_CACHE_DIR:-/tmp/clipper-creator-m2}"
TAG=""

usage() {
  cat <<'EOF'
Usage:
  ./scripts/push-docker.sh [--tag TAG]

Options:
  --tag TAG   Also publish this explicit tag instead of the git build number.
  -h, --help  Show this help.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --tag) TAG="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *)
      echo "Invalid option: $1" >&2
      usage
      exit 1
      ;;
  esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "$PROJECT_ROOT"

export SOURCE_DATE_EPOCH=1577836800

GIT_SHA="$(git rev-parse --short HEAD 2>/dev/null || echo "unknown")"
GIT_MSG="$(git log -1 --pretty=%s 2>/dev/null || echo "")"
VERSION="${TAG:-v$(git rev-list --count HEAD 2>/dev/null || echo 0)}"

if ! git diff --quiet HEAD 2>/dev/null; then
  echo "Warning: working tree has uncommitted changes; the image will include them."
  echo "         The git-derived tag may not be reproducible from commit ${GIT_SHA}."
fi

if [[ ! -f Dockerfile ]]; then
  echo "Dockerfile not found at ${PROJECT_ROOT}/Dockerfile" >&2
  exit 1
fi

echo "[maven] clean package (${MAVEN_IMAGE})"
mkdir -p "$MAVEN_CACHE_DIR"
docker run --rm \
  --user "$(id -u):$(id -g)" \
  -v "${PROJECT_ROOT}:/workspace" \
  -v "${MAVEN_CACHE_DIR}:/tmp/m2" \
  -w /workspace \
  "$MAVEN_IMAGE" \
  mvn -Dmaven.repo.local=/tmp/m2/repository clean package

echo "[docker] publishing ${IMAGE}:${VERSION} (${PLATFORM})"
echo "         commit: ${GIT_SHA} ${GIT_MSG}"

if ! docker buildx inspect multi-arch-builder >/dev/null 2>&1; then
  docker buildx create --use --name multi-arch-builder
else
  docker buildx use multi-arch-builder
fi

docker buildx build \
  --platform "${PLATFORM}" \
  --build-arg APP_VERSION="${VERSION}" \
  --build-arg SOURCE_DATE_EPOCH="${SOURCE_DATE_EPOCH}" \
  -t "${IMAGE}:latest" \
  -t "${IMAGE}:${VERSION}" \
  --label "org.opencontainers.image.revision=${GIT_SHA}" \
  --label "org.opencontainers.image.version=${VERSION}" \
  --label "app.commit.message=${GIT_MSG}" \
  --output type=image,push=true,rewrite-timestamp=true \
  .

echo "[ok] published ${IMAGE}:${VERSION} and ${IMAGE}:latest"

if [[ -z "$TAG" ]]; then
  if git rev-parse "$VERSION" >/dev/null 2>&1; then
    echo "[git] tag ${VERSION} already exists"
  else
    git tag -a "$VERSION" -m "build ${VERSION} - ${GIT_MSG}"
    git push origin "$VERSION"
    echo "[git] tag ${VERSION} pushed"
  fi
fi

docker buildx stop multi-arch-builder >/dev/null 2>&1 || true
