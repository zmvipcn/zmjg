<?php
/**
 * test-db.php - 测试数据库连接
 * 上传到 /www/wwwroot/工资管理-api-public/ 目录
 */

header('Content-Type: text/html; charset=utf-8');

$config = [
    'type'                => 'mysql',
    'hostname'            => 'localhost',
    'database'            => getenv('DB_NAME') ?: '',
    'username'            => getenv('DB_USER') ?: '',
    'password'            => getenv('DB_PASS') ?: '',
    'charset'             => 'utf8mb4',
    'prefix'              => ''
];

try {
    $db = new PDO(
        "mysql:host={$config['hostname']};dbname={$config['database']};charset={$config['charset']}",
        $config['username'],
        $config['password']
    );
    $db->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
    
    // Test query
    $stmt = $db->query("SELECT COUNT(*) as cnt FROM projects");
    $count = $stmt->fetchColumn();
    
    echo "<h1>✅ 数据库连接成功!</h1>";
    echo "<p><strong>数据库名:</strong> {$config['database']}</p>";
    echo "<p><strong>项目总数:</strong> {$count} 条记录</p>";
    echo "<hr/><pre>";
    print_r([
        'DB_TYPE'     => getenv('DB_TYPE'),
        'DB_HOST'     => getenv('DB_HOST'),  
        'DB_NAME'     => getenv('DB_NAME'),
        'APP_ENV'     => getenv('APP_ENV'),
    ]);
    
    // Test table structure
    $tables = ['users', 'projects', 'workrecords'];
    $result = [];
    foreach ($tables as $table) {
        try {
            $r = $db->query("SELECT COUNT(*) FROM `{$table}`")->fetchColumn();
            $result[$table] = "$r records";
        } catch (Exception $e) {
            $result[$table] = "ERROR: " . $e->getMessage();
        }
    }
    echo "</pre><h3>Tables status:</h3><pre>";
    print_r($result);
    echo "</pre>";
    
} catch (PDOException $e) {
    http_response_code(500);
    echo "<h1 style='color:red;'>❌ 数据库连接失败</h1>";
    echo "<pre>错误信息：" . htmlspecialchars($e->getMessage()) . "</pre>";
    echo="<br>请检查以下配置:<br>";
    echo"<ul>";
    echo"<li>DB_NAME=" . htmlspecialchars(getenv('DB_NAME')) . "</li>";
    echo"<li>DB_USER=" . htmlspecialchars(getenv('DB_USER')) . "</li>";
    echo"<li>DB_PASS="(isset($_ENV['DB_PASS']) ? '已设置' : '未设置!') . "</li>";
    echo"</ul>";
    echo "<br><small>TIP: Ensure .env file is readable by PHP process and contains correct values.</small>";
}
?>
