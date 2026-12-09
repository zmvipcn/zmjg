<?php
declare(strict_types=1);

namespace app\controller\api;

use app\model\AppFile;
use app\model\Feedback;
use app\service\MmNoticeService;
use app\service\MmOpenApiService;
use think\facade\Log;
use think\Response;

/**
 * APP 版本信息 API
 */
class App extends BaseController
{
    /**
     * 获取最新上架安装包
     * GET /api/app/latest?platform=android
     */
    public function latest(): Response
    {
        $platform = (string) $this->request->param('platform', 'android');

        $file = AppFile::where('platform', $platform)
            ->where('status', 1)
            ->order('version_code', 'desc')
            ->order('id', 'desc')
            ->find();

        $localRelease = null;
        if ($file) {
            $url = (string) $file->file_url;
            if (str_starts_with($url, '/storage/')) {
                $url = $this->request->domain() . $url;
            }
            $localRelease = [
                'platform'     => $file->platform,
                'version'      => $file->version,
                'version_code' => (int) $file->version_code,
                'file_name'    => $file->file_name,
                'file_url'     => $url,
                'file_size'    => $file->file_size,
                'update_note'  => $file->update_note,
                'force_update' => ((int) $file->force_update) === 1,
                'update_time'  => $file->update_time,
            ];
        }

        $mmRelease = $this->latestFromMm($platform);
        if ($mmRelease !== null && (int) $mmRelease['version_code'] >= (int) ($localRelease['version_code'] ?? -1)) {
            return $this->success($mmRelease);
        }
        if ($localRelease !== null) {
            return $this->success($localRelease);
        }
        return $this->success(null, '暂无可用版本');
    }

    public function notices(): Response
    {
        $this->requireLogin();

        $sinceId = max(0, (int) $this->request->param('since_id', 0));
        $limit = (int) $this->request->param('limit', 50);
        $result = (new MmNoticeService())->fetch($sinceId, $limit);
        if (($result['ok'] ?? false) !== true) {
            return $this->error((string) ($result['message'] ?? '读取系统通知失败'));
        }

        return $this->success([
            'list'      => $result['list'],
            'latest_id' => $result['latest_id'],
        ]);
    }

    private function latestFromMm(string $platform): ?array
    {
        try {
            $result = (new MmOpenApiService())->appLatest($platform);
        } catch (\Throwable $e) {
            return null;
        }
        if (($result['ok'] ?? false) !== true) {
            return null;
        }

        $release = $result['data']['release'] ?? null;
        if (!is_array($release)) {
            return null;
        }

        $versionCode = (int) ($release['build'] ?? 0);
        $fileUrl = trim((string) ($release['file_url'] ?? ''));
        if ($versionCode <= 0 || $fileUrl === '') {
            return null;
        }

        $fileSize = (int) ($release['file_size'] ?? 0);
        $fileSizeText = $fileSize > 0 ? round($fileSize / 1024 / 1024, 2) . ' MB' : '';

        return [
            'platform'     => (string) ($release['platform'] ?? $platform),
            'version'      => (string) ($release['version'] ?? ''),
            'version_code' => $versionCode,
            'file_name'    => (string) ($release['file_name'] ?? ''),
            'file_url'     => $fileUrl,
            'file_size'    => $fileSizeText,
            'update_note'  => (string) ($release['changelog'] ?? ''),
            'force_update' => (bool) ($release['force_update'] ?? false),
            'update_time'  => (string) ($release['published_at'] ?? $release['created_at'] ?? ''),
        ];
    }

    /**
     * 提交帮助与反馈
     * POST /api/feedback
     */
    public function feedback(): Response
    {
        $this->requireLogin();

        $content = trim((string) $this->request->post('content', ''));
        $contact = mb_substr(trim((string) $this->request->post('contact', '')), 0, 100);

        if (mb_strlen($content) < 5) {
            return $this->error('反馈内容不能少于 5 个字');
        }
        if (mb_strlen($content) > 1000) {
            $content = mb_substr($content, 0, 1000);
        }

        Feedback::create([
            'user_id'     => (int) $this->currentUser->id,
            'content'     => $content,
            'contact'     => $contact,
            'platform'    => 'android',
            'status'      => Feedback::STATUS_PENDING,
            'reply'       => '',
            'create_time' => date('Y-m-d H:i:s'),
            'update_time' => date('Y-m-d H:i:s'),
        ]);

        $mmOk = $this->syncFeedbackToMm($content, $contact);
        return $this->success(
            null,
            $mmOk ? '反馈已提交，感谢你的建议' : '反馈已提交到本站；用户中心同步失败，管理员仍可在本站查看'
        );
    }

    private function syncFeedbackToMm(string $content, string $contact): bool
    {
        $user = $this->currentUser;
        $mmUid = (int) ($user->mm_uid ?? 0);
        $source = '来源：逐梦记工天（本站用户ID ' . (int) $user->id;
        if ($mmUid > 0) {
            $source .= '，MM UID ' . $mmUid;
        }
        $source .= '）';
        if ($contact === '') {
            $contact = trim((string) ($user->phone ?: $user->email));
        }

        try {
            $result = (new MmOpenApiService())->feedback($content . "\n\n" . $source, $contact, 'other', '逐梦记工天');
            if (($result['ok'] ?? false) !== true && (int) ($result['http_code'] ?? 0) > 0) {
                Log::warning('mm feedback sync failed: ' . (string) ($result['message'] ?? 'unknown'));
            }
            return ($result['ok'] ?? false) === true;
        } catch (\Throwable $e) {
            Log::warning('mm feedback sync exception: ' . $e->getMessage());
            return false;
        }
    }
}