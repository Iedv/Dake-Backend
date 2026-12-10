package com.example.demo.repository;

import com.example.demo.entity.ScoringExperiment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ScoringExperimentRepository extends JpaRepository<ScoringExperiment, Long> {

    Optional<ScoringExperiment> findByStudentUsernameAndExperimentId(String username, String experimentId);

    List<ScoringExperiment> findByExperimentIdOrderByScoreDesc(String experimentId);

    /**
     * 学生总分投影，供排行榜和综合大屏使用（不改变原有查询）。
     */
    interface StudentTotalScore {
        String getUsername();

        long getTotalScore();
    }

    /**
     * 按学生汇总所有评分实验分数，总分降序、用户名升序。
     */
    @Query("select s.student.username as username, sum(s.score) as totalScore "
        + "from ScoringExperiment s "
        + "group by s.student.username "
        + "order by sum(s.score) desc, s.student.username asc")
    List<StudentTotalScore> findTotalScores();
}
