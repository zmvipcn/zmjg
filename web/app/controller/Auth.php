<?php
declare(strict_types=1);

namespace app\controller;

use app\service\MmAuthService;
use think\facade\Session;
use think\facade\View;
use think\response\Redirect;

/**
 * 登录 / 退出
 */
class Auth extends Base
{
    /**
     * 登录页面（已登录则直接进入前台）
     */
    public function login()
    {
        if ($this->currentUser) {
            return redirect((string) url('/'));
        }
        return View::fetch('auth/login');
    }

    /**
     * 登录提交
     */
    public function doLogin(): Redirect
    {
        $account = trim((string) $this->request->post('account', ''));
        $password = (string) $this->request->post('password', '');

        $result = (new MmAuthService())->login($account, $password, (string) $this->request->ip());
        if (!$result['ok']) {
            return redirect((string) url('/login'))->with('error', $result['message']);
        }

        $user = $result['user'];
        Session::regenerate();
        Session::set('user_id', $user->id);
        Session::set('mm_uid', (int) $user->mm_uid);
        Session::set('mm_token', $result['token']);
        Session::set('mm_expires_at', $result['expires_at']);

        return redirect((string) url('/'));
    }

    /**
     * 退出登录
     */
    public function logout(): Redirect
    {
        Session::clear();
        return redirect((string) url('/login'));
    }
}
