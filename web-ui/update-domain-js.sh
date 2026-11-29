#!/bin/bash

# 更新 domain-js.js 文件到 web-ui/public 目录
echo "🔨 编译并打包 domain-js..."

cd ..

# 使用 webpack 打包，将所有依赖（包括 kotlin-stdlib）打包到一个文件中
echo "📦 运行 webpack 打包..."
./gradlew :domain-js:jsBrowserProductionWebpack -x kotlinStoreYarnLock

if [ $? -eq 0 ]; then
    echo "✅ 编译成功"
    
    # 复制 webpack 打包后的文件
    cp domain-js/build/kotlin-webpack/js/productionExecutable/domain-js.js web-ui/public/domain-js.js
    
    if [ $? -eq 0 ]; then
        echo "✅ domain-js.js 已更新到 web-ui/public/"
        echo ""
        echo "🎉 完成！现在可以刷新浏览器测试了。"
    else
        echo "❌ 复制文件失败"
        exit 1
    fi
else
    echo "❌ 编译失败"
    exit 1
fi
