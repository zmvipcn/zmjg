<?php
declare(strict_types=1);

namespace app\controller\admin;

use app\controller\Base;
use app\model\Project;
use app\model\SystemConfig;
use app\model\User as UserModel;
use app\model\WorkRecord;
use app\service\MmAuthService;
use app\service\MmOpenApiService;
use think\facade\Cache;
use think\facade\Db;
use think\facade\View;
use think\response\Redirect;

/**
 * 用户管理（仅管理员；权限设置仅超级管理员）
 */
class User extends Base
{
    public function index()
    {
        $users = UserModel::order('id', 'asc')->paginate(20);

        $mmConfig = SystemConfig::groupValues('mm');
        $mmApiUrl = trim((string) ($mmConfig['api_url'] ?? MmOpenApiService::DEFAULT_BASE_URL));
        $mmApiKey = trim((string) ($mmConfig['api_key'] ?? ''));
        $mmApiOrigin = trim((string) ($mmConfig['api_origin'] ?? MmOpenApiService::DEFAULT_ORIGIN));
        $mmMessage = '';
        $mmProfiles = [];
        $service = new MmOpenApiService($mmApiUrl, $mmApiKey, $mmApiOrigin);

        if (!$service->isConfigured()) {
            $mmMessage = '尚未配置用户中心接口地址或 API 密钥';
        } else {
            $cachePrefix = 'mm_user_' . md5($mmApiUrl . '|' . $mmApiKey . '|' . $mmApiOrigin) . '_';
            if ((string) $this->request->param('refresh', '') === '1') {
                foreach ($users as $u) {
                    $mmUid = (int) ($u->mm_uid ?? 0);
                    if ($mmUid > 0) {
                        Cache::delete($cachePrefix . $mmUid);
                    }
                }
            }

            $probe = $service->test();
            if (!$probe['ok']) {
                $mmMessage = $probe['message'];
            } else {
                foreach ($users as $u) {
                    $mmUid = (int) ($u->mm_uid ?? 0);
                    if ($mmUid <= 0) {
                        continue;
                    }
                    $cacheKey = $cachePrefix . $mmUid;
                    $profile = Cache::get($cacheKey);
                    if (!is_array($profile)) {
                        $profile = $service->user($mmUid);
                        if (is_array($profile)) {
                            Cache::set($cacheKey, $profile, 120);
                        }
                    }
                    if (is_array($profile)) {
                        $mmProfiles[(int) $u->id] = $profile;
                    }
                }
            }
        }

        View::assign([
            'activeMenu' => 'admin_user',
            'users'      => $users,
            'mmProfiles' => $mmProfiles,
            'mmApiUrl'    => $mmApiUrl,
            'mmApiKey'    => $mmApiKey,
            'mmApiOrigin' => $mmApiOrigin,
            'mmMessage'   => $mmMessage,
        ]);
        return View::fetch('admin/user/index');
    }

    /**
     * 创建用户（需验证管理员密码）
     */
    public function create(): Redirect
    {
        return $this->back('请在 mm.zmvip.cn 用户中心创建账号，用户首次登录后会自动同步到本站');
    }

    /**
     * 删除用户（需验证管理员密码；用户全部数据一并删除，ID释放可复用）
     */
    public function delete($id): Redirect
    {
        $verify = $this->verifyAdminPassword();
        if ($verify !== true) {
            return $verify;
        }

        $targetId = (int) $id;
        if ($targetId === 1000) {
            return $this->back('超级管理员（ID 1000）不可删除');
        }
        if ($targetId === (int) $this->currentUser->id) {
            return $this->back('不能删除当前登录账号');
        }

        $target = UserModel::find($targetId);
        if (!$target) {
            return $this->back('用户不存在');
        }

        Db::transaction(function () use ($targetId) {
            $projectIds = Project::where('user_id', $targetId)->column('id');
            if ($projectIds) {
                WorkRecord::whereIn('project_id', $projectIds)->delete();
                Project::where('user_id', $targetId)->delete();
            }
            UserModel::destroy($targetId);
        });

        return $this->back("用户 {$targetId} 及其全部项目、工天数据已删除，ID 已释放可复用", 'success');
    }

