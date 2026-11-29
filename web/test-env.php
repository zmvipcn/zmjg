<?php
// Quick .env configuration tester and API health check

echo "<h2>=== Environment Configuration ===</h2>";

$envPath = __DIR__ . '/.env';
if (!file_exists($envPath)) {
    die('<span style="color:red;">❌ .env file not found!</span>');
}

$envContent = file_get_contents($envPath);
preg_match_all('/^([A-Z_]+)\s*=\s*(.+)$/', $envContent, $matches, PREG_SET_ORDER | PREG_MULTILINE);

$config = [];
foreach ($matches as $match) {
    list(, $key, $value) = $match;
    // Remove inline comments (everything after #)
    $value = preg_replace('/\s*#.*/', '', $value);
    $config[trim($key)] = trim($value);
}

<table border="1" cellpadding="8" cellspacing="0" style="border-collapse: collapse; width: 600px;">
<tr style="background: #f5f5f5;"><th>Key</th><th>Value</th></tr>
';

foreach ($config as $key => $value) {
    if (in_array($key, ['APP_DEBUG', 'DB_TYPE', 'DB_HOST', 'DB_NAME'])) {
        echo "<tr><td><strong>$key</strong></td><td>" . htmlspecialchars($value) . "</td></tr>\n";
    }
}
echo '</table>';

echo "<br><h3>Database Test</h3>";

if (isset($config['DB_TYPE']) && in_array($config['DB_TYPE'], ['mysql', 'sqlite'])) {
    try {
        if ($config['DB_TYPE'] == 'mysql') {
            $dsn = "mysql:host={$config['DB_HOST']};dbname={$config['DB_NAME']};charset={$config['DB_CHARSET'] ?? 'utf8mb4'}";
            $pdo = new PDO($dsn, $config['DB_USER'], $config['DB_PASS']);
            $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
            
            echo "<p style='color:green;'>✅ MySQL connection successful!</p>";
            
            $stmt = $pdo->query("SHOW TABLES");
            $tables = $stmt->fetchAll(PDO::FETCH_COLUMN);
            echo "<p>Tables found: <strong>" . count($tables) . "</strong></p>";
            foreach ($tables as $table) {
                echo "<div>• $table</div>";
            }
            
        } elseif ($config['DB_TYPE'] == 'sqlite') {
            if (empty($config['DB_SQLITE_PATH'])) {
                echo "<p style='color:red;'>❌ SQLite path not set!</p>";
            } else {
                $pdo = new PDO("sqlite:" . realpath($config['DB_SQLITE_PATH']));
                echo "<p style='color:green;'>✅ SQLite database loaded!</p>";
            }
        }
        
    } catch (PDOException $e) {
        echo "<p style='color:red;'>❌ Database error: " . htmlspecialchars($e->getMessage()) . "</p>";
        echo "<details><summary>Details</summary><pre>" . htmlspecialchars($e->getMessage()) . "</pre></details>";
    }
} else {
    echo "<p style='color:red;'>❌ DB_TYPE not configured or invalid</p>";
}
?>
