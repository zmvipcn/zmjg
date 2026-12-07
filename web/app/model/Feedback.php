<?php
declare(strict_types=1);

namespace app\model;

use think\Model;

/**
 * 用户反馈模型
 */
class Feedback extends Model
{
    protected $name = 'feedbacks';

    public const STATUS_PENDING = 0;
    public const STATUS_HANDLED = 1;

    public const PLATFORMS = [
        'web'     => '网站',
        'android' => '安卓APP',
        'ios'     => 'iOS APP',
        'harmony' => '鸿蒙APP',
    ];
}
