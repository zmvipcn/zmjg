<?php
declare(strict_types=1);

namespace app\controller;

use app\service\MmNoticeService;
use think\facade\View;

class Notice extends Base
{
    public function index()
    {
        $result = (new MmNoticeService())->fetch(0, 50);
        View::assign([
            'activeMenu'   => 'notice',
            'pageTitle'    => '系统通知',
            'notices'      => $result['list'],
            'noticeError'  => $result['ok'] ? '' : $result['message'],
            'latestNotice' => $result['latest_id'],
        ]);
        return View::fetch('notice/index');
    }
}
