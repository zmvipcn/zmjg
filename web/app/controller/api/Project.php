<?php
declare(strict_types=1);

namespace app\controller\api;

use think\Response;
use think\facade\Db;
use app\model\Project as ProjectModel;
use app\model\WorkRecord;

/**
 * 项目管理 API
 */
class Project extends BaseController
{
    /**
     * 获取当前进行中的项目列表
     * GET /api/project/current
     */
    public function current(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;
        
        $projects = ProjectModel::where('user_id', $userId)
            ->where('status', ProjectModel::STATUS_ACTIVE)
            ->order('is_default', 'desc')
            ->order('create_time', 'asc')
            ->select()
            ->toArray();

        foreach ($projects as &$p) {
            $p['is_default'] = ((int) $p['is_default']) === 1;

            // 本月统计
            $thisMonth = date('Y-m');
            $monthStats = $this->getMonthStat((int)$p['id'], $thisMonth);
            
            // 今日统计
            $todayStr = date('Y-m-d');
            $today = WorkRecord::where('project_id', $p['id'])
                ->where('record_date', $todayStr)->find();

            $yesterdayStr = date('Y-m-d', strtotime('-1 day'));
            $yesterday = WorkRecord::where('project_id', $p['id'])
                ->where('record_date', $yesterdayStr)->find();
            
            $p['stats'] = [
                'current_month_days'      => round($monthStats['days'], 2),
                'current_month_overtime'  => round($monthStats['overtime'], 1),
                'total_days'              => round((float)WorkRecord::where('project_id', $p['id'])->sum('work_days'), 2),
                'total_overtime'          => round((float)WorkRecord::where('project_id', $p['id'])->sum('overtime_hours'), 1),
                'today_days'              => !empty($today) ? round((float)$today->work_days, 2) : 0,
                'today_overtime'          => !empty($today) ? round((float)$today->overtime_hours, 1) : 0,
                'yesterday_days'          => !empty($yesterday) ? round((float)$yesterday->work_days, 2) : 0,
                'yesterday_overtime'      => !empty($yesterday) ? round((float)$yesterday->overtime_hours, 1) : 0,
            ];
            
            $p['basic_wage'] = round((float)$p['daily_wage'], 2);
            $p['overtime_coefficient'] = round((float)$p['overtime_coefficient'], 2);
            $p['hours_per_day'] = round((float)($p['hours_per_day'] ?? 8), 2);
            $p['overtime_hours_per_day'] = round((float)($p['overtime_hours_per_day'] ?? 8), 2);
            $p['latitude'] = isset($p['latitude']) ? (float)$p['latitude'] : null;
            $p['longitude'] = isset($p['longitude']) ? (float)$p['longitude'] : null;

            $p['total_days'] = $p['stats']['total_days'];
            $p['total_overtime'] = $p['stats']['total_overtime'];
            $p['current_month_days'] = $p['stats']['current_month_days'];
            $p['current_month_overtime'] = $p['stats']['current_month_overtime'];
            $p['today_display'] = $p['stats']['today_days'];
            $p['today_overtime'] = $p['stats']['today_overtime'];
            $p['yesterday_display'] = $p['stats']['yesterday_days'];
            $p['yesterday_overtime'] = $p['stats']['yesterday_overtime'];
        }

        return $this->success([
            'projects'           => $projects,
            'max_active_projects' => ProjectModel::MAX_ACTIVE,
            'can_create' => count($projects) < ProjectModel::MAX_ACTIVE,
        ]);
    }

