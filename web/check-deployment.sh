#!/bin/bash
#
# Web Deployment Health Check Script
# Purpose: Comprehensive diagnostic tool for ThinkPHP deployment issues
# Usage: ./check-deployment.sh
#

set -e

APP_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ERRORS=0
WARNINGS=0

echo "=============================================="
echo "  🚀 ThinkPHP Deployment Health Check"
echo "=============================================="
echo ""

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Helper functions
pass() { echo -e "${GREEN}✓${NC} $1"; }
fail() { echo -e "${RED}✗${NC} $1"; ((ERRORS++)); }
warn() { echo -e "${YELLOW}⚠${NC} $1"; ((WARNINGS++)); }
info() { echo "  → $1"; }

echo "📁 Checking file structure..."
for path in "$APP_ROOT/vendor" "$APP_ROOT/runtime" "$APP_ROOT/public" "$APP_ROOT/config" "$APP_ROOT/route"; do
    if [ -d "$path" ]; then
        pass "Directory exists: $(basename $path)"
    else
        fail "Missing directory: $path"
    fi
done

echo ""
echo "🔐 Checking file permissions..."
if [ -f "$APP_ROOT/.env" ]; then
    PERMS=$(stat -c %a "$APP_ROOT/.env" 2>/dev/null || stat -f %Lp "$APP_ROOT/.env")
    if [ "$PERMS" = "644" ] || [ "$PERMS" = "600" ]; then
        pass ".env permissions: $PERMS"
    else
        warn ".env permissions are $PERMS (recommended: 644 or 600)"
    fi
else
    fail ".env file not found!"
fi

if [ -w "$APP_ROOT/runtime" ]; then
    pass "runtime/ is writable"
else
    fail "runtime/ is NOT writable - logs/sessions will fail!"
fi

echo ""
echo "📝 Validating .env configuration..."
if [ -f "$APP_ROOT/.env" ]; then
    if grep -q "^DB_TYPE=" "$APP_ROOT/.env"; then
        DB_TYPE=$(grep "^DB_TYPE=" "$APP_ROOT/.env" | cut -d'=' -f2 | tr -d ' ')
        info "Database type: $DB_TYPE"
        
        if [ "$DB_TYPE" = "mysql" ]; then
            if grep -q "^DB_HOST=" "$APP_ROOT/.env" && \
               grep -q "^DB_NAME=" "$APP_ROOT/.env" && \
               grep -q "^DB_USER=" "$APP_ROOT/.env" && \
               grep -q "^DB_PASS=" "$APP_ROOT/.env"; then
                pass "MySQL credentials configured"
            else
                fail "MySQL credentials incomplete!"
            fi
        elif [ "$DB_TYPE" = "sqlite" ]; then
            if grep -q "^DB_SQLITE_PATH=" "$APP_ROOT/.env"; then
                SQLITE_PATH=$(grep "^DB_SQLITE_PATH=" "$APP_ROOT/.env" | cut -d'=' -f2-)
                if [ -f "$SQLITE_PATH" ]; then
                    pass "SQLite database found at: $(basename $SQLITE_PATH)"
                else
                    warn "SQLite database not found, will be created on first run"
                fi
            else
                fail "SQLite path not configured!"
            fi
        else
            fail "Unknown DB_TYPE: $DB_TYPE"
        fi
    else
        fail "DB_TYPE not set in .env!"
    fi
    
    DEBUG_MODE=$(grep "^APP_DEBUG=" "$APP_ROOT/.env" | cut -d'=' -f2 | tr -d ' ')
    if [ "$DEBUG_MODE" = "true" ]; then
        warn "APP_DEBUG=true (production should use false)"
    else
        pass "APP_DEBUG=false (secured for production)"
    fi
else
    fail "Cannot validate .env - file missing!"
    exit 1
fi

