<?php
declare(strict_types=1);

namespace app\model;

use think\Model;

/**
 * 系统配置模型（按 group/name 键值存储）
 */
class SystemConfig extends Model
{
    protected $name = 'system_configs';

    /**
     * 获取某个分组的全部配置 [name => value]
     */
    public static function groupValues(string $group): array
    {
        $rows = self::where('group', $group)->select();
        $data = [];
        foreach ($rows as $row) {
            // 模型自身有 protected $name（表名），静态方法内 $row->name 会取到表名，
            // 这里必须通过 getData 读取真实的 name 字段。
            $data[$row->getData('name')] = $row->getData('value');
        }
        return $data;
    }
}
