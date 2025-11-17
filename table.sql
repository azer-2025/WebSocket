CREATE TABLE user (
                      id BIGINT AUTO_INCREMENT PRIMARY KEY,
                      username VARCHAR(50) UNIQUE NOT NULL,
                      create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE message (
                         id BIGINT AUTO_INCREMENT PRIMARY KEY,
                         sender VARCHAR(50),
                         content TEXT,
                         type VARCHAR(10),  -- CHAT / JOIN / LEAVE
                         create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
