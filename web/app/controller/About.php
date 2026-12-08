<?php
declare(strict_types=1);

namespace app\controller;

use app\model\AppFile;
use app\model\Feedback;
use app\model\HelpArticle;
use app\service\MmOpenApiService;
use think\facade\Log;
use think\facade\View;
use think\response\Redirect;

/**
 * 关于：软件信息、版本更新、帮助与反馈
 */
class About extends Base
{
    public function index()
    {
        $latest = AppFile::where('platform', 'android')
            ->where('status', 1)
            ->order('version_code', 'desc')
            ->order('id', 'desc')
            ->find();

        if ($latest && str_starts_with((string) $latest->file_url, '/storage/')) {
            $latest->file_url = $this->request->domain() . $latest->file_url;
        }

        $helpArticles = HelpArticle::where('status', 1)
            ->whereIn('category', ['web', 'android'])
            ->order('sort', 'asc')
            ->order('id', 'desc')
            ->select();

        $feedbacks = Feedback::where('user_id', (int) $this->currentUser->id)
            ->order('id', 'desc')
            ->limit(10)
            ->select();

        View::assign([
            'activeMenu'    => 'about',
            'latest'        => $latest,
            'helpArticles'  => $helpArticles,
            'feedbacks'     => $feedbacks,
        ]);
        return View::fetch('about/index');
    }

    public function feedback(): Redirect
    {
        $content = trim((string) $this->request->post('content', ''));
        $contact = mb_substr(trim((string) $this->request->post('contact', '')), 0, 100);

        if (mb_strlen($content) < 5) {
            return redirect((string) url('/about'))->with('error', '反馈内容不能少于 5 个字');
        }
        if (mb_strlen($content) > 1000) {
            $content = mb_substr($content, 0, 1000);
        }

        Feedback::create([
            'user_id'     => (int) $this->currentUser->id,
            'content'     => $content,
            'contact'     => $contact,
            'platform'    => 'web',
            'status'      => Feedback::STATUS_PENDING,
            'reply'       => '',
            'create_time' => date('Y-m-d H:i:s'),
            'update_time' => date('Y-m-d H:i:s'),
        ]);

        $mmOk = $this->syncFeedbackToMm($content, $contact);
        return redirect((string) url('/about'))->with(
            'success',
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
