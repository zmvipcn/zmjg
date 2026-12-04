<?php
declare(strict_types=1);

namespace app\controller\admin;

use app\controller\Base;
use app\model\AppFile;
use app\model\User as UserModel;
use think\facade\Filesystem;
use think\facade\View;
use think\response\Redirect;

/**
 * 文件管理：安卓 / iOS / 鸿蒙 APP 安装包
 */
class File extends Base
{
    public function index()
    {
        $files = AppFile::order('platform', 'asc')->order('sort', 'asc')->order('id', 'desc')->paginate(20);
        View::assign([
            'activeMenu' => 'admin_file',
            'files'      => $files,
            'platforms'  => AppFile::PLATFORMS,
            'groups'     => UserModel::GROUPS,
        ]);
        return View::fetch('admin/file/index');
    }

    /**
     * 新增/更新安装包（支持本地上传或填写外部下载地址）
     */
    public function save(): Redirect
    {
        $platform = (string) $this->request->post('platform', 'android');
        if (!isset(AppFile::PLATFORMS[$platform])) {
            return $this->back('平台类型不合法');
        }
        $version = trim((string) $this->request->post('version', ''));
        if ($version === '') {
            return $this->back('请填写版本号');
        }

        $fileUrl = trim((string) $this->request->post('file_url', ''));
        $fileName = trim((string) $this->request->post('file_name', ''));
        $fileSize = trim((string) $this->request->post('file_size', ''));

        // 浏览器提交 multipart 表单时，未选择的文件也会发送 error=4 的空项。
        // 直接调用 request->file('package') 会抛异常，这里先按错误码判断。
        $upload = null;
        $packageError = $_FILES['package']['error'] ?? UPLOAD_ERR_NO_FILE;
        if ($packageError === UPLOAD_ERR_OK) {
            $upload = $this->request->file('package');
        } elseif ($packageError !== UPLOAD_ERR_NO_FILE) {
            return $this->back('安装包上传失败，请重试（错误码 ' . (int) $packageError . '）');
        }
        if ($upload) {
            try {
                $fileUrl = $this->storePackage($upload, $platform);
                $fileName = $upload->getOriginalName();
                $fileSize = $fileSize ?: round($upload->getSize() / 1024 / 1024, 2) . ' MB';
            } catch (\Throwable $e) {
                return $this->back('安装包上传失败：' . $e->getMessage());
            }
        }
        if ($fileUrl === '') {
            return $this->back('请上传安装包或填写下载地址');
        }

        $id = (int) $this->request->post('id', 0);

        $pushGroups = $this->request->post('push_groups', []);
        if (!is_array($pushGroups)) {
            $pushGroups = [$pushGroups];
        }
        $pushGroups = array_values(array_intersect(
            array_keys(UserModel::GROUPS),
            array_map('strval', $pushGroups)
        ));
        // 新增安装包默认仅推送给测试用户；编辑时以勾选为准
        if (!$id && !$pushGroups) {
            $pushGroups = [UserModel::GROUP_TEST];
        }

        $data = [
            'platform'    => $platform,
            'version'     => mb_substr($version, 0, 50),
            'version_code'=> (int) $this->request->post('version_code', 0),
            'file_name'   => mb_substr($fileName, 0, 150),
            'file_url'    => mb_substr($fileUrl, 0, 255),
            'file_size'   => mb_substr($fileSize, 0, 30),
            'force_update'=> (int) $this->request->post('force_update', 0),
            'update_note' => trim((string) $this->request->post('update_note', '')),
            'status'      => (int) $this->request->post('status', 1),
            'sort'        => (int) $this->request->post('sort', 0),
            'push_groups' => implode(',', $pushGroups),
            'update_time' => date('Y-m-d H:i:s'),
        ];

        if ($id) {
            $model = AppFile::find($id);
            if (!$model) {
                return $this->back('安装包记录不存在');
            }
            $model->save($data);
        } else {
            AppFile::create(array_merge($data, ['create_time' => date('Y-m-d H:i:s')]));
        }
        return $this->back('安装包信息已保存', 'success');
    }

    public function delete($id): Redirect
    {
        $model = AppFile::find((int) $id);
        if ($model) {
            // 本地存储的文件一并清理
            if (str_starts_with((string) $model->file_url, '/storage/')) {
                $absolute = public_path() . ltrim($model->file_url, '/');
                if (is_file($absolute)) {
                    @unlink($absolute);
                }
            }
            $model->delete();
        }
        return $this->back('安装包记录已删除', 'success');
    }

    /**
     * 保存安装包文件。
     * 部分手机浏览器不允许通过网页选择 .apk，可改名为 .zip 上传；
     * 这里按文件内容（ZIP 魔数）识别 Android 安装包并强制存为 .apk。
     */
    private function storePackage($upload, string $platform): string
    {
        $ext = strtolower((string) $upload->getOriginalExtension());
        $isZip = false;
        $handle = @fopen($upload->getPathname(), 'rb');
        if ($handle) {
            $magic = (string) fread($handle, 4);
            fclose($handle);
            $isZip = $magic === "PK\x03\x04";
        }

        $targetExt = $ext !== '' ? $ext : 'bin';
        if ($platform === 'android' && $isZip) {
            $targetExt = 'apk';
        }

        $subDir = 'app_package/' . date('Ymd');
        $name = md5(uniqid('', true)) . '.' . $targetExt;
        $path = Filesystem::disk('public')->putFileAs($subDir, $upload, $name);
        return '/storage/' . str_replace('\\', '/', $path);
    }

    private function back(string $message, string $type = 'error'): Redirect
    {
        return redirect((string) url('/admin/file'))->with($type, $message);
    }
}
