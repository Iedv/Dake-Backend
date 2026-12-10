package com.example.demo.service;

import com.example.demo.dto.QuizResultRequest;
import com.example.demo.dto.QuizSubmitRequest;
import com.example.demo.entity.QuizResult;
import com.example.demo.entity.Student;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class QuizService {

    private final StudentRepository studentRepository;
    private final QuizQuestionBank questionBank;

    @Transactional
    public void recordQuizResult(QuizResultRequest request) {
        Student student = studentRepository.findById(request.username())
            .orElseThrow(() -> new BusinessException("用户不存在"));

        if (student.getQuizResults() == null) {
            student.setQuizResults(new ArrayList<>());
        }

        QuizResult result = new QuizResult();
        result.setStudent(student);
        result.setQuestionId(request.questionId());
        result.setCorrect(request.isCorrect());
        student.getQuizResults().add(result);
    }

    /**
     * 服务端判题：由后端根据题库判定对错，并按 {@link #recordQuizResult} 的方式落库。
     *
     * @return 是否答对
     */
    @Transactional
    public boolean submitQuiz(QuizSubmitRequest request) {
        Student student = studentRepository.findById(request.username())
            .orElseThrow(() -> new BusinessException("用户不存在"));

        boolean correct = questionBank.isCorrect(request.questionId(), request.answer());

        if (student.getQuizResults() == null) {
            student.setQuizResults(new ArrayList<>());
        }

        QuizResult result = new QuizResult();
        result.setStudent(student);
        result.setQuestionId(request.questionId());
        result.setCorrect(correct);
        student.getQuizResults().add(result);

        return correct;
    }
}