echo ""
echo "🛠️  Checking PHP environment..."
if command -v php &> /dev/null; then
    PHP_VERSION=$(php -v | head -n1 | sed 's/PHP //' | cut -d' ' -f1)
    info "PHP version: $PHP_VERSION"
    
    PASS_MAJOR=$(echo $PHP_VERSION | cut -d'.' -f1)
    PASS_MINOR=$(echo $PHP_VERSION | cut -d'.' -f2)
    if [ "$PASS_MAJOR" -ge 8 ] || ([ "$PASS_MAJOR" -eq 7 ] && [ "$PASS_MINOR" -ge 4 ]); then
        pass "PHP version meets requirements (≥ 7.4)"
    else
        fail "PHP version too old! Need PHP 7.4 or higher"
    fi
    
    # Check extensions
    for ext in mbstring json pdo pdo_mysql sqlite3 openssl curl; do
        if php -m | grep -q "^$ext$"; then
            pass "Extension loaded: $ext"
        else
            warn "Extension not found: $ext"
        fi
    done
else
    fail "PHP executable not found in PATH!"
fi

echo ""
echo "🗑️  Checking cache directories..."
mkdir -p "$APP_ROOT/runtime/cache" "$APP_ROOT/storage/runtime" 2>/dev/null || true

CACHE_FILES=$(find "$APP_ROOT/runtime/cache" -type f 2>/dev/null | wc -l)
info "Cached files found: $CACHE_FILES"

if [ "$CACHE_FILES" -gt 100 ]; then
    warn "Large cache detected. Clearing stale files..."
    find "$APP_ROOT/runtime/cache" -type f -name "*.cache.php" -mtime +7 -delete 2>/dev/null || true
    pass "Cache cleaned"
fi

echo ""
echo "🐛 Testing route file syntax..."
if [ -f "$APP_ROOT/route/app.php" ]; then
    PHP_SYNTAX=$(php -l "$APP_ROOT/route/app.php" 2>&1)
    if echo "$PHP_SYNTAX" | grep -q "No syntax errors"; then
        pass "route/app.php syntax OK"
    else
        fail "Syntax error in route/app.php:"
        echo "$PHP_SYNTAX"
    fi
else
    fail "route/app.php not found!"
fi

if [ -f "$APP_PUBLIC/index.php" ]; then
    pass "public/index.php exists"
else
    fail "public/index.php missing!"
fi

echo ""
echo "📡 Network connectivity test..."
# Test localhost connection
if curl -s --connect-timeout 5 http://localhost > /dev/null 2>&1; then
    pass "Localhost reachable"
else
    warn "Could not reach localhost (normal if no web server running locally)"
fi

echo ""
echo "=============================================="
echo "  Summary Report"
echo "=============================================="

if [ $ERRORS -eq 0 ]; then
    RESULT=${GREEN}"✓ PASSED${NC}"
elif [ $ERRORS -le 2 ]; then
    RESULT=${YELLOW}"⚠ PARTIAL${NC}"
else
    RESULT=${RED}"✗ FAILED${NC}"
fi

echo "Errors:   $ERRORS"
echo "Warnings: $WARNINGS"
echo ""
echo "Overall Status: $RESULT"
echo ""

if [ $ERRORS -gt 0 ]; then
    echo "❌ Please fix the errors above before deploying to production."
    echo "📞 Common solutions:"
    echo "   • Missing .env? Run: cp .env.example .env && vi .env"
    echo "   • Permission errors? Run: chown -R www:www runtime/"
    echo "   • Cache issues? Run: rm -rf runtime/cache/* || ./clear-cache.sh"
    exit 1
elif [ $WARNINGS -gt 0 ]; then
    echo "⚠️  Deployment ready but review warnings for optimization."
    exit 0
else
    echo "✅ Deployment is healthy and ready for production!"
    echo ""
    echo "📍 Next steps:"
    echo "   1. Upload all files to your web server via SFTP/SCP"
    echo "   2. Edit .env with production database credentials"
    echo "   3. Test connection: browser access /test-database.php"
    echo "   4. Verify API: curl https://your-domain.com/api/auth/login -d 'account=1000&password=zmvip230827'"
    echo "   5. Delete test files after verification"
    exit 0
fi
