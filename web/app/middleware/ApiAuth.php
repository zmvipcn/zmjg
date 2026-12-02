<?php
declare(strict_types=1);

namespace app\middleware;

use think\Request;
use think\Response;

/**
 * APP 接口登录校验：未登录返回 JSON 401，避免重定向到 HTML 登录页导致客户端解析失败
 */
class ApiAuth
{
    public function handle(Request $request, \Closure $next): Response
    {
        if (!$request->session('user_id')) {
            return json([
                'code'    => 401,
                'message' => '请先登录',
                'data'    => null,
            ], 401);
        }
        return $next($request);
    }
}