#!/usr/bin/env bash
#
# 上传 app 端文章详情页静态资源到 MinIO
#
# 背景：文章详情页由 article 服务用 Freemarker 渲染后上传到 MinIO 的 leadnews 桶，
#       页面内以 /leadnews/js/*、/leadnews/css/* 绝对路径引用资源。
#       因此这些资源必须以 js/、css/ 为前缀写入同一个桶，否则 webview 打开详情页会 404。
#
# 用法：
#   MINIO_ENDPOINT=http://192.168.200.128:9000 \
#   MINIO_AK=minioadmin MINIO_SK=minioadmin \
#   ./upload-h5.sh
#
# 依赖：mc（MinIO Client）。未安装时先执行：
#   curl -sSL https://dl.min.io/client/mc/release/linux-amd64/mc -o /usr/local/bin/mc && chmod +x /usr/local/bin/mc
#
set -euo pipefail

MINIO_ENDPOINT="${MINIO_ENDPOINT:-http://192.168.200.128:9000}"
MINIO_AK="${MINIO_AK:-minioadmin}"
MINIO_SK="${MINIO_SK:-minioadmin}"
BUCKET="${BUCKET:-leadnews}"
# 前端资源目录，默认取仓库同级的 app-web
H5_DIR="${H5_DIR:-$(cd "$(dirname "$0")/../../app-web/leadnews" && pwd)}"
ALIAS="leadnews-h5"

if [ ! -d "$H5_DIR" ]; then
  echo "[ERROR] 未找到前端资源目录：$H5_DIR" >&2
  exit 1
fi

if ! command -v mc >/dev/null 2>&1; then
  echo "[ERROR] 未安装 mc，请先安装 MinIO Client" >&2
  exit 1
fi

echo "[1/4] 配置 MinIO 别名 $ALIAS -> $MINIO_ENDPOINT"
mc alias set "$ALIAS" "$MINIO_ENDPOINT" "$MINIO_AK" "$MINIO_SK" >/dev/null

echo "[2/4] 确保桶 $BUCKET 存在"
mc mb --ignore-existing "$ALIAS/$BUCKET" >/dev/null

echo "[3/4] 上传 js/ 与 css/"
mc cp --recursive "$H5_DIR/js/" "$ALIAS/$BUCKET/js/" >/dev/null
mc cp --recursive "$H5_DIR/css/" "$ALIAS/$BUCKET/css/" >/dev/null

echo "[4/4] 校验"
for f in js/vue.min.js js/vant.min.js js/axios.min.js js/index.js css/vant.css css/index.css; do
  if mc stat "$ALIAS/$BUCKET/$f" >/dev/null 2>&1; then
    echo "  OK   $BUCKET/$f"
  else
    echo "  FAIL $BUCKET/$f" >&2
    exit 1
  fi
done

echo "完成。文章静态页可通过 http://<minio>/$BUCKET/<articleId>.html 打开"
