<?php
declare(strict_types=1);

namespace app\service;

use app\model\User;
use think\facade\Cache;
use Throwable;

class MmAuthService
{
    private MmOpenApiService $api;

    public function __construct(?MmOpenApiService $api = null)
    {
        $this->api = $api ?? new MmOpenApiService();
    }

    public function login(string $account, string $password, string $ip = ''): array
    {
        $account = trim($account);
        if ($account === '' || $password === '') {
            return ['ok' => false, 'message' => '请输入用户中心账号和密码'];
        }
        if (!$this->api->isConfigured()) {
            return ['ok' => false, 'message' => '用户中心接口未配置，请联系管理员'];
        }

        try {
            $result = $this->api->login($account, $password);
        } catch (Throwable $e) {
            return ['ok' => false, 'message' => '用户中心接口异常，请稍后重试'];
        }
        if (($result['ok'] ?? false) !== true) {
            $message = trim((string) ($result['message'] ?? ''));
            return ['ok' => false, 'message' => $message !== '' ? $message : '账号或密码错误'];
        }

        $data = is_array($result['data'] ?? null) ? $result['data'] : [];
        $token = trim((string) ($data['token'] ?? ''));
        $mmUser = is_array($data['user'] ?? null) ? $data['user'] : [];
        $uid = (int) ($mmUser['uid'] ?? 0);
        if ($token === '' || $uid <= 0) {
            return ['ok' => false, 'message' => '用户中心登录返回数据不完整'];
        }

        try {
            $full = $this->api->me($token);
            if (is_array($full) && (int) ($full['uid'] ?? 0) === $uid) {
                $mmUser = $full;
            } else {
                $fallback = $this->api->user($uid);
                if (is_array($fallback)) {
                    $mmUser = $fallback;
                }
            }
        } catch (Throwable $e) {
        }
        if (array_key_exists('status', $mmUser) && (int) $mmUser['status'] !== 1) {
            return ['ok' => false, 'message' => '用户中心账号已被停用'];
        }

        $user = User::where('mm_uid', $uid)->find();
        if (!$user) {
            $user = $this->createUser($uid, $mmUser);
            if (!$user) {
                return ['ok' => false, 'message' => '同步本站用户失败，请稍后重试'];
            }
        }
        if ((int) $user->status !== 1) {
            return ['ok' => false, 'message' => '本站账号已被停用，请联系管理员'];
        }

        try {
            $this->syncUser($user, $mmUser);
            $user->save([
                'last_login_time' => date('Y-m-d H:i:s'),
                'last_login_ip'   => $ip,
            ]);
        } catch (Throwable $e) {
            return ['ok' => false, 'message' => '保存登录信息失败，请稍后重试'];
        }

        return [
            'ok'         => true,
            'message'    => 'ok',
            'user'       => $user,
            'token'      => $token,
            'expires_at' => (string) ($data['expires_at'] ?? ''),
        ];
    }

    /**
     * 从用户中心刷新当前用户的手机号与邮箱
     */
    public function refreshContacts(User $user, string $token, bool $force = false): array
    {
        if ((int) ($user->mm_uid ?? 0) <= 0) {
            return ['ok' => false, 'message' => '本站账号未绑定用户中心', 'phone' => (string) $user->phone, 'email' => (string) $user->email];
        }
        if ($token === '') {
            return ['ok' => false, 'message' => '用户中心登录已失效，请重新登录', 'phone' => (string) $user->phone, 'email' => (string) $user->email];
        }

        $cacheKey = 'mm_contacts_' . (int) $user->id;
        if (!$force && Cache::get($cacheKey) === true) {
            return ['ok' => true, 'message' => 'ok', 'phone' => (string) $user->phone, 'email' => (string) $user->email, 'cached' => true];
        }

        try {
            $result = $this->api->contacts($token);
        } catch (Throwable $e) {
            return ['ok' => false, 'message' => '读取用户中心联系方式失败', 'phone' => (string) $user->phone, 'email' => (string) $user->email];
        }
        if (($result['ok'] ?? false) !== true) {
            return ['ok' => false, 'message' => $this->contactErrorMessage($result), 'phone' => (string) $user->phone, 'email' => (string) $user->email];
        }

        $phone = mb_substr(trim((string) ($result['data']['phone'] ?? '')), 0, 30);
        $email = mb_substr(trim((string) ($result['data']['email'] ?? '')), 0, 100);
        if ((string) $user->phone !== $phone || (string) $user->email !== $email) {
            $user->save([
                'phone'       => $phone,
                'email'       => $email,
                'update_time' => date('Y-m-d H:i:s'),
            ]);
        }
        Cache::set($cacheKey, true, 60);

        return ['ok' => true, 'message' => 'ok', 'phone' => $phone, 'email' => $email];
    }

