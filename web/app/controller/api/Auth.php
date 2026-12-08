<?php
declare(strict_types=1);

namespace app\controller\api;

use app\service\MmAuthService;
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

        $result = (new MmAuthService())->login($account, $password, (string) $this->request->ip());
        if (!$result['ok']) {
            return $this->error($result['message']);
        }

        $user = $result['user'];
        Session::regenerate();
        Session::set('user_id', $user->id);
        Session::set('mm_uid', (int) $user->mm_uid);
        Session::set('mm_token', $result['token']);
        Session::set('mm_expires_at', $result['expires_at']);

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
        $token = (string) Session::get('mm_token', '');
        if ((int) ($user->mm_uid ?? 0) > 0 && $token !== '') {
            try {
                (new MmAuthService())->refreshContacts($user, $token);
            } catch (\Throwable $e) {
            }
        }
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
        $phone = mb_substr(trim((string) $this->request->post('phone', '')), 0, 20);
        $email = mb_substr(trim((string) $this->request->post('email', '')), 0, 100);
        if ($phone !== '' && !preg_match('/^\+?[0-9]{5,20}$/', $phone)) {
            return $this->error('手机号格式不正确，请输入 5-20 位数字，可带国家区号 +');
        }
        if ($email !== '' && !filter_var($email, FILTER_VALIDATE_EMAIL)) {
            return $this->error('邮箱格式不正确');
        }
        $bio = mb_substr(trim((string) $this->request->post('bio', '')), 0, 500);
        $signature = mb_substr(trim((string) $this->request->post('signature', '')), 0, 255);

        if ((int) ($user->mm_uid ?? 0) > 0) {
            $result = (new MmAuthService())->updateContacts(
                $user,
                (string) Session::get('mm_token', ''),
                $phone,
                $email
            );
            if (!$result['ok']) {
                return $this->error($result['message']);
            }
            $phone = (string) ($result['phone'] ?? $phone);
            $email = (string) ($result['email'] ?? $email);
        }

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
        return $this->error('登录密码由 mm.zmvip.cn 用户中心统一管理，请前往用户中心修改');
    }
}
