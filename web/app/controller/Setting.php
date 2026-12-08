<?php
declare(strict_types=1);

namespace app\controller;

use app\service\MmAuthService;
use think\facade\Filesystem;
use think\facade\Session;
use think\facade\View;
use think\response\Redirect;

/**
 * 个人设置：资料、密码、头像
 */
class Setting extends Base
{
    public function index()
    {
        if ($this->currentUser) {
            $token = (string) Session::get('mm_token', '');
            if ($token !== '') {
                try {
                    (new MmAuthService())->refreshContacts($this->currentUser, $token);
                } catch (\Throwable $e) {
                }
            }
        }
        View::assign(['activeMenu' => 'setting']);
        return View::fetch('setting/index');
    }

    /**
     * 更新基本信息
     */
    public function updateProfile(): Redirect
    {
        $user = $this->currentUser;
        $phone = mb_substr(trim((string) $this->request->post('phone', '')), 0, 20);
        $email = mb_substr(trim((string) $this->request->post('email', '')), 0, 100);

        if ($phone !== '' && !preg_match('/^\+?[0-9]{5,20}$/', $phone)) {
            return redirect((string) url('/setting'))->with('error', '手机号格式不正确，请输入 5-20 位数字，可带国家区号 +');
        }
        if ($email !== '' && !filter_var($email, FILTER_VALIDATE_EMAIL)) {
            return redirect((string) url('/setting'))->with('error', '邮箱格式不正确');
        }

        $synced = false;
        if ((int) ($user->mm_uid ?? 0) > 0) {
            $result = (new MmAuthService())->updateContacts($user, (string) Session::get('mm_token', ''), $phone, $email);
            if (!$result['ok']) {
                return redirect((string) url('/setting'))->with('error', $result['message']);
            }
            $phone = (string) ($result['phone'] ?? $phone);
            $email = (string) ($result['email'] ?? $email);
            $synced = true;
        }

        $user->save([
            'real_name' => mb_substr(trim((string) $this->request->post('real_name', '')), 0, 50),
            'phone'     => $phone,
            'email'     => $email,
            'bio'       => mb_substr(trim((string) $this->request->post('bio', '')), 0, 500),
            'signature' => mb_substr(trim((string) $this->request->post('signature', '')), 0, 255),
        ]);
        return redirect((string) url('/setting'))->with('success', $synced ? '个人信息已保存，并已同步到用户中心' : '个人信息已保存');
    }

    /**
     * 修改密码（需验证原密码）
     */
    public function updatePassword(): Redirect
    {
        return redirect((string) url('/setting'))->with('error', '登录密码由 mm.zmvip.cn 用户中心统一管理，请前往用户中心修改');
    }

    /**
     * 上传头像
     */
    public function avatar(): Redirect
    {
        $file = $this->request->file('avatar');
        if (!$file) {
            return redirect((string) url('/setting'))->with('error', '请选择要上传的头像图片');
        }
        try {
            $ext = strtolower($file->getOriginalExtension());
            if (!in_array($ext, ['jpg', 'jpeg', 'png', 'gif', 'webp'], true)) {
                return redirect((string) url('/setting'))->with('error', '仅支持 jpg/png/gif/webp 格式图片');
            }
            $path = Filesystem::disk('public')->putFile('avatar', $file);
            $this->currentUser->save(['avatar' => '/storage/' . str_replace('\\', '/', $path)]);
        } catch (\Throwable $e) {
            return redirect((string) url('/setting'))->with('error', '头像上传失败：' . $e->getMessage());
        }
        return redirect((string) url('/setting'))->with('success', '头像已更新');
    }
}
