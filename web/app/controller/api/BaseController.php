<?php
declare(strict_types=1);

namespace app\controller\api;

use think\Request;
use think\Response;
use app\model\User;
use app\model\Project;
use app\model\WorkRecord;
use think\facades\Session;

/**
 * APP 通用基类：所有 API 方法返回 JSON
 */
class BaseController
{
    protected Request $request;
    protected ?User $currentUser = null;

    public function __construct()
    {
        $this->request = app('request');
        $userId = (int) $this->request->session('user_id');
        if ($userId > 0) {
            $this->currentUser = User::find($userId);
        }
    }

    /**
     * 返回成功响应
     */
    protected function success(mixed $data = null, string $message = 'success'): Response
    {
        return json([
            'code'    => 0,
            'message' => $message,
            'data'    => $data,
        ]);
    }

    /**
     * 返回错误响应
     */
    protected function error(string $message = 'error', int $code = 1000): Response
    {
        return json([
            'code'    => $code,
            'message' => $message,
            'data'    => null,
        ]);
    }

    /**
     * 验证是否已登录，未登录返回特定错误
     */
    protected function requireLogin(): bool
    {
        if (!$this->currentUser) {
            throw new \Exception('请先登录', 401);
        }
        return true;
    }

    /**
     * 记录操作时间用于后续同步
     */
    protected function recordLastAction(): void
    {
        if ($this->currentUser) {
            $this->currentUser->last_action_time = date('Y-m-d H:i:s');
            $this->currentUser->save();
        }
    }
}
