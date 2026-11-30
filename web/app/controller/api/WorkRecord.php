<?php
declare(strict_types=1);

namespace app\controller\api;

use think\Response;
use think\facade\Db;
use app\model\Project as ProjectModel;
use app\model\WorkRecord as WorkRecordModel;

/**
 * 工天记录 API
 */
class WorkRecord extends BaseController
{
    /**
     * 添加或更新某条工天记录
     * POST /api/workrecord/save?project_id=1&date=2026-11-28
     */
    public function save(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;
        
        $projectId = (int) $this->request->param('project_id', 0);
        $recordDate = trim((string) $this->request->param('date', ''));
        
        if ($projectId <= 0 || $recordDate === '') {
            return $this->error('缺少必要参数');
        }
        if (!preg_match('/^\d{4}-\d{2}-\d{2}$/', $recordDate)) {
            return $this->error('日期格式不正确');
        }

        $project = \app\model\Project::find($projectId);
        if (!$project || (int)$project->user_id !== $userId) {
            return $this->error('项目不存在或无权操作', 302);
        }

        if ($project->status != ProjectModel::STATUS_ACTIVE) {
            return $this->error('项目已结束无法记录', 303);
        }

        // 计算当日工天（支持逗号分隔多段）
        $workDaysStr = trim((string) $this->request->post('days', '0'));
        $total = 0.0;
        if ($workDaysStr !== '' && $workDaysStr !== '0') {
            $parts = preg_split('/[,,]/', $workDaysStr);
            foreach ($parts as $d) {
                $d = str_replace(',', '.', trim($d));
                try {
                    $val = floatval($d);
                    if (!is_nan($val)) $total += max(0, $val);
                } catch (\Throwable $e) {
                    continue;
                }
            }
        }
        $workDays = round($total, 2);

        $overtimeHours = (float) $this->request->post('overtime_hours', 0);
        if ($overtimeHours < 0) $overtimeHours = 0;

        $note = trim((string) $this->request->post('note', ''));
        if (mb_strlen($note) > 500) $note = mb_substr($note, 0, 500);

        Db::transaction(function () use ($userId, $projectId, $recordDate, $workDays, $overtimeHours, $note) {
            WorkRecordModel::updateOrCreate(
                ['project_id' => $projectId, 'record_date' => $recordDate],
                [
                    'user_id'         => $userId,
                    'work_days'       => $workDays,
                    'overtime_hours'  => round($overtimeHours, 1),
                    'note'            => $note,
                    'synced'          => 1,
                ]
            );

            $sumDays = WorkRecordModel::where('project_id', $projectId)->sum('work_days');
            $sumOvertime = WorkRecordModel::where('project_id', $projectId)->sum('overtime_hours');
            
            \DB::table('projects')->where('id', $projectId)->update([
                'total_days'     => $sumDays,
                'total_overtime' => $sumOvertime,
            ]);
        });

        $this->recordLastAction();

        return $this->success(['message' => '记录已保存']);
    }

