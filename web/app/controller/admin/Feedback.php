<?php
declare(strict_types=1);

namespace app\controller\admin;

use app\controller\Base;
use app\model\Feedback as FeedbackModel;
use think\facade\View;
use think\response\Redirect;

/**
 * 用户反馈管理
 */
class Feedback extends Base
{
    public function index()
    {
        $feedbacks = FeedbackModel::order('status', 'asc')
            ->order('id', 'desc')
            ->paginate(20);

        View::assign([
            'activeMenu' => 'admin_feedback',
            'feedbacks'  => $feedbacks,
            'platforms'  => FeedbackModel::PLATFORMS,
        ]);
        return View::fetch('admin/feedback/index');
    }

    public function save(): Redirect
    {
        $id = (int) $this->request->post('id', 0);
        $feedback = FeedbackModel::find($id);
        if (!$feedback) {
            return redirect((string) url('/admin/feedback'))->with('error', '反馈不存在');
        }

        $feedback->save([
            'reply'       => mb_substr(trim((string) $this->request->post('reply', '')), 0, 1000),
            'status'      => (int) $this->request->post('status', 1),
            'update_time' => date('Y-m-d H:i:s'),
        ]);

        return redirect((string) url('/admin/feedback'))->with('success', '反馈处理结果已保存');
    }

    public function delete($id): Redirect
    {
        $feedback = FeedbackModel::find((int) $id);
        if ($feedback) {
            $feedback->delete();
        }
        return redirect((string) url('/admin/feedback'))->with('success', '反馈已删除');
    }
}
