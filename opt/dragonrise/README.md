# DragonRise Driver - Production Deployment

## Directory Structure

```
/opt/dragonrise/
├── docker-compose.yml    # Docker Compose 编排
├── .env                  # 环境变量（敏感信息）
├── Dockerfile.app             # App 服务镜像
├── Dockerfile.admin           # Admin 服务镜像
├── Dockerfile.frontend        # Frontend 镜像
├── Dockerfile.face-recognition # 人脸识别镜像
│
├── data/                      # 数据持久化
│   ├── mysql/                 # MySQL 数据
│   ├── redis/                 # Redis 数据
│   └── face-recognition/      # 人脸识别数据
│
├── logs/                      # 日志目录
│   ├── app/
│   ├── admin/
│   ├── frontend/
│   └── face-recognition/
│
├── config/                    # 配置文件
│   ├── redis/
│   │   └── redis.conf
│   └── nginx/
│       ├── nginx.conf
│       └── conf.d/
│           └── driver.conf
│
└── backups/                   # 备份目录
    └── database/
```

## Quick Start

### 1. 配置环境变量

编辑 `.env` 文件：

```bash
vim .env
```

### 2. 启动服务

```bash
# 启动所有服务
docker-compose -f docker-compose.yml up -d

# 查看日志
docker-compose -f docker-compose.yml logs -f

# 查看服务状态
docker-compose -f docker-compose.yml ps
```

### 3. 服务访问

| 服务 | 端口 | 地址 |
|------|------|------|
| Frontend | 3000 | http://localhost:3000 |
| App API | 5001 | http://localhost:5001/app |
| Admin API | 5002 | http://localhost:5002/api |
| MySQL | 13306 | localhost:13306 |
| Redis | 6379 | localhost:6379 |

## SSL/HTTPS 配置

1. 获取 SSL 证书
2. 将证书放入 `config/ssl/` 目录
3. 修改 `config/nginx/conf.d/driver.conf` 启用 HTTPS

## 备份

```bash
# MySQL 备份
docker exec dr-driver-mysql mysqldump -u root -p dragonrise_driver_centre > backups/database/backup_$(date +%Y%m%d).sql

# Redis 备份
docker exec dr-driver-redis redis-cli -a YourPassword SAVE
```

## 监控

建议集成：
- Prometheus + Grafana (监控)
- ELK/Loki (日志)
- Uptime Kuma (可用性监控)
