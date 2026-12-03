<?php
declare(strict_types=1);

namespace app\controller\api;

use app\model\AppFile;
use app\model\User;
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

        // 按调用者分组决定能看到哪些版本；未登录默认按正式用户
        $group = $this->currentUser ? $this->currentUser->group() : User::GROUP_FORMAL;

        $file = AppFile::where('platform', $platform)
            ->where('status', 1)
            ->whereRaw('FIND_IN_SET(?, push_groups)', [$group])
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
}