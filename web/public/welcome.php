<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>工资管理系统 - API 后端</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            color: white;
        }
        .container {
            text-align: center;
            padding: 40px;
            background: rgba(255, 255, 255, 0.1);
            backdrop-filter: blur(10px);
            border-radius: 20px;
            max-width: 600px;
            box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
        }
        h1 {
            font-size: 2.5rem;
            margin-bottom: 20px;
            font-weight: 600;
            letter-spacing: 1px;
        }
        p { font-size: 1.1rem; margin-bottom: 15px; opacity: 0.9; line-height: 1.6; }
        .status {
            display: inline-flex;
            align-items: center;
            background: #10b981;
            padding: 8px 20px;
            border-radius: 20px;
            font-weight: 600;
            margin: 20px 0;
            font-size: 0.9rem;
        }
        .status::before {
            content: '✓';
            display: inline-block;
            margin-right: 8px;
            font-size: 1.2rem;
        }
        .api-endpoints {
            text-align: left;
            background: rgba(0, 0, 0, 0.2);
            padding: 25px;
            border-radius: 12px;
            margin-top: 30px;
            font-family: 'Courier New', monospace;
            font-size: 0.85rem;
        }
        .api-endpoints h3 {
            margin-bottom: 15px;
            color: #fbbf24;
        }
        .endpoint {
            padding: 8px 12px;
            margin: 5px 0;
            background: rgba(255, 255, 255, 0.1);
            border-left: 3px solid #fbbf24;
        }
        .method {
            display: inline-block;
            padding: 2px 8px;
            border-radius: 4px;
            margin-right: 10px;
            font-weight: 600;
            min-width: 60px;
        }
        .get { background: #3b82f6; }
        .post { background: #10b981; }
        .put { background: #f59e0b; }
        .delete { background: #ef4444; }
        .note {
            margin-top: 30px;
            padding: 15px;
            background: rgba(251, 191, 36, 0.2);
            border-radius: 8px;
            border-left: 4px solid #fbbf24;
            font-size: 0.95rem;
        }
        a { color: #60a5fa; text-decoration: none; }
        a:hover { text-decoration: underline; }
    </style>
</head>
<body>
    <div class="container">
        <h1>💰 工资管理系统</h1>
        <p>ThinkPHP RESTful API Backend</p>
        
        <div class="status">API Server Running</div>
        
        <section style="margin-top: 30px;">
            <p><strong>📱 请使用 Android 原生 APP 访问此服务</strong></p>
            <p>当前为纯 API 后端，不支持网页直接访问。</p>
        </section>

        <div class="api-endpoints">
            <h3>🔑 Authentication</h3>
            <div class="endpoint"><span class="method post">POST</span>/api/auth/login</div>
            <div class="endpoint"><span class="method get">GET</span>/api/auth/logout</div>
            <div class="endpoint"><span class="method get">GET</span>/api/auth/check</div>
            
            <h3>🏗️ Projects</h3>
            <div class="endpoint"><span class="method get">GET</span>/api/project/current</div>
            <div class="endpoint"><span class="method post">POST</span>/api/project/create</div>
            <div class="endpoint"><span class="method put">PUT</span>/api/project/{id}</div>
            <div class="endpoint"><span class="method delete">DEL</span>/api/project/{id}</div>
            <div class="endpoint"><span class="method get">GET</span>/api/project/history</div>
            
            <h3>📅 Work Records</h3>
            <div class="endpoint"><span class="method post">POST</span>/api/workrecord/save</div>
            <div class="endpoint"><span class="method post">POST</span>/api/workrecord/batch-save</div>
            <div class="endpoint"><span class="method delete">DEL</span>/api/workrecord/delete</div>
            <div class="endpoint"><span class="method get">GET</span>/api/workrecord/calendar</div>
        </div>

        <div class="note">
            <strong>⚠️ 重要提示：</strong><br>
            • 默认管理员账号：<code>1000 / zmvip230827</code><br>
            • 会话有效期：2 小时<br>
            • 所有 API 都需要在登录后使用（除 login 外）<br>
            • 如需测试请调用 <code>/api/test</code> 端点
        </div>
    </div>
</body>
</html>