    /**
     * 批量保存工天记录（用于离线数据同步）
     * POST /api/workrecord/batch-save
     */
    public function batchSave(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;
        
        $recordsData = $this->request->post('records', null);
        if ($recordsData === null) {
            $recordsData = '{}';
        }
        
        if (is_string($recordsData)) {
            $records = json_decode($recordsData, true) ?: [];
        } else {
            $records = is_array($recordsData) ? $recordsData : [];
        }
        
        if (empty($records)) {
            return $this->error('记录格式不正确');
        }

        $savedCount = 0;
        Db::transaction(function () use ($userId, &$savedCount, $records) {
            foreach ($records as $rec) {
                $projectId = (int)($rec['project_id'] ?? 0);
                $recordDate = trim($rec['date'] ?? '');
                $workDays = floatval($rec['days'] ?? 0);
                $overtimeHours = floatval($rec['hours'] ?? 0);
                $note = trim($rec['note'] ?? '');

                if ($projectId <= 0 || $recordDate === '') continue;
                if (!preg_match('/^\d{4}-\d{2}-\d{2}$/', $recordDate)) continue;

                $project = \app\model\Project::find($projectId);
                if (!$project || (int)$project->user_id !== $userId) continue;

                WorkRecordModel::updateOrCreate(
                    ['project_id' => $projectId, 'record_date' => $recordDate],
                    [
                        'user_id'      => $userId,
                        'work_days'    => max(0, round($workDays, 2)),
                        'overtime_hours' => max(0, round($overtimeHours, 1)),
                        'note'         => mb_substr($note, 0, 500),
                        'synced'       => 1,
                    ]
                );

                $sumDays = WorkRecordModel::where('project_id', $projectId)->sum('work_days');
                $sumOvertime = WorkRecordModel::where('project_id', $projectId)->sum('overtime_hours');
                
                \DB::table('projects')->where('id', $projectId)->update([
                    'total_days'     => $sumDays,
                    'total_overtime' => $sumOvertime,
                ]);

                $savedCount++;
            }
        });

        $this->recordLastAction();

        return $this->success(['count' => $savedCount]);
    }

    /**
     * 删除单条工天记录
     * DELETE /api/workrecord/delete?id=123
     */
    public function delete(): Response
    {
        $this->requireLogin();
        $id = (int) $this->request->param('id', 0);
        if ($id <= 0) return $this->error('参数错误');

        $record = WorkRecordModel::find($id);
        if (!$record || (int)$record->user_id !== (int)$this->currentUser->id) {
            return $this->error('记录不存在');
        }

        Db::transaction(function () use ($record) {
            $projectId = $record->project_id;
            $record->delete();
            
            $sumDays = WorkRecordModel::where('project_id', $projectId)->sum('work_days');
            $sumOvertime = WorkRecordModel::where('project_id', $projectId)->sum('overtime_hours');
            
            \DB::table('projects')->where('id', $projectId)->update([
                'total_days'     => $sumDays,
                'total_overtime' => $sumOvertime,
            ]);
        });

        return $this->success(null, '记录已删除');
    }

    /**
     * 获取某个月份的所有工天记录
     * GET /api/workrecord/calendar?project_id=1&year=2026&month=11
     */
    public function calendar(): Response
    {
        $this->requireLogin();
        $projectId = (int) $this->request->param('project_id', 0);
        $year = $this->request->param('year', date('Y'));
        $month = $this->request->param('month', date('n'));

        if ($projectId <= 0) return $this->error('缺少项目 ID');

        $project = \app\model\Project::where('id', $projectId)
            ->where('user_id', $this->currentUser->id)
            ->find();
        if (!$project) return $this->error('项目不存在', 302);

        $monthPrefix = sprintf('%04d-%02d', $year, (int)$month);
        $maxDayForMonth = date('t', mktime(0,0,0,(int)$month,1,$year));
        $records = WorkRecordModel::where('project_id', $projectId)
            ->whereBetweenTime('record_date', $monthPrefix . '-01', $monthPrefix . '-' . $maxDayForMonth)
            ->select()
            ->toArray();

        $result = [];
        foreach ($records as $r) {
            $result[$r['record_date']] = [
                'id'             => $r['id'],
                'work_days'      => round((float)$r['work_days'], 2),
                'overtime_hours' => round((float)$r['overtime_hours'], 1),
                'note'           => $r['note'] ?: '',
                'created_at'     => $r['create_time'] ?? null,
                'updated_at'     => $r['update_time'] ?? null,
                'synced'         => !empty($r['synced']),
            ];
        }

        return $this->success([
            'project_id' => $projectId,
            'year'       => $year,
            'month'      => (int)$month,
            'records'    => $result,
        ]);
    }

    /**
     * 导出 Excel（返回二进制流）
     * GET /api/workrecord/export?project_id=1&start_date=2026-11-01&end_date=2026-11-30
     */
    public function export()
    {
        $this->requireLogin();
        return $this->error('导出功能暂不提供');
    }
}
