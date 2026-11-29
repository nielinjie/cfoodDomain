#!/bin/bash

# 构建 domain-js 并复制到 web-ui 的脚本
set -e  # 遇到错误立即退出

echo "========================================="
echo "🔨 构建 domain-js 并部署到 web-ui"
echo "========================================="
echo ""

# 获取脚本所在目录（项目根目录）
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DOMAIN_JS_DIR="$PROJECT_ROOT/domain-js"
WEB_UI_DIR="$PROJECT_ROOT/web-ui"

# 检查目录是否存在
if [ ! -d "$DOMAIN_JS_DIR" ]; then
    echo "❌ 错误: domain-js 目录不存在: $DOMAIN_JS_DIR"
    exit 1
fi

if [ ! -d "$WEB_UI_DIR" ]; then
    echo "❌ 错误: web-ui 目录不存在: $WEB_UI_DIR"
    exit 1
fi

# 确保 web-ui/public 目录存在
mkdir -p "$WEB_UI_DIR/public"

echo "📍 项目根目录: $PROJECT_ROOT"
echo "📍 domain-js 目录: $DOMAIN_JS_DIR"
echo "📍 web-ui 目录: $WEB_UI_DIR"
echo ""

# 进入项目根目录
cd "$PROJECT_ROOT"

# 清理旧的构建产物（可选）
echo "🧹 清理旧的构建产物..."
./gradlew :domain-js:clean -q

# 构建 domain-js
echo ""
echo "🔨 开始构建 domain-js..."
echo "   使用 webpack 打包生产环境版本..."
./gradlew :domain-js:jsBrowserProductionWebpack -x kotlinStoreYarnLock

if [ $? -ne 0 ]; then
    echo ""
    echo "❌ 构建失败！"
    exit 1
fi

echo ""
echo "✅ 构建成功！"
echo ""

# 查找生成的文件
PRODUCTION_JS="$DOMAIN_JS_DIR/build/kotlin-webpack/js/productionExecutable/domain-js.js"
PRODUCTION_MAP="${PRODUCTION_JS}.map"

if [ ! -f "$PRODUCTION_JS" ]; then
    echo "❌ 错误: 未找到生成的文件: $PRODUCTION_JS"
    exit 1
fi

# 显示文件大小
FILE_SIZE=$(du -h "$PRODUCTION_JS" | cut -f1)
echo "📦 生成的文件: $PRODUCTION_JS"
echo "📊 文件大小: $FILE_SIZE"

# 检查是否有 source map 文件
if [ -f "$PRODUCTION_MAP" ]; then
    MAP_SIZE=$(du -h "$PRODUCTION_MAP" | cut -f1)
    echo "🗺️  Source Map: $PRODUCTION_MAP ($MAP_SIZE)"
else
    echo "⚠️  警告: 未找到 source map 文件"
fi
echo ""

# 复制文件到 web-ui/public
echo "📋 复制文件到 web-ui/public..."
cp "$PRODUCTION_JS" "$WEB_UI_DIR/public/domain-js.js"

if [ $? -eq 0 ]; then
    echo "✅ JS 文件已成功复制到: $WEB_UI_DIR/public/domain-js.js"
else
    echo "❌ 复制 JS 文件失败！"
    exit 1
fi

# 复制 source map 文件（如果存在）
if [ -f "$PRODUCTION_MAP" ]; then
    cp "$PRODUCTION_MAP" "$WEB_UI_DIR/public/domain-js.js.map"
    if [ $? -eq 0 ]; then
        echo "✅ Source Map 文件已成功复制到: $WEB_UI_DIR/public/domain-js.js.map"
    else
        echo "⚠️  警告: 复制 source map 文件失败"
    fi
fi

echo ""
echo "========================================="
echo "🎉 完成！"
echo "========================================="
echo ""
echo "下一步操作："
echo "  1. 启动 web-ui 开发服务器:"
echo "     cd web-ui && npm run dev"
echo ""
echo "  2. 或者构建生产版本:"
echo "     cd web-ui && npm run build"
echo ""
echo "  3. 刷新浏览器查看更新"
echo ""
