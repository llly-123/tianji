#! /bin/sh
SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
BASE_PATH="${BASE_PATH:-/usr/local/src/jenkins/workspace/tjxt-dev-build}"
PROJECT_NAME=""
PROJECT_PATH=''
CONTAINER_NAME=""
JAVA_OPTS="-Xms300m -Xmx300m"
PORT=8080
DEBUG_PORT=0
while getopts "c:n:d:p:o:a:" opt; do
    case $opt in
         c)
            CONTAINER_NAME=$OPTARG
          ;;
         n)
            PROJECT_NAME=$OPTARG
          ;;
         d)
            PROJECT_PATH=$OPTARG
          ;;
         p)
            PORT=$OPTARG
          ;;
         o)
            [ -n "$OPTARG" ] && JAVA_OPTS=$OPTARG
          ;;
         a)
            [ -n "$OPTARG" ] && DEBUG_PORT=$OPTARG
          ;;
         ?)
            echo "unkonw argument"
            exit 1
          ;;
    esac
done
if [ "$DEBUG_PORT" = "0" ]; then
  JAVA_OPTS=$JAVA_OPTS
else
  JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
fi
IMAGE_NAME="${CONTAINER_NAME}:latest"

# 每个服务使用独立构建目录，避免多个部署任务并发时互相覆盖 app.jar
BUILD_ROOT="/usr/local/src/build"
mkdir -p "${BUILD_ROOT}" || exit 1
BUILD_DIR=$(mktemp -d "${BUILD_ROOT}/${CONTAINER_NAME}.XXXXXX") || exit 1
trap 'rm -rf "${BUILD_DIR}"' EXIT

echo "copy xx.jar from ${BASE_PATH}/${PROJECT_PATH}"
cp "${BASE_PATH}/${PROJECT_PATH}/target/${PROJECT_NAME}.jar" "${BUILD_DIR}/app.jar" || exit 1
cp "${SCRIPT_DIR}/Dockerfile" "${BUILD_DIR}/Dockerfile" || exit 1
cd "${BUILD_DIR}" || exit 1

echo "begin to build ${PROJECT_NAME} image ！！"

docker rm -f "${CONTAINER_NAME}" >/dev/null 2>&1 || true
docker rmi "${IMAGE_NAME}" >/dev/null 2>&1 || true

docker build -t "${IMAGE_NAME}" . || exit 1
echo "${PROJECT_NAME} image build success，java_opts = $JAVA_OPTS ！！^_^"

echo "begin to create container ${CONTAINER_NAME}，port: ${PORT} ！！"

if [ "$DEBUG_PORT" = "0" ]; then
  echo "run in normal mode"
  docker run -d --name "${CONTAINER_NAME}" \
   -p "${PORT}:${PORT}" \
   -e JAVA_OPTS="${JAVA_OPTS}" \
   --memory 300m --memory-swap -1 \
   --restart=always \
   --network heima-net "${IMAGE_NAME}" \
  || exit 1
else
  echo "run in debug mode"
  docker run -d --name "${CONTAINER_NAME}" \
   -p "${PORT}:${PORT}" \
   -p "${DEBUG_PORT}:5005" \
   -e JAVA_OPTS="${JAVA_OPTS}" \
   --restart=always \
   --network heima-net "${IMAGE_NAME}" \
  || exit 1
fi
echo "container is running now !! ^_^"
exit 0