    /**
     * 创建新项目
     * POST /api/project/create
     */
    public function create(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;
        
        $activeCount = ProjectModel::where('user_id', $userId)
            ->where('status', ProjectModel::STATUS_ACTIVE)->count();
        if ($activeCount >= ProjectModel::MAX_ACTIVE) {
            return $this->error('进行中项目已达上限（' . ProjectModel::MAX_ACTIVE . '个）', 1001);
        }

        $name = trim((string) $this->request->post('name', ''));
        $startDate = trim((string) $this->request->post('start_date', ''));
        $description = trim((string) $this->request->post('description', ''));
        $dailyWage = max(0, (float) $this->request->post('daily_wage', 0));
        $overtimeCoef = max(0, (float) $this->request->post('overtime_coefficient', 1.5));
        $isDefault = filter_var($this->request->post('is_default', false), FILTER_VALIDATE_BOOLEAN);
        $location = trim((string) $this->request->post('location', ''));
        $rawLat = $this->request->post('latitude', '');
        $rawLng = $this->request->post('longitude', '');
        $latitude = ($rawLat === '' || $rawLat === null) ? null : (float) $rawLat;
        $longitude = ($rawLng === '' || $rawLng === null) ? null : (float) $rawLng;
        $hoursPerDay = max(0.1, (float) $this->request->post('hours_per_day', 8));
        $overtimeMode = (string) $this->request->post('overtime_mode', 'coefficient');
        if (!in_array($overtimeMode, ['coefficient', 'hours_per_day'], true)) {
            $overtimeMode = 'coefficient';
        }
        $overtimeHoursPerDay = max(0.1, (float) $this->request->post('overtime_hours_per_day', 8));

        if ($name === '') {
            return $this->error('项目名称不能为空');
        }
        if ($startDate === '' || !preg_match('/^\d{4}-\d{2}-\d{2}$/', $startDate)) {
            return $this->error('开始日期格式不正确');
        }

        Db::transaction(function () use ($userId, $name, $startDate, $description, $dailyWage, $overtimeCoef, $isDefault, $location, $latitude, $longitude, $hoursPerDay, $overtimeMode, $overtimeHoursPerDay) {
            $hasDefault = ProjectModel::where('user_id', $userId)
                ->where('status', ProjectModel::STATUS_ACTIVE)
                ->where('is_default', 1)
                ->count() > 0;

            $wantDefault = $isDefault && (!$hasDefault);

            $project = ProjectModel::create([
                'user_id'              => $userId,
                'name'                    => mb_substr($name, 0, 100),
                'location'                => mb_substr($location, 0, 255),
                'latitude'                => $latitude,
                'longitude'               => $longitude,
                'description'             => mb_substr($description, 0, 500),
                'start_date'              => $startDate,
                'end_date'                => null,
                'status'                  => ProjectModel::STATUS_ACTIVE,
                'is_default'              => 0,
                'daily_wage'              => $dailyWage,
                'overtime_coefficient'    => $overtimeCoef,
                'hours_per_day'           => $hoursPerDay,
                'overtime_mode'           => $overtimeMode,
                'overtime_hours_per_day'  => $overtimeHoursPerDay,
            ]);

            if ($wantDefault) {
                $this->setAsDefault((int)$project->id, $userId);
            }
        });

        return $this->success(null, '项目创建成功');
    }

    /**
     * 编辑项目信息
     * PUT /api/project/{id}
     */
    public function update(int $id): Response
    {
        $this->requireLogin();
        $project = $this->findOwnedProject($id);
        if (!$project) {
            return $this->error('项目不存在或无权操作');
        }

        $data = [];
        if ($this->request->has('name')) {
            $data['name'] = mb_substr(trim($this->request->post('name')), 0, 100);
        }
        if ($this->request->has('start_date')) {
            $startDate = trim((string) $this->request->post('start_date'));
            if ($startDate === '' || !preg_match('/^\d{4}-\d{2}-\d{2}$/', $startDate)) {
                return $this->error('开始日期格式不正确');
            }
            $data['start_date'] = $startDate;
        }
        if ($this->request->has('description')) {
            $data['description'] = mb_substr(trim($this->request->post('description')), 0, 500);
        }
        if ($this->request->has('daily_wage')) {
            $data['daily_wage'] = max(0, (float) $this->request->post('daily_wage'));
        }
        if ($this->request->has('overtime_coefficient')) {
            $data['overtime_coefficient'] = max(0, (float) $this->request->post('overtime_coefficient', 1.5));
        }
        if ($this->request->has('location')) {
            $data['location'] = mb_substr(trim((string) $this->request->post('location')), 0, 255);
        }
        if ($this->request->has('latitude')) {
            $raw = $this->request->post('latitude');
            $data['latitude'] = ($raw === '' || $raw === null) ? null : (float) $raw;
        }
        if ($this->request->has('longitude')) {
            $raw = $this->request->post('longitude');
            $data['longitude'] = ($raw === '' || $raw === null) ? null : (float) $raw;
        }
        if ($this->request->has('hours_per_day')) {
            $data['hours_per_day'] = max(0.1, (float) $this->request->post('hours_per_day', 8));
        }
        if ($this->request->has('overtime_mode')) {
            $mode = (string) $this->request->post('overtime_mode', 'coefficient');
            $data['overtime_mode'] = in_array($mode, ['coefficient', 'hours_per_day'], true) ? $mode : 'coefficient';
        }
        if ($this->request->has('overtime_hours_per_day')) {
            $data['overtime_hours_per_day'] = max(0.1, (float) $this->request->post('overtime_hours_per_day', 8));
        }

        if (!empty($data)) {
            $project->save($data);
        }

        return $this->success(['message' => '项目已更新']);
    }

