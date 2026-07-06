#!/bin/bash
# Log Cleanup Script
# Usage: bash cleanup.sh

set -e

BASE_DIR="/opt/dragonrise"
LOG_DIR="${BASE_DIR}/logs"

echo "======================================"
echo "Log Cleanup Script"
echo "======================================"
echo ""

# Clean old logs (older than 30 days)
echo "Cleaning logs older than 30 days..."
find ${LOG_DIR} -type f -name "*.log" -mtime +30 -delete
echo "Done."

# Clean Docker logs
echo ""
echo "Truncating Docker container logs > 100MB..."
for container in $(docker ps -q); do
    log_file=$(docker inspect --format='{{.LogPath}}' $container 2>/dev/null)
    if [ -n "$log_file" ] && [ -f "$log_file" ]; then
        size=$(stat -f%z "$log_file" 2>/dev/null || stat -c%s "$log_file" 2>/dev/null || echo 0)
        max_size=104857600  # 100MB

        if [ "$size" -gt "$max_size" ]; then
            echo "Truncating $(docker inspect --format='{{.Name}}' $container) log file..."
            truncate -s 0 "$log_file"
        fi
    fi
done

# Clean unused Docker resources
echo ""
echo "Cleaning unused Docker resources..."
docker system prune -f --volumes 2>/dev/null || true

# Show disk usage
echo ""
echo "Disk Usage:"
echo "-----------"
df -h ${BASE_DIR}

echo ""
echo "Cleanup complete!"