    /**
     * 保存手机号与邮箱到用户中心，并同步本站记录
     */
    public function updateContacts(User $user, string $token, string $phone, string $email): array
    {
        if ((int) ($user->mm_uid ?? 0) <= 0) {
            return ['ok' => false, 'message' => '本站账号未绑定用户中心'];
        }
        if ($token === '') {
            return ['ok' => false, 'message' => '用户中心登录已失效，请重新登录后再保存'];
        }

        try {
            $result = $this->api->updateContacts($token, $phone, $email);
        } catch (Throwable $e) {
            return ['ok' => false, 'message' => '用户中心接口异常，请稍后重试'];
        }
        if (($result['ok'] ?? false) !== true) {
            return ['ok' => false, 'message' => $this->contactErrorMessage($result)];
        }

        $phone = mb_substr(trim((string) ($result['data']['phone'] ?? $phone)), 0, 30);
        $email = mb_substr(trim((string) ($result['data']['email'] ?? $email)), 0, 100);
        $user->save([
            'phone'       => $phone,
            'email'       => $email,
            'update_time' => date('Y-m-d H:i:s'),
        ]);
        Cache::set('mm_contacts_' . (int) $user->id, true, 60);

        return ['ok' => true, 'message' => 'ok', 'phone' => $phone, 'email' => $email];
    }

    public function verifyPassword(string $account, string $password, int $expectedUid = 0): bool
    {
        if (trim($account) === '' || $password === '') {
            return false;
        }
        try {
            $result = $this->api->login(trim($account), $password);
        } catch (Throwable $e) {
            return false;
        }
        if (($result['ok'] ?? false) !== true) {
            return false;
        }

        $mmUser = is_array($result['data']['user'] ?? null) ? $result['data']['user'] : [];
        $uid = (int) ($mmUser['uid'] ?? 0);
        if ($uid <= 0) {
            return false;
        }
        return $expectedUid <= 0 || $uid === $expectedUid;
    }

    private function createUser(int $uid, array $mmUser): ?User
    {
        for ($i = 0; $i < 3; $i++) {
            $id = User::nextId();
            try {
                return User::create([
                    'id'          => $id,
                    'mm_uid'      => $uid,
                    'real_name'   => $this->displayName($mmUser),
                    'role'        => $this->mapRole($mmUser),
                    'password'    => password_hash(bin2hex(random_bytes(16)), PASSWORD_DEFAULT),
                    'phone'       => mb_substr(trim((string) ($mmUser['phone'] ?? '')), 0, 30),
                    'email'       => mb_substr(trim((string) ($mmUser['email'] ?? '')), 0, 100),
                    'avatar'      => trim((string) ($mmUser['avatar'] ?? '')),
                    'bio'         => mb_substr(trim((string) ($mmUser['bio'] ?? '')), 0, 500),
                    'signature'   => mb_substr(trim((string) ($mmUser['signature'] ?? '')), 0, 255),
                    'status'      => 1,
                    'create_time' => date('Y-m-d H:i:s'),
                    'update_time' => date('Y-m-d H:i:s'),
                ]);
            } catch (Throwable $e) {
                $existing = User::where('mm_uid', $uid)->find();
                if ($existing) {
                    return $existing;
                }
            }
        }
        return User::where('mm_uid', $uid)->find();
    }

    private function syncUser(User $user, array $mmUser): void
    {
        $data = [
            'real_name'   => $this->displayName($mmUser),
            'role'        => $this->mapRole($mmUser, (string) $user->role),
            'update_time' => date('Y-m-d H:i:s'),
        ];

        $avatar = trim((string) ($mmUser['avatar'] ?? ''));
        if ($avatar !== '') {
            $data['avatar'] = $avatar;
        }

        foreach (['phone' => 30, 'email' => 100] as $field => $maxLength) {
            if (!array_key_exists($field, $mmUser)) {
                continue;
            }
            $value = mb_substr(trim((string) $mmUser[$field]), 0, $maxLength);
            if ((string) $user->{$field} !== $value) {
                $data[$field] = $value;
            }
        }

        foreach (['bio' => 500, 'signature' => 255] as $field => $maxLength) {
            if ((string) $user->{$field} !== '') {
                continue;
            }
            $value = mb_substr(trim((string) ($mmUser[$field] ?? '')), 0, $maxLength);
            if ($value !== '') {
                $data[$field] = $value;
            }
        }

        $user->save($data);
    }

    private function contactErrorMessage(array $result): string
    {
        if ((int) ($result['http_code'] ?? 0) === 401) {
            return '用户中心登录已失效，请重新登录后再保存';
        }
        $message = trim((string) ($result['message'] ?? ''));
        return $message !== '' ? $message : '用户中心同步失败，请稍后重试';
    }

    private function displayName(array $mmUser): string
    {
        $name = trim((string) ($mmUser['nickname'] ?? ''));
        if ($name === '') {
            $name = trim((string) ($mmUser['username'] ?? ''));
        }
        if ($name === '') {
            $name = '用户 ' . (int) ($mmUser['uid'] ?? 0);
        }
        return mb_substr($name, 0, 50);
    }

    private function mapRole(array $mmUser, string $fallback = User::ROLE_USER): string
    {
        return match ((string) ($mmUser['role'] ?? '')) {
            'super_admin' => User::ROLE_SUPER,
            'admin'       => User::ROLE_ADMIN,
            'user'        => User::ROLE_USER,
            default       => $fallback,
        };
    }
}