    /**
     * 设置默认项目
     * POST /api/project/{id}/default
     */
    public function setDefault(int $id): Response
    {
        $this->requireLogin();
        $project = $this->findOwnedProject($id);
        if (!$project || $project->status != ProjectModel::STATUS_ACTIVE) {
            return $this->error('项目不存在或已结束');
        }

        Db::transaction(function () use ($project) {
            $this->setAsDefault($project->id);
        });

        return $this->success(null, '已设为默认项目');
    }

    /**
     * 结束项目
     * POST /api/project/{id}/end
     */
    public function end(int $id): Response
    {
        $this->requireLogin();
        $project = $this->findOwnedProject($id);
        if (!$project) {
            return $this->error('项目不存在或无权操作');
        }

        Db::transaction(function () use ($project) {
            $wasDefault = $project->is_default == 1;
            $project->save([
                'status'     => ProjectModel::STATUS_HISTORY,
                'end_date'   => date('Y-m-d'),
                'is_default' => 0,
            ]);

            if ($wasDefault) {
                $next = ProjectModel::where('user_id', $project->user_id)
                    ->where('status', ProjectModel::STATUS_ACTIVE)
                    ->order('id', 'asc')
                    ->value('id');
                if ($next) {
                    $this->setAsDefault($next);
                }
            }
        });

        return $this->success(null, '项目已结束');
    }

    /**
     * 删除项目及其所有工天记录
     * DELETE /api/project/{id}
     */
    public function delete(int $id): Response
    {
        $this->requireLogin();
        $project = $this->findOwnedProject($id);
        if (!$project) {
            return $this->error('项目不存在或无权操作', 302);
        }

        $userId = (int) $this->currentUser->id;
        $wasDefault = $project->is_default == 1;

        Db::transaction(function () use ($project, $userId) {
            WorkRecord::where('project_id', (int) $project->id)
                ->where('user_id', $userId)
                ->delete();
            $project->delete();
        });

        if ($wasDefault) {
            $next = ProjectModel::where('user_id', $userId)
                ->where('status', ProjectModel::STATUS_ACTIVE)
                ->order('id', 'asc')
                ->value('id');
            if ($next) {
                $this->setAsDefault((int) $next);
            }
        }

        $this->recordLastAction();

        return $this->success(null, '项目已删除');
    }

    /**
     * 获取历史项目列表
     * GET /api/project/history
     */
    public function history(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;
        
        $projects = ProjectModel::where('user_id', $userId)
            ->where('status', ProjectModel::STATUS_HISTORY)
            ->order('end_date', 'desc')
            ->order('id', 'desc')
            ->select()
            ->toArray();

        foreach ($projects as &$p) {
            $p['is_default'] = ((int) $p['is_default']) === 1;
            $p['total_days'] = round((float)WorkRecord::where('project_id', $p['id'])->sum('work_days'), 2);
            $p['total_overtime'] = round((float)WorkRecord::where('project_id', $p['id'])->sum('overtime_hours'), 1);
        }

        return $this->success(['projects' => $projects]);
    }

