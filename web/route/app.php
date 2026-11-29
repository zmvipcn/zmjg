<?php
use think\facade\Route;
use app\middleware\Auth;
use app\middleware\AdminAuth;

// === Web Frontend Routes (Deprecated - Use API instead) ===

// 前台首页（仅供参考，实际应直接跳转登录）
Route::get('/', function () {
    return json([
        'code' => 410,
        'message' => 'This is a RESTful API backend. Please use the Android mobile application.',
        'data' => [
            'docs' => '/api-docs',
            'login_required' => true
        ]
    ]);
});

// === Mobile API Routes (Core Functionality) ===
Route::group('api', function () {
    
    // Auth APIs (Public - No login required)
    Route::post('auth/login', 'api.Auth/login');
    Route::get('auth/logout', 'api.Auth/logout');
    Route::get('auth/check', 'api.Auth/checkSession');
    
    // Protected APIs (Require active session)
    Route::group(function () {
        
        // Current user info
        Route::get('auth/me', 'api.Auth/me');
        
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
        
        // Work Record APIs
        Route::post('workrecord/save', 'api.WorkRecord/save');
        Route::post('workrecord/batch-save', 'api.WorkRecord/batchSave');
        Route::delete('workrecord/delete', 'api.WorkRecord/delete');
        Route::get('workrecord/calendar', 'api.WorkRecord/calendar');
        
        // Profile APIs
        Route::get('profile', 'api.Profile/index');
        Route::put('profile', 'api.Profile/update');
        Route::put('profile/avatar', 'api.Profile/uploadAvatar');
        Route::put('profile/password', 'api.Profile/changePassword');
        
    })->middleware(Auth::class);
    
}, 'app/api/');
