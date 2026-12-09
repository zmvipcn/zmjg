<?php
declare(strict_types=1);

namespace app\service;

use think\facade\Cache;

class MmNoticeService
{
    private MmOpenApiService $api;

    public function __construct(?MmOpenApiService $api = null)
    {
        $this->api = $api ?? new MmOpenApiService();
    }

    public function fetch(int $sinceId = 0, int $limit = 50, bool $force = false): array
    {
        $sinceId = max(0, $sinceId);
        $limit = min(100, max(1, $limit));
        $cacheKey = 'mm_notices_' . $sinceId . '_' . $limit;

        if (!$force && $sinceId === 0) {
            $cached = Cache::get($cacheKey);
            if (is_array($cached)) {
                return $cached;
            }
        }

        try {
            $result = $this->api->notices($sinceId, $limit);
        } catch (\Throwable $e) {
            return [
                'ok'        => false,
                'message'   => '读取用户中心系统通知失败',
                'list'      => [],
                'latest_id' => 0,
            ];
        }

        if (($result['ok'] ?? false) !== true) {
            $message = trim((string) ($result['message'] ?? ''));
            return [
                'ok'        => false,
                'message'   => $message !== '' ? $message : '读取用户中心系统通知失败',
                'list'      => [],
                'latest_id' => 0,
            ];
        }

        $list = is_array($result['data']['list'] ?? null) ? $result['data']['list'] : [];
        $latestId = 0;
        foreach ($list as $item) {
            $latestId = max($latestId, (int) ($item['id'] ?? 0));
        }

        $payload = [
            'ok'        => true,
            'message'   => 'ok',
            'list'      => $list,
            'latest_id' => $latestId,
        ];
        if ($sinceId === 0) {
            Cache::set($cacheKey, $payload, 60);
        }
        return $payload;
    }
}
