<?php
declare(strict_types=1);

namespace app\controller\api;

use think\Response;
use think\facade\Session;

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

    /**
     * 更新个人资料
     * POST /api/auth/profile
     */
    public function updateProfile(): Response
    {
        $this->requireLogin();
        $user = $this->currentUser;

        $realName = mb_substr(trim((string) $this->request->post('real_name', '')), 0, 50);
        if ($realName === '') {
            return $this->error('姓名不能为空');
        }
        $phone = mb_substr(trim((string) $this->request->post('phone', '')), 0, 30);
        $email = mb_substr(trim((string) $this->request->post('email', '')), 0, 100);
        if ($email !== '' && !filter_var($email, FILTER_VALIDATE_EMAIL)) {
            return $this->error('邮箱格式不正确');
        }
        $bio = mb_substr(trim((string) $this->request->post('bio', '')), 0, 500);
        $signature = mb_substr(trim((string) $this->request->post('signature', '')), 0, 255);

        $user->save([
            'real_name' => $realName,
            'phone'     => $phone,
            'email'     => $email,
            'bio'       => $bio,
            'signature' => $signature,
        ]);

        return $this->success([
            'real_name' => $user->real_name,
            'phone'     => $user->phone ?: '',
            'email'     => $user->email ?: '',
            'bio'       => $user->bio ?: '',
            'signature' => $user->signature ?: '',
        ], '个人信息已保存');
    }

    /**
     * 修改登录密码
     * POST /api/auth/password
     */
    public function updatePassword(): Response
    {
        $this->requireLogin();
        $old = (string) $this->request->post('old_password', '');
        $new = (string) $this->request->post('new_password', '');
        $confirm = (string) $this->request->post('confirm_password', '');

        if ($old === '' || $new === '' || $confirm === '') {
            return $this->error('请完整填写密码信息');
        }
        if (!password_verify($old, (string) $this->currentUser->password)) {
            return $this->error('原密码不正确');
        }
        if (strlen($new) < 6) {
            return $this->error('新密码长度不能少于6位');
        }
        if ($new !== $confirm) {
            return $this->error('两次输入的新密码不一致');
        }

        $this->currentUser->save(['password' => password_hash($new, PASSWORD_DEFAULT)]);

        return $this->success(null, '密码修改成功，下次登录请使用新密码');
    }
}
