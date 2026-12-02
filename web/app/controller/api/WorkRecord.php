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
            $payload = [
                'user_id'         => $userId,
                'work_days'       => $workDays,
                'overtime_hours'  => round($overtimeHours, 1),
                'note'            => $note,
            ];
            $record = WorkRecordModel::where('project_id', $projectId)
                ->where('record_date', $recordDate)
                ->find();
            if ($record) {
                $record->save($payload);
            } else {
                WorkRecordModel::create($payload + [
                    'project_id'  => $projectId,
                    'record_date' => $recordDate,
                ]);
            }
        });

        $this->recordLastAction();

        return $this->success(['message' => '记录已保存']);
    }

    /**
     * 快捷记工：记一天、加班累加、一键复制前一天工天
     * POST /api/workrecord/quick
     */
    public function quick(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;

        $projectId = (int) $this->request->param('project_id', 0);
        $recordDate = trim((string) $this->request->param('date', ''));
        if ($recordDate === '') {
            $recordDate = date('Y-m-d');
        }
        if ($projectId <= 0 || !preg_match('/^\d{4}-\d{2}-\d{2}$/', $recordDate)) {
            return $this->error('参数不正确');
        }

        $project = \app\model\Project::find($projectId);
        if (!$project || (int)$project->user_id !== $userId) {
            return $this->error('项目不存在或无权操作', 302);
        }
        if ($project->status != ProjectModel::STATUS_ACTIVE) {
            return $this->error('项目已结束无法记录', 303);
        }

        $addDays = round((float) $this->request->post('add_days', 0), 2);
        $addHours = round((float) $this->request->post('add_hours', 0), 1);
        $copyPrevious = filter_var($this->request->post('copy_previous', false), FILTER_VALIDATE_BOOLEAN);

        $record = WorkRecordModel::where('project_id', $projectId)
            ->where('record_date', $recordDate)
            ->find();

        $baseDays = $record ? (float) $record->work_days : 0.0;
        $baseHours = $record ? (float) $record->overtime_hours : 0.0;
        $note = $record ? (string) $record->note : '';

        if (!$record && $copyPrevious) {
            $previous = WorkRecordModel::where('project_id', $projectId)
                ->where('record_date', '<', $recordDate)
                ->order('record_date', 'desc')
                ->find();
            if ($previous) {
                $baseDays = (float) $previous->work_days;
                $baseHours = (float) $previous->overtime_hours;
                $note = (string) $previous->note;
            }
        }

        $workDays = max(0, round($baseDays + $addDays, 2));
        $overtimeHours = max(0, round($baseHours + $addHours, 1));

        Db::transaction(function () use ($userId, $projectId, $recordDate, $workDays, $overtimeHours, $note, $record) {
            $payload = [
                'user_id'        => $userId,
                'work_days'      => $workDays,
                'overtime_hours' => $overtimeHours,
                'note'           => $note,
            ];
            if ($record) {
                $record->save($payload);
            } else {
                WorkRecordModel::create($payload + [
                    'project_id'  => $projectId,
                    'record_date' => $recordDate,
                ]);
            }
        });

        $this->recordLastAction();

        return $this->success([
            'date'           => $recordDate,
            'work_days'      => $workDays,
            'overtime_hours' => $overtimeHours,
        ], '记工成功');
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
            $raw = (string) $this->request->getContent();
            $decoded = json_decode($raw, true);
            if (is_array($decoded)) {
                $recordsData = $decoded;
            }
        }
        if ($recordsData === null) {
            $recordsData = [];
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

                $payload = [
                    'user_id'      => $userId,
                    'work_days'    => max(0, round($workDays, 2)),
                    'overtime_hours' => max(0, round($overtimeHours, 1)),
                    'note'         => mb_substr($note, 0, 500),
                ];
                $record = WorkRecordModel::where('project_id', $projectId)
                    ->where('record_date', $recordDate)
                    ->find();
                if ($record) {
                    $record->save($payload);
                } else {
                    WorkRecordModel::create($payload + [
                        'project_id'  => $projectId,
                        'record_date' => $recordDate,
                    ]);
                }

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
            $record->delete();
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
        $maxDayForMonth = date('t', mktime(0,0,0,(int)$month,1,(int)$year));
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
                'synced'         => true,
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
     * 获取当前用户全部工天记录（用于APP离线缓存）
     * GET /api/workrecord/all
     */
    public function all(): Response
    {
        $this->requireLogin();
        $userId = (int) $this->currentUser->id;

        $records = WorkRecordModel::where('user_id', $userId)
            ->order('record_date', 'asc')
            ->select()
            ->toArray();

        $result = [];
        foreach ($records as $r) {
            $result[] = [
                'project_id'     => (int) $r['project_id'],
                'record_date'    => $r['record_date'],
                'work_days'      => round((float) $r['work_days'], 2),
                'overtime_hours' => round((float) $r['overtime_hours'], 1),
                'note'           => $r['note'] ?: '',
            ];
        }

        return $this->success(['records' => $result]);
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
