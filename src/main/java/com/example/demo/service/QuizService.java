package com.example.demo.service;

import com.example.demo.dto.QuizResultRequest;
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
}
