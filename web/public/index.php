<?php
// +----------------------------------------------------------------------
// | ThinkPHP [ WE CAN DO IT JUST THINK ]
// +----------------------------------------------------------------------
// | Copyright (c) 2006-2019 http://thinkphp.cn All rights reserved.
// +----------------------------------------------------------------------
// | Licensed ( http://www.apache.org/licenses/LICENSE-2.0 )
// +----------------------------------------------------------------------

use think\App;

// 检查是否是访问根路径（非 API 请求）
$requestUri = $_SERVER['REQUEST_URI'] ?? '/';
if ($requestUri === '/' || $requestUri === '/index.php') {
    // 显示欢迎页面而不是应用首页
    if (file_exists(__DIR__ . '/welcome.php')) {
        include __DIR__ . '/welcome.php';
        exit;
    }
}

require __DIR__ . '/../vendor/autoload.php';

// 执行 HTTP 应用并响应
$http = (new App())->http;

$response = $http->run();

$response->send();

$http->end($response);
