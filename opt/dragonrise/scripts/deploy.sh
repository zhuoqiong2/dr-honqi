#!/bin/bash
# Production Deployment Script
# Usage: sudo bash deploy.sh

set -e

echo "======================================"
echo "DragonRise Driver - Production Deploy"
echo "======================================"

# Check if running as root
if [ "$EUID" -ne 0 ]; then
    echo "Please run as root or with sudo"
    exit 1
fi

BASE_DIR="/opt/dragonrise"
cd ${BASE_DIR}

# Step 1: Apply kernel optimizations
echo ""
echo "Step 1: Applying kernel optimizations..."
if [ -f "${BASE_DIR}/config/sysctl.conf" ]; then
    sysctl -p ${BASE_DIR}/config/sysctl.conf || echo "Warning: Some sysctl settings may require reboot"
fi

# Step 2: Create required directories
echo ""
echo "Step 2: Creating directories..."
mkdir -p ${BASE_DIR}/{data/{mysql,redis,face-recognition},logs/{app,admin,nginx,face-recognition},config/{redis,nginx/conf.d,nginx/ssl,prometheus,grafana/dashboards,grafana/datasources},backups/database}

# Step 3: Set permissions
echo ""
echo "Step 3: Setting permissions..."

# Set directory permissions
chmod -R 755 ${BASE_DIR}

# Scripts must be executable
chmod +x ${BASE_DIR}/scripts/*.sh

# Sensitive files - restrict access (if running as root)
if [ "$EUID" -eq 0 ]; then
    # Environment file - only root can read
    chmod 600 ${BASE_DIR}/.env 2>/dev/null || true

    # SSL certificates - only root can read
    chmod -R 600 ${BASE_DIR}/config/ssl/ 2>/dev/null || true

    # Set data directories to be accessible by Docker
    chown -R 1000:1000 ${BASE_DIR}/data/ 2>/dev/null || true
    chown -R 1000:1000 ${BASE_DIR}/logs/ 2>/dev/null || true

    echo "  - .env: 600 (root only)"
    echo "  - SSL: 600 (root only)"
    echo "  - data/: 1000:1000"
    echo "  - logs/: 1000:1000"
fi

# Step 4: Check environment file
echo ""
echo "Step 4: Checking configuration..."
if [ ! -f "${BASE_DIR}/.env" ]; then
    echo "ERROR: .env not found!"
    echo "Please copy .env.example to .env and configure it"
    exit 1
fi

# Step 5: Pull/Build images
echo ""
echo "Step 5: Building Docker images..."
docker-compose -f docker-compose.yml build

# Step 6: Start services
echo ""
echo "Step 6: Starting services..."
docker-compose -f docker-compose.yml up -d

# Step 7: Wait for services
echo ""
echo "Step 7: Waiting for services to be healthy..."
sleep 30

# Step 8: Check status
echo ""
echo "Step 8: Service status:"
docker-compose -f docker-compose.yml ps

# Step 9: Show logs
echo ""
echo "======================================"
echo "Deployment Complete!"
echo "======================================"
echo ""
echo "Services:"
echo "  - Frontend: http://decentre.dragonrise.io"
echo "  - App API:  http://decentre.dragonrise.io/app"
echo "  - Admin:    http://decentre.dragonrise.io/api"
echo ""
echo "Useful commands:"
echo "  - View logs: docker-compose -f docker-compose.yml logs -f"
echo "  - Stop:      docker-compose -f docker-compose.yml down"
echo "  - Restart:   docker-compose -f docker-compose.yml restart"
