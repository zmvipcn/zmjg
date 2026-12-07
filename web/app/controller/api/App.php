<?php
declare(strict_types=1);

namespace app\controller\api;

use app\model\AppFile;
use app\model\Feedback;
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

        if (!$file) {
            return $this->success(null, '暂无可用版本');
        }

        $url = (string) $file->file_url;
        if (str_starts_with($url, '/storage/')) {
            $url = $this->request->domain() . $url;
        }

        return $this->success([
            'platform'     => $file->platform,
            'version'      => $file->version,
            'version_code' => (int) $file->version_code,
            'file_name'    => $file->file_name,
            'file_url'     => $url,
            'file_size'    => $file->file_size,
            'update_note'  => $file->update_note,
            'force_update' => ((int) $file->force_update) === 1,
            'update_time'  => $file->update_time,
        ]);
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

        return $this->success(null, '反馈已提交，感谢你的建议');
    }
}