    /**
     * 获取项目详情（含日历数据）
     * GET /api/project/{id}/detail?year=2026&month=11
     */
    public function detail(int $id): Response
    {
        $this->requireLogin();
        $project = $this->findOwnedProject($id);
        if (!$project) {
            return $this->error('项目不存在');
        }

        $year = $this->request->param('year', (string)date('Y'));
        $month = $this->request->param('month', (string)date('n'));
        $monthNum = (int)$month;
        if ($monthNum < 1 || $monthNum > 12) $monthNum = (int)date('n');

        $daysInMonth = (int)date('t', mktime(0, 0, 0, $monthNum, 1, (int)$year));
        $startDayOfWeek = (int)date('N', mktime(0, 0, 0, $monthNum, 1, (int)$year)) - 1;

        $monthPrefix = sprintf('%04d-%02d', $year, $monthNum);
        $records = WorkRecord::where('project_id', $project->id)
            ->whereBetweenTime('record_date', $monthPrefix . '-01', $monthPrefix . '-' . $daysInMonth)
            ->select()
            ->toArray();

        $recordsMap = [];
        foreach ($records as $r) {
            $recordsMap[$r['record_date']] = [
                'id'              => $r['id'],
                'work_days'       => round((float)$r['work_days'], 2),
                'overtime_hours'  => round((float)$r['overtime_hours'], 1),
                'note'            => $r['note'] ?: '',
                'created_at'      => $r['create_time'] ?? null,
                'synced'          => true, // 已同步到服务端
            ];
        }

        return $this->success([
            'project' => [
                'id'                   => $project->id,
                'name'                  => $project->name,
                'location'              => $project->location ?? '',
                'latitude'              => $project->latitude !== null ? (float)$project->latitude : null,
                'longitude'             => $project->longitude !== null ? (float)$project->longitude : null,
                'status'                => $project->status,
                'is_default'            => $project->is_default == 1,
                'start_date'            => $project->start_date,
                'end_date'              => $project->end_date ?? null,
                'daily_wage'            => round((float)$project->daily_wage, 2),
                'overtime_coefficient'  => round((float)$project->overtime_coefficient, 2),
                'hours_per_day'         => round((float)($project->hours_per_day ?: 8), 2),
                'overtime_mode'         => $project->overtime_mode ?: 'coefficient',
                'overtime_hours_per_day'=> round((float)($project->overtime_hours_per_day ?: 8), 2),
                'total_days'            => round($project->totalWorkDays(), 2),
                'total_overtime'        => round($project->totalOvertimeHours(), 1),
            ],
            'calendar' => [
                'year'         => $year,
                'month'        => $monthNum,
                'month_index'  => $monthNum - 1,
                'start_offset' => $startDayOfWeek,
                'days_in_month'=> $daysInMonth,
                'records'      => $recordsMap,
            ]
        ]);
    }

    /**
     * 修改工资参数
     * PUT /api/project/{id}/wage
     */
    public function updateWage(int $id): Response
    {
        $this->requireLogin();
        $project = $this->findOwnedProject($id);
        if (!$project) {
            return $this->error('项目不存在');
        }

        $project->save([
            'daily_wage'           => max(0, (float)$this->request->post('daily_wage', 0)),
            'overtime_coefficient' => max(0, (float)$this->request->post('overtime_coefficient', 1.5)),
        ]);

        return $this->success(null, '工资参数已更新');
    }

    /**
     * 获取某个月份统计数据
     */
    private function getMonthStat(int $projectId, string $monthPrefix): array
    {
        $monthEnd = $monthPrefix . '-' . date('t', mktime(0,0,0,(int)substr($monthPrefix,5,2), (int)substr($monthPrefix,0,4)));
        $days = (float)WorkRecord::where('project_id', $projectId)
            ->whereBetweenTime('record_date', $monthPrefix . '-01', $monthEnd)
            ->sum('work_days') ?: 0;
        $overtime = (float)WorkRecord::where('project_id', $projectId)
            ->whereBetweenTime('record_date', $monthPrefix . '-01', $monthEnd)
            ->sum('overtime_hours') ?: 0;
        
        return compact('days', 'overtime');
    }

    private function findOwnedProject(int $id): ?\app\model\Project
    {
        $p = ProjectModel::find($id);
        if (!$p || (int)$p->user_id !== (int)$this->currentUser->id) return null;
        return $p;
    }

    private function setAsDefault(?int $projectId, ?int $userId = null): void
    {
        if ($userId === null) $userId = (int)$this->currentUser->id;
        ProjectModel::where('user_id', $userId)
            ->where('status', ProjectModel::STATUS_ACTIVE)
            ->update(['is_default' => 0]);
        if ($projectId !== null && $projectId > 0) {
            ProjectModel::where('id', $projectId)->update(['is_default' => 1]);
        }
    }
}
