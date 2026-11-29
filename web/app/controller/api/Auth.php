<?php
declare(strict_types=1);

namespace app\controller\api;

use think\Response;
use think\facades\Session;

/**
 * APP 登录/认证接口
 */
class Auth extends BaseController
{
    /**
     * 登录
     * POST /api/auth/login
     */
    public function login(): Response
    {
        $account = trim((string) $this->request->post('account', ''));
        $password = (string) $this->request->post('password', '');

        if ($account === '' || $password === '') {
            return $this->error('请输入用户 ID 和密码');
        }

        if (!ctype_digit($account)) {
            return $this->error('用户 ID 应为数字');
        }

        $user = \app\model\User::find((int) $account);
        if (!$user || !password_verify($password, (string) $user->password)) {
            return $this->error('用户 ID 或密码错误');
        }
        if ($user->status != 1) {
            return $this->error('账号已被停用');
        }

        // 登录成功，写入 session
        Session::set('user_id', $user->id);
        
        // 更新登录信息
        $user->last_login_time = date('Y-m-d H:i:s');
        $user->last_login_ip = $this->request->ip();
        $user->save();

        // 返回用户信息给客户端保存本地 token
        return $this->success([
            'user' => [
                'id'          => $user->id,
                'real_name'   => $user->real_name,
                'role'        => $user->role,
                'avatar'      => $user->avatar ?: null,
                'phone'       => $user->phone ?: '',
                'email'       => $user->email ?: '',
                'signature'   => $user->signature ?: '',
            ],
            'token' => Session::getId(),
        ]);
    }

    /**
     * 退出登录
     * GET /api/auth/logout
     */
    public function logout(): Response
    {
        Session::clear();
        return $this->success(null, '已退出登录');
    }

    /**
     * 检查会话状态（可选）
     * GET /api/auth/check
     * 不需要参数，仅返回当前用户基本信息
     */
    public function checkSession(): Response
    {
        $userId = Session::get('user_id');
        
        if (!$userId) {
            return $this->error('未登录', 401);
        }

        $user = \app\model\User::find($userId);
        if (!$user || $user->status != 1) {
            Session::clear();
            return $this->error('会话已失效', 401);
        }

        return $this->success([
            'logged_in' => true,
            'user_id'   => $user->id,
            'role'      => $user->role,
        ]);
    }

    /**
     * 获取当前登录用户信息
     * GET /api/auth/me
     * 需要登录态，供客户端校验 token 是否有效
     */
    public function me(): Response
    {
        $this->requireLogin();
        $user = $this->currentUser;
        return $this->success([
            'id'            => $user->id,
            'real_name'     => $user->real_name,
            'role'          => $user->role,
            'avatar'        => $user->avatar ?: null,
            'phone'         => $user->phone ?: '',
            'email'         => $user->email ?: '',
            'bio'           => $user->bio ?: '',
            'signature'     => $user->signature ?: '',
            'last_login_ip' => $user->last_login_ip ?: '',
        ]);
    }
}
