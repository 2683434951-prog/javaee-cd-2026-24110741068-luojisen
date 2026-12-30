package com.example.score.dao;

import com.example.score.entity.CourseStats;
import com.example.score.entity.Score;
import com.example.score.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 成绩数据访问层。所有 SQL 都用 PreparedStatement，参数用 ? 占位，防 SQL 注入。
 */
public class ScoreDao {

    /**
     * 新增一条成绩。同一学生同一课程只能有一条记录（数据库里也有唯一索引兜底）。
     */
    public boolean addScore(String studentNo, String courseName, double score) throws SQLException {
        String sql = "INSERT INTO score (student_no, course_name, score) VALUES (?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentNo);
            ps.setString(2, courseName);
            ps.setDouble(3, score);
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 某学生某门课是否已经录入过成绩。
     */
    public boolean exists(String studentNo, String courseName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM score WHERE student_no = ? AND course_name = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentNo);
            ps.setString(2, courseName);
            rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 查询某学生的所有成绩（不分页，供自检接口/兼容旧调用）。
     */
    public List<Score> getByStudentNo(String studentNo) throws SQLException {
        return getByStudentNo(studentNo, 0, Integer.MAX_VALUE);
    }

    /**
     * 分页查询某学生成绩，按课程名排序。
     *
     * @param offset 起始偏移（从 0 开始）
     * @param limit  每页条数
     */
    public List<Score> getByStudentNo(String studentNo, int offset, int limit) throws SQLException {
        if (offset < 0) {
            offset = 0;
        }
        if (limit <= 0) {
            limit = 10;
        }
        String sql = "SELECT id, student_no, course_name, score FROM score "
                + "WHERE student_no = ? ORDER BY course_name LIMIT ?, ?";
        List<Score> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentNo);
            ps.setInt(2, offset);
            ps.setInt(3, limit);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapScore(rs));
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 某学生的成绩总条数（分页总页数计算用）。
     */
    public int countByStudentNo(String studentNo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM score WHERE student_no = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentNo);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 某学生的个人平均分，没有记录时返回 0。
     */
    public double getAvgByStudentNo(String studentNo) throws SQLException {
        String sql = "SELECT AVG(score) FROM score WHERE student_no = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentNo);
            rs = ps.executeQuery();
            if (rs.next()) {
                double avg = rs.getDouble(1);
                return rs.wasNull() ? 0 : avg;
            }
            return 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 查询某门课的全部成绩（含学生姓名），用于统计页的明细表。
     */
    public List<Score> getByCourse(String courseName) throws SQLException {
        String sql = "SELECT sc.id, sc.student_no, st.name AS student_name, "
                + "sc.course_name, sc.score "
                + "FROM score sc JOIN student st ON sc.student_no = st.student_no "
                + "WHERE sc.course_name = ? ORDER BY sc.student_no";
        List<Score> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseName);
            rs = ps.executeQuery();
            while (rs.next()) {
                Score s = mapScore(rs);
                s.setStudentName(rs.getString("student_name"));
                list.add(s);
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 一门课程的统计结果：一次 SQL 同时取平均分、总人数、及格人数和及格率。
     * 没有记录时平均分、及格率、人数均为 0。
     */
    public CourseStats getStats(String courseName) throws SQLException {
        String sql = "SELECT AVG(score) AS avg_score, COUNT(*) AS total, "
                + "SUM(CASE WHEN score >= 60 THEN 1 ELSE 0 END) AS passed "
                + "FROM score WHERE course_name = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseName);
            rs = ps.executeQuery();
            if (rs.next()) {
                double avg = rs.getDouble("avg_score");
                if (rs.wasNull()) {
                    avg = 0;
                }
                int total = rs.getInt("total");
                int passed = rs.getInt("passed");
                double passRate = (total == 0) ? 0 : (passed * 100.0 / total);
                return new CourseStats(avg, passRate, total, passed);
            }
            return new CourseStats(0, 0, 0, 0);
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 某门课的平均分。没有记录时返回 0。
     */
    public double getAvg(String courseName) throws SQLException {
        return getStats(courseName).getAvg();
    }

    /**
     * 某门课的参考人数。
     */
    public int getCount(String courseName) throws SQLException {
        return getStats(courseName).getTotal();
    }

    /**
     * 某门课的及格率，返回百分数值（例如 60.0 表示 60%）。
     * 总数为 0 时返回 0，避免除零。
     */
    public double getPassRate(String courseName) throws SQLException {
        return getStats(courseName).getPassRate();
    }

    private Score mapScore(ResultSet rs) throws SQLException {
        Score s = new Score();
        s.setId(rs.getInt("id"));
        s.setStudentNo(rs.getString("student_no"));
        s.setCourseName(rs.getString("course_name"));
        s.setScore(rs.getDouble("score"));
        return s;
    }
}
