-- ==============================================================================
-- OrderFlow Platform - Multi-Database Initialization Script
-- ==============================================================================

CREATE DATABASE IF NOT EXISTS `customer_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `inventory_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `order_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'orderflow_user'@'%' IDENTIFIED BY 'orderflow_password';

GRANT ALL PRIVILEGES ON `customer_db`.* TO 'orderflow_user'@'%';
GRANT ALL PRIVILEGES ON `inventory_db`.* TO 'orderflow_user'@'%';
GRANT ALL PRIVILEGES ON `order_db`.* TO 'orderflow_user'@'%';

FLUSH PRIVILEGES;
