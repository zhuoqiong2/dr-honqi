# 人脸对比接口测试脚本

# 测试接口URL
$url = "http://localhost:5001/app/face/verify/json"

# 测试用的base64编码图片（这里使用一个简单的占位符，实际测试时需要替换为真实的base64编码图片）
$base64Image = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg=="  # 1x1 透明图片

# 测试数据
$testData = @{
    faceImage = $base64Image
    imageType = "jpg"
}

# 转换为JSON
$jsonData = $testData | ConvertTo-Json

# 发送POST请求
try {
    $response = Invoke-RestMethod -Uri $url -Method Post -Body $jsonData -ContentType "application/json" -Headers @{
        "Authorization" = "Bearer your-token-here"  # 替换为真实的token
    }
    
    # 输出响应
    Write-Host "响应结果:"
    $response | ConvertTo-Json -Depth 3
} catch {
    # 输出错误信息
    Write-Host "错误: $($_.Exception.Message)"
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        $responseBody = $reader.ReadToEnd()
        Write-Host "响应体: $responseBody"
    }
}
