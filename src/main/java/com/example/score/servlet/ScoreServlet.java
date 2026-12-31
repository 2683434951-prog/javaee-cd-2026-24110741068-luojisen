package com.example.score.servlet;

import com.example.score.dao.ScoreDao;
import com.example.score.dao.StudentDao;
import com.example.score.entity.CourseStats;
import com.example.score.entity.Score;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 成绩控制器：
 * GET  /score?action=list   学生查看自己的成绩
 * GET  /score?action=stats  教师查看某门课的统计
 * POST /score?action=add    教师录入成绩
 */
@WebServlet("/score")
public class ScoreServlet extends HttpServlet {

    /** 课程下拉框的数据源，录入和统计共用，避免两处写死不一致 */
    public static final List<String> COURSES =
            Arrays.asList("Java程序设计", "数据库原理");

    private final ScoreDao scoreDao = new ScoreDao();
    private final StudentDao studentDao = new StudentDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("list".equals(action)) {
                showList(req, resp);
            } else if ("stats".equals(action)) {
                showStats(req, resp);
            } else if ("add".equals(action)) {
                showAddPage(req, resp);
            } else {
                resp.sendRedirect(req.getContextPath() + "/index.jsp");
            }
        } catch (Exception e) {
            throw new ServletException("查询成绩失败", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("add".equals(req.getParameter("action"))) {
            addScore(req, resp);
        } else {
            resp.sendRedirect(req.getContextPath() + "/index.jsp");
        }
    }

    /** 学生成绩每页条数 */
    private static final int PAGE_SIZE = 5;

    /** 教师打开录入成绩页面，先准备课程下拉选项 */
    private void showAddPage(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("courses", COURSES);
        req.getRequestDispatcher("/teacher/addScore.jsp").forward(req, resp);
    }

    /** 学生查看本人成绩，并算个人平均分（支持 page 参数分页） */
    private void showList(HttpServletRequest req, HttpServletResponse resp)
            throws Exception {
        HttpSession session = req.getSession(false);
        String studentNo = session == null ? null : (String) session.getAttribute("studentNo");
        if (studentNo == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?need=1");
            return;
        }

        int total = scoreDao.countByStudentNo(studentNo);
        int totalPages = (total == 0) ? 1 : (total + PAGE_SIZE - 1) / PAGE_SIZE;
        int page = parseInt(req.getParameter("page"), 1);
        if (page < 1) {
            page = 1;
        }
        if (page > totalPages) {
            page = totalPages;
        }

        List<Score> list = scoreDao.getByStudentNo(studentNo, (page - 1) * PAGE_SIZE, PAGE_SIZE);
        double avg = scoreDao.getAvgByStudentNo(studentNo);

        req.setAttribute("scores", list);
        req.setAttribute("count", total);
        req.setAttribute("avg", String.format("%.1f", avg));
        req.setAttribute("studentName", studentDao.getName(studentNo));
        req.setAttribute("page", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("pageSize", PAGE_SIZE);
        req.getRequestDispatcher("/student/myScores.jsp").forward(req, resp);
    }

    /** 教师查看课程平均分、及格率及成绩明细 */
    private void showStats(HttpServletRequest req, HttpServletResponse resp)
            throws Exception {
        String courseName = req.getParameter("courseName");
        if (courseName == null || !COURSES.contains(courseName)) {
            courseName = COURSES.get(0);
        }

        CourseStats stats = scoreDao.getStats(courseName);
        List<Score> records = scoreDao.getByCourse(courseName);

        req.setAttribute("courseName", courseName);
        req.setAttribute("courses", COURSES);
        req.setAttribute("avg", String.format("%.1f", stats.getAvg()));
        req.setAttribute("passRate", String.format("%.1f", stats.getPassRate()));
        req.setAttribute("count", stats.getTotal());
        req.setAttribute("passCount", stats.getPassed());
        req.setAttribute("records", records);
        req.getRequestDispatcher("/teacher/stats.jsp").forward(req, resp);
    }

    /** 教师录入成绩：参数校验 -> 学号存在性校验 -> 入库 */
    private void addScore(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String studentNo = trim(req.getParameter("studentNo"));
        String courseName = trim(req.getParameter("courseName"));
        String scoreText = trim(req.getParameter("score"));

        String error = null;
        double score = -1;
        if (studentNo.isEmpty()) {
            error = "学号不能为空";
        } else if (!COURSES.contains(courseName)) {
            error = "请选择正确的课程";
        } else {
            try {
                score = Double.parseDouble(scoreText);
                if (score < 0 || score > 100) {
                    error = "分数必须在 0 到 100 之间";
                }
            } catch (NumberFormatException e) {
                error = "分数必须是数字";
            }
        }

        try {
            if (error == null && !studentDao.exists(studentNo)) {
                error = "学号 " + studentNo + " 不存在，请先确认学生已建档";
            }
            if (error == null && scoreDao.exists(studentNo, courseName)) {
                error = "学号 " + studentNo + " 的《" + courseName + "》成绩已存在，请勿重复录入";
            }
            if (error == null) {
                scoreDao.addScore(studentNo, courseName, score);
            }
        } catch (Exception e) {
            throw new ServletException("录入成绩失败", e);
        }

        req.setAttribute("msg", error == null ? "录入成功" : error);
        req.setAttribute("ok", error == null);
        // 回显用户填过的内容，避免录入失败后表单被清空
        req.setAttribute("studentNo", studentNo);
        req.setAttribute("courseName", courseName);
        req.setAttribute("scoreValue", scoreText);
        req.setAttribute("courses", COURSES);
        req.getRequestDispatcher("/teacher/addScore.jsp").forward(req, resp);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static int parseInt(String s, int defaultValue) {
        if (s == null || s.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
