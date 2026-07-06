#!/bin/bash
# Database Backup Script
# Usage: bash backup.sh

set -e

# Config
BACKUP_DIR="/opt/dragonrise/backups/database"
DATE=$(date +%Y%m%d_%H%M%S)
CONTAINER_NAME="dr-driver-mysql"
DB_NAME="dragonrise_driver_centre"

# MySQL credentials from env
MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PASSWORD:-}
MYSQL_USER=${MYSQL_USER:-root}

# Create backup directory
mkdir -p ${BACKUP_DIR}

# Perform backup
echo "[$(date)] Starting database backup..."

docker exec ${CONTAINER_NAME} mysqldump \
    -u${MYSQL_USER} \
    -p${MYSQL_ROOT_PASSWORD} \
    --single-transaction \
    --quick \
    --lock-tables=false \
    ${DB_NAME} | gzip > ${BACKUP_DIR}/backup_${DATE}.sql.gz

# Keep only last 7 days of backups
find ${BACKUP_DIR} -name "backup_*.sql.gz" -mtime +7 -delete

echo "[$(date)] Backup completed: backup_${DATE}.sql.gz"

# Show backup size
ls -lh ${BACKUP_DIR}/backup_${DATE}.sql.gz
