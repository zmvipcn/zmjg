<?php
use think\facade\Route;
use app\middleware\Auth;
use app\middleware\AdminAuth;
use app\middleware\ApiAuth;

// 登录与退出（公开）
Route::get('login', 'Auth/login');
Route::post('login', 'Auth/doLogin');
Route::get('logout', 'Auth/logout');

// APP 下载（公开，动态时间戳绕过 CDN 缓存，始终指向最新构建）
Route::get('app/download', function () {
    $file = \app\model\AppFile::where('platform', 'android')
        ->where('status', 1)
        ->where('version_code', '>', 0)
        ->order('version_code', 'desc')
        ->order('id', 'desc')
        ->find();
    if ($file && $file->file_url) {
        $url = (string) $file->file_url;
        if (str_starts_with($url, '/storage/')) {
            $url = request()->domain() . $url;
        }
        $sep = str_contains($url, '?') ? '&' : '?';
        return redirect($url . $sep . 't=' . time());
    }
    return redirect('https://github.com/zmvipcn/zmjg/releases/download/apk-latest/app-debug.apk?t=' . time());
});

// 前台（需登录）
Route::group(function () {
    Route::get('/', 'Index/index');

    // 项目
    Route::get('project/current', 'Project/current');
    Route::post('project/create', 'Project/create');
    Route::post('project/update/:id', 'Project/update');
    Route::post('project/default/:id', 'Project/setDefault');
    Route::post('project/end/:id', 'Project/end');
    Route::get('project/history', 'Project/history');
    Route::get('project/view/:id', 'Project/view');
    Route::post('project/wage/:id', 'Project/updateWage');

    // 工天记录
    Route::post('record/save', 'WorkRecord/save');
    Route::post('record/save/:projectId', 'WorkRecord/save');
    Route::post('record/delete/:id', 'WorkRecord/delete');

    // 个人中心 / 系统通知 / 设置 / 关于
    Route::get('profile', 'Profile/index');
    Route::get('notices', 'Notice/index');
    Route::get('about', 'About/index');
    Route::post('about/feedback', 'About/feedback');
    Route::get('setting', 'Setting/index');
    Route::post('setting/profile', 'Setting/updateProfile');
    Route::post('setting/password', 'Setting/updatePassword');
    Route::post('setting/avatar', 'Setting/avatar');
})->middleware(Auth::class);

// 管理后台（需登录 + 管理员角色）
Route::group('admin', function () {
    Route::get('/', 'admin.Index/index');
    Route::redirect('front', '/');

    // 用户管理
    Route::get('user', 'admin.User/index');
    Route::post('user/create', 'admin.User/create');
    Route::post('user/delete/:id', 'admin.User/delete');
    Route::post('user/role/:id', 'admin.User/setRole');
    Route::post('user/mm-save', 'admin.User/saveMm');
    Route::post('user/mm-test', 'admin.User/testMm');

    // 文件管理
    Route::get('file', 'admin.File/index');
    Route::post('file/save', 'admin.File/save');
    Route::post('file/delete/:id', 'admin.File/delete');

    // 系统配置
    Route::get('config', 'admin.Config/index');
    Route::post('config/save', 'admin.Config/save');

    // 用户反馈
    Route::get('feedback', 'admin.Feedback/index');
    Route::post('feedback/save', 'admin.Feedback/save');
    Route::post('feedback/delete/:id', 'admin.Feedback/delete');

    // 帮助
    Route::get('help', 'admin.Help/index');
    Route::get('help/edit/:id?', 'admin.Help/edit');
    Route::post('help/save', 'admin.Help/save');
    Route::post('help/delete/:id', 'admin.Help/delete');
})->middleware([Auth::class, AdminAuth::class]);

// === Mobile API Routes（Android App） ===
Route::group('api', function () {

    // Auth APIs (Public - No login required)
    Route::post('auth/login', 'api.Auth/login');
    Route::get('auth/logout', 'api.Auth/logout');
    Route::get('auth/check', 'api.Auth/checkSession');

    // App version APIs (Public)
    Route::get('app/latest', 'api.App/latest');

    // Protected APIs (Require active session)
    Route::group(function () {

        // Feedback
        Route::post('feedback', 'api.App/feedback');

        // System notices
        Route::get('notices', 'api.App/notices');

        // Current user info
        Route::get('auth/me', 'api.Auth/me');
        Route::post('auth/profile', 'api.Auth/updateProfile');
        Route::post('auth/password', 'api.Auth/updatePassword');

        // Project APIs
        Route::get('project/current', 'api.Project/current');
        Route::post('project/create', 'api.Project/create');
        Route::put('project/{id}', 'api.Project/update');
        Route::post('project/{id}/default', 'api.Project/setDefault');
        Route::post('project/{id}/end', 'api.Project/end');
        Route::get('project/history', 'api.Project/history');
        Route::get('project/{id}/detail', 'api.Project/detail');
        Route::put('project/{id}/wage', 'api.Project/updateWage');
        Route::delete('project/{id}', 'api.Project/delete');
        Route::post('project/{id}/remove', 'api.Project/delete');

        // Work Record APIs
        Route::post('workrecord/save', 'api.WorkRecord/save');
        Route::post('workrecord/quick', 'api.WorkRecord/quick');
        Route::post('workrecord/batch-save', 'api.WorkRecord/batchSave');
        Route::delete('workrecord/delete', 'api.WorkRecord/delete');
        Route::get('workrecord/calendar', 'api.WorkRecord/calendar');
        Route::get('workrecord/all', 'api.WorkRecord/all');

    })->middleware(ApiAuth::class);

}, 'app/api/');