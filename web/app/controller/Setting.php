<?php
declare(strict_types=1);

namespace app\controller;

use think\facade\Filesystem;
use think\facade\View;
use think\response\Redirect;

/**
 * 个人设置：资料、密码、头像
 */
class Setting extends Base
{
    public function index()
    {
        View::assign(['activeMenu' => 'setting']);
        return View::fetch('setting/index');
    }

    /**
     * 更新基本信息
     */
    public function updateProfile(): Redirect
    {
        $user = $this->currentUser;
        $user->save([
            'real_name' => mb_substr(trim((string) $this->request->post('real_name', '')), 0, 50),
            'phone'     => mb_substr(trim((string) $this->request->post('phone', '')), 0, 30),
            'email'     => mb_substr(trim((string) $this->request->post('email', '')), 0, 100),
            'bio'       => mb_substr(trim((string) $this->request->post('bio', '')), 0, 500),
            'signature' => mb_substr(trim((string) $this->request->post('signature', '')), 0, 255),
        ]);
        return redirect((string) url('/setting'))->with('success', '个人信息已保存');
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
