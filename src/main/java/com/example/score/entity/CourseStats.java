package com.example.score.entity;

/**
 * 一门课程的统计结果（平均分、及格率、参考人数、及格人数）。
 * 供 ScoreServlet 统计页一次查询后使用，避免重复查询数据库。
 */
public class CourseStats {

    private final double avg;
    private final double passRate;
    private final int total;
    private final int passed;

    public CourseStats(double avg, double passRate, int total, int passed) {
        this.avg = avg;
        this.passRate = passRate;
        this.total = total;
        this.passed = passed;
    }

    public double getAvg() {
        return avg;
    }

    public double getPassRate() {
        return passRate;
    }

    public int getTotal() {
        return total;
    }

    public int getPassed() {
        return passed;
    }
}
