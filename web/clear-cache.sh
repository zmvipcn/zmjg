#!/bin/bash
# clear-cache.sh - 清理 ThinkPHP 缓存和编译文件

cd /www/wwwroot/工资管理-app

echo "🔍 Scanning directories to clean..."

# Runtime directory
rm -rf runtime/cache/*
rm -rf runtime/log/*  
rm -rf runtime/temp/*

# Storage folder
rm -rf storage/runtime/*

# Create fresh empty directories
mkdir -p runtime/cache runtime/log runtime/temp
chown -R www:www runtime storage

./think route:clear >/dev/null 2>&1 && echo "✅ Route cache cleared" || true
./think config:reload >/dev/null 2>&1 && echo "✅ Config reloaded" || true

echo "🎉 Cache cleanup completed!"
