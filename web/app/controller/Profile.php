<?php
declare(strict_types=1);

namespace app\controller;

use app\model\Project;
use app\model\WorkRecord;
use app\service\MmAuthService;
use app\service\MmOpenApiService;
use think\facade\Session;
use think\facade\View;

/**
 * 个人中心（只读展示）
 */
class Profile extends Base
{
    public function index()
    {
        $userId = (int) $this->currentUser->id;
        $mmUid = (int) ($this->currentUser->mm_uid ?? 0);
        $projectIds = Project::where('user_id', $userId)->column('id');

        $mmUser = null;
        if ($mmUid > 0) {
            try {
                $token = (string) Session::get('mm_token', '');
                if ($token !== '') {
                    (new MmAuthService())->refreshContacts($this->currentUser, $token);
                }
            } catch (\Throwable $e) {
            }
            try {
                $mmUser = (new MmOpenApiService())->user($mmUid);
            } catch (\Throwable $e) {
                $mmUser = null;
            }
        }

        View::assign([
            'activeMenu'    => 'profile',
            'mmUser'        => $mmUser,
            'activeCount'   => Project::where('user_id', $userId)->where('status', Project::STATUS_ACTIVE)->count(),
            'historyCount'  => Project::where('user_id', $userId)->where('status', Project::STATUS_HISTORY)->count(),
            'totalWorkDays' => $projectIds ? (float) WorkRecord::whereIn('project_id', $projectIds)->sum('work_days') : 0,
            'totalOvertime' => $projectIds ? (float) WorkRecord::whereIn('project_id', $projectIds)->sum('overtime_hours') : 0,
        ]);
        return View::fetch('profile/index');
    }
}
