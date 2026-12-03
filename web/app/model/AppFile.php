<?php
declare(strict_types=1);

namespace app\model;

use think\Model;

/**
 * APP安装包文件模型（安卓 / iOS / 鸿蒙）
 */
class AppFile extends Model
{
    protected $name = 'app_files';

    public const PLATFORMS = [
        'android' => '安卓',
        'ios'     => 'iOS',
        'harmony' => '鸿蒙',
    ];

    /**
     * 解析推送分组（逗号分隔，过滤非法值）
     */
    public function pushGroupKeys(): array
    {
        $raw = (string) ($this->push_groups ?? '');
        $keys = array_filter(array_map('trim', explode(',', $raw)));
        return array_values(array_intersect($keys, array_keys(User::GROUPS)));
    }

    /**
     * 推送分组的中文展示（模板使用 {$file.push_groups_text}）
     */
    public function getPushGroupsTextAttr(): string
    {
        $labels = [];
        foreach ($this->pushGroupKeys() as $key) {
            $labels[] = User::GROUPS[$key];
        }
        return $labels ? implode('、', $labels) : '未推送';
    }
}
