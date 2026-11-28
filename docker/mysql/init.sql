CREATE DATABASE IF NOT EXISTS donaciones_service
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS notificaciones_service
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS incentivos_service
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS auth_service
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON donaciones_service.*     TO 'username'@'%';
GRANT ALL PRIVILEGES ON notificaciones_service.* TO 'username'@'%';
GRANT ALL PRIVILEGES ON incentivos_service.*     TO 'username'@'%';
GRANT ALL PRIVILEGES ON auth_service.*           TO 'username'@'%';

FLUSH PRIVILEGES;
