<?php
declare(strict_types=1);

namespace app\service;

use app\model\SystemConfig;

/**
 * mm.zmvip.cn 用户中心 Open API 客户端
 */
class MmOpenApiService
{
    public const DEFAULT_BASE_URL = 'https://mm.zmvip.cn/api/open';
    public const DEFAULT_ORIGIN = 'https://zmjg.zmvip.cn';
    public const DEFAULT_TEST_UID = 1001;

    private string $baseUrl;
    private string $apiKey;
    private string $origin;

    public function __construct(?string $baseUrl = null, ?string $apiKey = null, ?string $origin = null)
    {
        $config = [];
        try {
            $config = SystemConfig::groupValues('mm');
        } catch (\Throwable $e) {
            $config = [];
        }

        $this->baseUrl = rtrim(trim($baseUrl ?? (string) ($config['api_url'] ?? self::DEFAULT_BASE_URL)), '/');
        $this->apiKey = trim($apiKey ?? (string) ($config['api_key'] ?? ''));
        $origin = rtrim(trim($origin ?? (string) ($config['api_origin'] ?? self::DEFAULT_ORIGIN)), '/');
        $this->origin = preg_match('#^https?://#i', $origin) === 1 ? $origin : self::DEFAULT_ORIGIN;
    }

    public function baseUrl(): string
    {
        return $this->baseUrl;
    }

    public function isConfigured(): bool
    {
        return $this->baseUrl !== '' && $this->apiKey !== '';
    }

    /**
     * 读取用户中心用户资料
     */
    public function user(int $uid): ?array
    {
        $result = $this->request('GET', '/users/' . $uid);
        if (!$result['ok'] || !is_array($result['data'])) {
            return null;
        }
        return $this->normalizeUser($result['data'], $uid);
    }

    /**
     * 读取当前登录用户在用户中心的完整资料（含手机号、邮箱）
     */
    public function me(string $token): ?array
    {
        if ($token === '') {
            return null;
        }
        $result = $this->request('GET', '/me', null, $token);
        if (!$result['ok'] || !is_array($result['data'])) {
            return null;
        }
        $uid = (int) ($result['data']['uid'] ?? 0);
        return $this->normalizeUser($result['data'], $uid);
    }

    /**
     * 读取当前登录用户在用户中心的手机号与邮箱
     */
    public function contacts(string $token): array
    {
        if ($token === '') {
            return ['ok' => false, 'http_code' => 0, 'message' => '缺少用户中心登录令牌，请重新登录', 'data' => null];
        }
        $result = $this->request('GET', '/me/contacts', null, $token);
        if ($result['ok'] && is_array($result['data'])) {
            $result['data'] = [
                'phone' => trim((string) ($result['data']['phone'] ?? '')),
                'email' => trim((string) ($result['data']['email'] ?? '')),
            ];
        }
        return $result;
    }

    /**
     * 更新当前登录用户在用户中心的手机号与邮箱
     */
    public function updateContacts(string $token, string $phone, string $email): array
    {
        if ($token === '') {
            return ['ok' => false, 'http_code' => 0, 'message' => '缺少用户中心登录令牌，请重新登录', 'data' => null];
        }
        $result = $this->request('PUT', '/me/contacts', [
            'phone' => $phone,
            'email' => $email,
        ], $token);
        if ($result['ok'] && is_array($result['data'])) {
            $result['data'] = [
                'phone' => trim((string) ($result['data']['phone'] ?? $phone)),
                'email' => trim((string) ($result['data']['email'] ?? $email)),
            ];
        }
        return $result;
    }

    /**
     * 提交反馈到用户中心（按接口文档仅需 API 密钥）
     */
    public function feedback(string $content, string $contact = '', string $type = 'other', string $sourceName = '逐梦记工天'): array
    {
        $type = in_array($type, ['bug', 'feature', 'other'], true) ? $type : 'other';
        return $this->request('POST', '/feedback', [
            'type'        => $type,
            'content'     => $content,
            'contact'     => $contact,
            'source_name' => $sourceName,
        ]);
    }

    public function login(string $account, string $password): array
    {
        if (!$this->isConfigured()) {
            return ['ok' => false, 'http_code' => 0, 'message' => '用户中心接口未配置', 'data' => null];
        }

        $result = $this->request('POST', '/login', [
            'account'  => $account,
            'password' => $password,
        ]);
        if (!$result['ok']) {
            return $result;
        }

        $data = is_array($result['data']) ? $result['data'] : [];
        $user = is_array($data['user'] ?? null) ? $data['user'] : null;
        $uid = (int) ($user['uid'] ?? 0);
        if ($user === null || $uid <= 0) {
            return ['ok' => false, 'http_code' => $result['http_code'], 'message' => '用户中心登录返回数据不完整', 'data' => null];
        }

        $data['user'] = $this->normalizeUser($user, $uid);
        $result['data'] = $data;
        return $result;
    }

