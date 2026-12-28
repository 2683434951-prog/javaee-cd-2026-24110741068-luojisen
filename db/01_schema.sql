-- 成绩管理系统 建库建表脚本（结构）
-- 执行顺序：先 01_schema.sql，再 02_data.sql
-- MySQL 8.x：mysql -u root -p < db/01_schema.sql && mysql -u root -p < db/02_data.sql

CREATE DATABASE IF NOT EXISTS score_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE score_db;

DROP TABLE IF EXISTS score;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS student;

-- 学生表：学号为主键，成绩表通过学号关联
CREATE TABLE student (
    student_no VARCHAR(20) NOT NULL COMMENT '学号',
    name       VARCHAR(50) NOT NULL COMMENT '姓名',
    class_name VARCHAR(50)          COMMENT '班级',
    PRIMARY KEY (student_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '学生信息';

-- 用户表：教师/学生共用一个登录入口，用 role 区分
CREATE TABLE `user` (
    id         INT          NOT NULL AUTO_INCREMENT,
    username   VARCHAR(50)  NOT NULL COMMENT '登录名',
    password   VARCHAR(100) NOT NULL COMMENT '密码摘要（MD5，32 位十六进制）',
    role       VARCHAR(20)  NOT NULL COMMENT 'teacher / student',
    student_no VARCHAR(20)           COMMENT '仅学生账号有值',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    CONSTRAINT fk_user_student FOREIGN KEY (student_no) REFERENCES student (student_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '登录账号';

-- 成绩表：一个学生一门课一条记录
CREATE TABLE score (
    id          INT         NOT NULL AUTO_INCREMENT,
    student_no  VARCHAR(20) NOT NULL COMMENT '学号',
    course_name VARCHAR(50) NOT NULL COMMENT '课程名',
    score       DOUBLE      NOT NULL COMMENT '分数 0-100',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_course (student_no, course_name),
    KEY idx_score_course (course_name),
    CONSTRAINT fk_score_student FOREIGN KEY (student_no) REFERENCES student (student_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '成绩';
