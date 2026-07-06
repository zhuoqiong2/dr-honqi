#!/bin/bash
# Production Deployment Setup Script for DragonRise Driver
# Usage: sudo bash setup-production.sh

set -e

echo "======================================"
echo "DragonRise Driver - Production Setup"
echo "======================================"

# Check if running as root
if [ "$EUID" -ne 0 ]; then
    echo "Please run as root or with sudo"
    exit 1
fi

# Base directory
BASE_DIR="/opt/dragonrise"

echo ""
echo "Step 1: Creating directory structure..."
mkdir -p ${BASE_DIR}/{data/{mysql,redis,face-recognition},logs/{app,admin,nginx,face-recognition},config/{redis,nginx/conf.d,ssl},backups/database}

# Set proper permissions
chmod -R 755 ${BASE_DIR}
chown -R root:root ${BASE_DIR}

echo "Directories created:"
echo "  - ${BASE_DIR}/data/"
echo "  - ${BASE_DIR}/logs/"
echo "  - ${BASE_DIR}/config/"
echo "  - ${BASE_DIR}/backups/"

echo ""
echo "Step 2: Copying configuration files..."

# Copy docker-compose file
if [ -f "docker-compose-prod.yml" ]; then
    cp docker-compose-prod.yml ${BASE_DIR}/
    echo "  - docker-compose-prod.yml"
fi

# Copy env file
if [ -f ".env.prod.example" ]; then
    cp .env.prod.example ${BASE_DIR}/.env.prod.example
    echo "  - .env.prod.example"
fi

# Copy Dockerfiles
for df in Dockerfile.app Dockerfile.admin Dockerfile.frontend Dockerfile.face-recognition; do
    if [ -f "$df" ]; then
        cp $df ${BASE_DIR}/
        echo "  - $df"
    fi
done

# Copy Redis config
if [ -f "config/redis/redis.conf" ]; then
    cp config/redis/redis.conf ${BASE_DIR}/config/redis/
    echo "  - config/redis/redis.conf"
fi

echo ""
echo "Step 3: Creating .env.prod from template..."
if [ ! -f "${BASE_DIR}/.env.prod" ]; then
    cp ${BASE_DIR}/.env.prod.example ${BASE_DIR}/.env.prod
    echo "  Created ${BASE_DIR}/.env.prod"
    echo "  IMPORTANT: Please edit .env.prod and set your actual values!"
else
    echo "  .env.prod already exists, skipping..."
fi

echo ""
echo "======================================"
echo "Setup Complete!"
echo "======================================"
echo ""
echo "Next steps:"
echo "1. Edit ${BASE_DIR}/.env.prod with your actual configuration"
echo "2. Build Docker images (on build server or CI/CD):"
echo "   - docker build -f Dockerfile.app -t dr-driver-app:latest ."
echo "   - docker build -f Dockerfile.admin -t dr-driver-admin:latest ."
echo "   - docker build -f Dockerfile.frontend -t dr-driver-frontend:latest ."
echo "3. Start services:"
echo "   cd ${BASE_DIR}"
echo "   docker-compose -f docker-compose-prod.yml up -d"
echo ""
echo "Directory structure created:"
tree -L 2 ${BASE_DIR} 2>/dev/null || find ${BASE_DIR} -maxdepth 2 -type d
