CREATE TABLE developer_preferences (
 user_id BIGINT NOT NULL PRIMARY KEY,
 github_username VARCHAR(39),
 leetcode_username VARCHAR(100),
 learning_focus VARCHAR(40) NOT NULL,
 CONSTRAINT fk_developer_preferences_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
