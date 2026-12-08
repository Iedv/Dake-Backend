package com.example.demo.service;

import com.example.demo.dto.QuizResultView;
import com.example.demo.dto.ScoringExperimentView;
import com.example.demo.dto.StudentDetailResponse;
import com.example.demo.dto.StudentSummaryResponse;
import com.example.demo.dto.TimingExperimentView;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExcelExportService {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AdminService adminService;

    public byte[] export() throws IOException {
        List<StudentSummaryResponse> summaries = adminService.listStudents();
        List<StudentDetailResponse> details = summaries.stream()
            .map(summary -> adminService.getStudent(summary.username()))
            .toList();

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle headerStyle = createHeaderStyle(workbook);

            writeSummarySheet(workbook, headerStyle, summaries);
            writeTimingSheet(workbook, headerStyle, details);
            writeScoringSheet(workbook, headerStyle, details);
            writeQuizSheet(workbook, headerStyle, details);

            workbook.write(output);
            return output.toByteArray();
        }
    }

    private CellStyle createHeaderStyle(XSSFWorkbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private void writeSummarySheet(
        XSSFWorkbook workbook,
        CellStyle headerStyle,
        List<StudentSummaryResponse> summaries
    ) {
        Sheet sheet = workbook.createSheet("学生汇总");
        writeHeader(sheet, headerStyle,
            "用户名", "登录时长(次)", "计时实验数", "评分实验数", "答题数", "答对数", "错误总数", "平均分");

        int rowIndex = 1;
        for (StudentSummaryResponse summary : summaries) {
            Row row = sheet.createRow(rowIndex++);
            write(row, 0, summary.username());
            write(row, 1, summary.loginDuration());
            write(row, 2, summary.timingExperimentCount());
            write(row, 3, summary.scoringExperimentCount());
            write(row, 4, summary.quizCount());
            write(row, 5, summary.correctQuizCount());
            write(row, 6, summary.totalErrors());
            write(row, 7, summary.averageScore());
        }
        autoSize(sheet, 8);
    }

    private void writeTimingSheet(
        XSSFWorkbook workbook,
        CellStyle headerStyle,
        List<StudentDetailResponse> details
    ) {
        Sheet sheet = workbook.createSheet("计时实验");
        writeHeader(sheet, headerStyle,
            "用户名", "实验ID", "尝试次数", "开始时间", "结束时间", "提示点击时间",
            "用时(秒)", "错误次数", "步骤时间");

        int rowIndex = 1;
        for (StudentDetailResponse detail : details) {
            for (TimingExperimentView experiment : detail.timingExperiments()) {
                Row row = sheet.createRow(rowIndex++);
                write(row, 0, detail.username());
                write(row, 1, experiment.experimentId());
                write(row, 2, experiment.attempt());
                write(row, 3, format(experiment.startTime()));
                write(row, 4, format(experiment.endTime()));
                write(row, 5, format(experiment.hintClickTime()));
                write(row, 6, experiment.duration());
                write(row, 7, experiment.errorCount());
                write(row, 8, formatSteps(experiment.steps()));
            }
        }
        autoSize(sheet, 9);
    }

    private void writeScoringSheet(
        XSSFWorkbook workbook,
        CellStyle headerStyle,
        List<StudentDetailResponse> details
    ) {
        Sheet sheet = workbook.createSheet("评分实验");
        writeHeader(sheet, headerStyle,
            "用户名", "实验ID", "分数", "排名", "开始时间", "结束时间");

        int rowIndex = 1;
        for (StudentDetailResponse detail : details) {
            for (ScoringExperimentView experiment : detail.scoringExperiments()) {
                Row row = sheet.createRow(rowIndex++);
                write(row, 0, detail.username());
                write(row, 1, experiment.experimentId());
                write(row, 2, experiment.score());
                write(row, 3, experiment.rank());
                write(row, 4, format(experiment.startTime()));
                write(row, 5, format(experiment.endTime()));
            }
        }
        autoSize(sheet, 6);
    }

    private void writeQuizSheet(
        XSSFWorkbook workbook,
        CellStyle headerStyle,
        List<StudentDetailResponse> details
    ) {
        Sheet sheet = workbook.createSheet("答题记录");
        writeHeader(sheet, headerStyle, "用户名", "题目ID", "是否正确");

        int rowIndex = 1;
        for (StudentDetailResponse detail : details) {
            for (QuizResultView quiz : detail.quizResults()) {
                Row row = sheet.createRow(rowIndex++);
                write(row, 0, detail.username());
                write(row, 1, quiz.questionId());
                write(row, 2, quiz.correct() ? "是" : "否");
            }
        }
        autoSize(sheet, 3);
    }

    private void writeHeader(Sheet sheet, CellStyle style, String... titles) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(titles[i]);
            cell.setCellStyle(style);
        }
    }

    private void write(Row row, int column, Object value) {
        Cell cell = row.createCell(column);
        if (value == null) {
            cell.setCellValue("");
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else {
            cell.setCellValue(value.toString());
        }
    }

    private String format(LocalDateTime time) {
        return time == null ? "" : DATE_TIME_FORMAT.format(time);
    }

    private String formatSteps(Map<String, LocalDateTime> steps) {
        if (steps == null || steps.isEmpty()) {
            return "";
        }
        return steps.entrySet().stream()
            .sorted(Map.Entry.comparingByValue())
            .map(entry -> entry.getKey() + "=" + DATE_TIME_FORMAT.format(entry.getValue()))
            .collect(Collectors.joining("; "));
    }

    private void autoSize(Sheet sheet, int columns) {
        for (int i = 0; i < columns; i++) {
            sheet.autoSizeColumn(i);
            int width = Math.min(sheet.getColumnWidth(i) + 512, 15000);
            sheet.setColumnWidth(i, width);
        }
    }
}
