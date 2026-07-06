#!/bin/bash
# Health Check and Service Status Script
# Usage: bash healthcheck.sh

set -e

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

echo "======================================"
echo "DragonRise Driver - Health Check"
echo "======================================"
echo ""

# Check Docker containers
echo "Container Status:"
echo "----------------"

containers=("dr-driver-mysql" "dr-driver-redis" "dr-driver-app" "dr-driver-admin" "dr-driver-frontend" "dr-driver-face-recognition" "dr-driver-nginx")

for container in "${containers[@]}"; do
    status=$(docker inspect --format='{{.State.Health.Status}}' $container 2>/dev/null || echo "no-healthcheck")
    running=$(docker inspect --format='{{.State.Running}}' $container 2>/dev/null || echo "false")

    if [ "$running" = "true" ]; then
        if [ "$status" = "healthy" ]; then
            echo -e "${GREEN}✓${NC} $container: Running (Healthy)"
        elif [ "$status" = "no-healthcheck" ]; then
            echo -e "${GREEN}✓${NC} $container: Running"
        else
            echo -e "${YELLOW}⚠${NC} $container: Running (Unhealthy)"
        fi
    else
        echo -e "${RED}✗${NC} $container: Not Running"
    fi
done

echo ""
echo "Resource Usage:"
echo "---------------"
docker stats --no-stream --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}" \
    dr-driver-mysql dr-driver-redis dr-driver-app dr-driver-admin dr-driver-frontend dr-driver-face-recognition dr-driver-nginx

echo ""
echo "Service Endpoints:"
echo "-----------------"
echo "  - Nginx:     http://localhost:80"
echo "  - Frontend:  http://localhost:3000"
echo "  - App:       http://localhost:5001"
echo "  - Admin:     http://localhost:5002"
echo "  - MySQL:     localhost:13306"
echo "  - Redis:     localhost:6379"

echo ""
echo "Recent Errors (last 10):"
echo "------------------------"
docker logs --tail 10 dr-driver-app 2>&1 | grep -i error || echo "No recent errors"

echo ""
echo "======================================"