    /**
     * 测试接口连通性（使用用户资料接口，避免产生业务数据）
     */
    public function test(int $uid = self::DEFAULT_TEST_UID): array
    {
        if (!$this->isConfigured()) {
            return ['ok' => false, 'message' => '请先填写接口地址和 API 密钥'];
        }

        $result = $this->request('GET', '/users/' . $uid);
        if ($result['ok']) {
            $data = is_array($result['data']) ? $result['data'] : [];
            $name = trim((string) ($data['nickname'] ?? $data['username'] ?? ''));
            $suffix = $name !== '' ? '，返回用户：' . $name : '';
            return ['ok' => true, 'message' => '连接成功' . $suffix];
        }

        if ($result['http_code'] === 404) {
            return ['ok' => true, 'message' => '连接成功（接口可达，UID ' . $uid . ' 暂无资料）'];
        }

        return ['ok' => false, 'message' => '连接失败：' . $result['message']];
    }

    private function normalizeUser(array $data, int $uid): array
    {
        $data += [
            'uid'       => $uid,
            'nickname'  => '',
            'username'  => '',
            'real_name' => '',
            'avatar'    => '',
            'bio'       => '',
            'phone'     => '',
            'email'     => '',
            'signature' => '',
            'online'    => false,
            'role'      => '',
            'user_group'=> '',
        ];
        $data['uid'] = (int) ($data['uid'] ?? $uid);
        $data['online'] = (bool) ($data['online'] ?? false);
        if (trim((string) $data['nickname']) === '') {
            $data['nickname'] = (string) $data['username'];
        }

        $avatar = trim((string) ($data['avatar'] ?? ''));
        if ($avatar !== '' && str_starts_with($avatar, '/')) {
            $data['avatar'] = $this->origin() . $avatar;
        }

        return $data;
    }

    private function origin(): string
    {
        $parts = parse_url($this->baseUrl);
        if (!is_array($parts) || empty($parts['scheme']) || empty($parts['host'])) {
            return '';
        }
        $origin = $parts['scheme'] . '://' . $parts['host'];
        if (!empty($parts['port'])) {
            $origin .= ':' . $parts['port'];
        }
        return $origin;
    }

    private function request(string $method, string $path, ?array $body = null, ?string $token = null): array
    {
        if (!function_exists('curl_init')) {
            return ['ok' => false, 'http_code' => 0, 'message' => '服务器未启用 curl 扩展', 'data' => null];
        }
        if (!$this->isConfigured()) {
            return ['ok' => false, 'http_code' => 0, 'message' => '用户中心接口未配置', 'data' => null];
        }

        $url = $this->baseUrl . '/' . ltrim($path, '/');
        $headers = [
            'X-Api-Key: ' . $this->apiKey,
            'Accept: application/json',
            'Origin: ' . $this->origin,
            'Referer: ' . $this->origin . '/',
        ];
        if ($token !== null && $token !== '') {
            $headers[] = 'Authorization: Bearer ' . $token;
        }

        $ch = curl_init($url);
        if ($ch === false) {
            return ['ok' => false, 'http_code' => 0, 'message' => '无法初始化 HTTP 请求', 'data' => null];
        }

        $options = [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_CONNECTTIMEOUT => 5,
            CURLOPT_TIMEOUT        => 10,
            CURLOPT_CUSTOMREQUEST  => $method,
            CURLOPT_HTTPHEADER     => $headers,
            CURLOPT_SSL_VERIFYPEER => true,
            CURLOPT_SSL_VERIFYHOST => 2,
        ];
        if ($body !== null) {
            $options[CURLOPT_POSTFIELDS] = json_encode($body, JSON_UNESCAPED_UNICODE);
            $headers[] = 'Content-Type: application/json';
            $options[CURLOPT_HTTPHEADER] = $headers;
        }

        curl_setopt_array($ch, $options);
        $raw = curl_exec($ch);
        $error = curl_error($ch);
        $httpCode = (int) curl_getinfo($ch, CURLINFO_RESPONSE_CODE);

        if ($raw === false) {
            return ['ok' => false, 'http_code' => $httpCode, 'message' => $error !== '' ? $error : '请求失败', 'data' => null];
        }

        $json = json_decode((string) $raw, true);
        if (!is_array($json)) {
            return ['ok' => false, 'http_code' => $httpCode, 'message' => '接口返回格式不正确（HTTP ' . $httpCode . '）', 'data' => null];
        }

        $code = (int) ($json['code'] ?? -1);
        $ok = $httpCode >= 200 && $httpCode < 300 && $code === 0;
        $message = trim((string) ($json['message'] ?? ''));
        if ($message === '') {
            $message = $ok ? 'ok' : 'HTTP ' . $httpCode;
        }

        return [
            'ok'        => $ok,
            'http_code' => $httpCode,
            'message'   => $message,
            'data'      => $json['data'] ?? null,
        ];
    }
}