    /**
     * 设置用户角色/权限（仅超级管理员）
     */
    public function setRole($id): Redirect
    {
        if (!$this->currentUser->isSuper()) {
            return $this->back('只有超级管理员可以设置用户权限');
        }
        $target = UserModel::find((int) $id);
        if (!$target) {
            return $this->back('用户不存在');
        }
        if ((int) $target->id === 1000) {
            return $this->back('超级管理员（ID 1000）的角色不可修改');
        }

        $role = (string) $this->request->post('role', UserModel::ROLE_USER);
        if (!in_array($role, [UserModel::ROLE_ADMIN, UserModel::ROLE_USER], true)) {
            return $this->back('角色不合法');
        }
        $target->save(['role' => $role, 'update_time' => date('Y-m-d H:i:s')]);
        return $this->back('用户权限已更新', 'success');
    }

    /**
     * 保存用户中心接口配置
     */
    public function saveMm(): Redirect
    {
        $url = rtrim(trim((string) $this->request->post('mm_api_url', '')), '/');
        $key = trim((string) $this->request->post('mm_api_key', ''));
        $origin = rtrim(trim((string) $this->request->post('mm_api_origin', '')), '/');

        if ($url === '' || !filter_var($url, FILTER_VALIDATE_URL) || !preg_match('#^https?://#i', $url)) {
            return $this->back('用户中心接口地址格式不正确');
        }
        if ($origin === '' || !filter_var($origin, FILTER_VALIDATE_URL) || !preg_match('#^https?://#i', $origin)) {
            return $this->back('安全域名 Origin 格式不正确，例如 https://zmjg.zmvip.cn');
        }

        $this->saveMmConfig('api_url', $url, '用户中心接口地址');
        $this->saveMmConfig('api_origin', $origin, '用户中心安全域名 Origin');
        if ($key !== '') {
            $this->saveMmConfig('api_key', $key, '用户中心 API 密钥');
        }

        return $this->back('用户中心接口配置已保存', 'success');
    }

    /**
     * 测试用户中心接口连通性（AJAX）
     */
    public function testMm()
    {
        $config = SystemConfig::groupValues('mm');
        $url = rtrim(trim((string) $this->request->post('mm_api_url', $config['api_url'] ?? MmOpenApiService::DEFAULT_BASE_URL)), '/');
        $key = trim((string) $this->request->post('mm_api_key', ''));
        $origin = rtrim(trim((string) $this->request->post('mm_api_origin', $config['api_origin'] ?? MmOpenApiService::DEFAULT_ORIGIN)), '/');
        if ($key === '') {
            $key = trim((string) ($config['api_key'] ?? ''));
        }

        if ($url === '' || !filter_var($url, FILTER_VALIDATE_URL) || !preg_match('#^https?://#i', $url)) {
            return json(['code' => 1, 'message' => '用户中心接口地址格式不正确']);
        }
        if ($origin === '' || !filter_var($origin, FILTER_VALIDATE_URL) || !preg_match('#^https?://#i', $origin)) {
            return json(['code' => 1, 'message' => '安全域名 Origin 格式不正确']);
        }

        $service = new MmOpenApiService($url, $key, $origin);
        $result = $service->test();

        return json([
            'code'    => $result['ok'] ? 0 : 1,
            'message' => $result['message'],
        ]);
    }

    private function saveMmConfig(string $name, string $value, string $title): void
    {
        $row = SystemConfig::where(['group' => 'mm', 'name' => $name])->find();
        $now = date('Y-m-d H:i:s');
        if ($row) {
            $row->save(['value' => $value, 'update_time' => $now]);
            return;
        }
        SystemConfig::create([
            'group'       => 'mm',
            'name'        => $name,
            'title'       => $title,
            'value'       => $value,
            'type'        => 'text',
            'create_time' => $now,
            'update_time' => $now,
        ]);
    }

    /**
     * 校验提交的管理员密码
     * @return true|Redirect
     */
    private function verifyAdminPassword()
    {
        $adminPassword = (string) $this->request->post('admin_password', '');
        if ($adminPassword === '') {
            return $this->back('请输入管理员密码以确认操作');
        }

        $mmUid = (int) ($this->currentUser->mm_uid ?? 0);
        if ($mmUid > 0) {
            if (!(new MmAuthService())->verifyPassword((string) $mmUid, $adminPassword, $mmUid)) {
                return $this->back('用户中心密码验证失败，操作已取消');
            }
            return true;
        }

        if (!password_verify($adminPassword, (string) $this->currentUser->password)) {
            return $this->back('管理员密码验证失败，操作已取消');
        }
        return true;
    }

    private function back(string $message, string $type = 'error'): Redirect
    {
        return redirect((string) url('/admin/user'))->with($type, $message);
    }
}
