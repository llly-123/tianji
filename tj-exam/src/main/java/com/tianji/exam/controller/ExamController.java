package com.tianji.exam.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.exam.domain.dto.ExamDTO;
import com.tianji.exam.domain.dto.ExamSubmitDTO;
import com.tianji.exam.domain.vo.ExamPageVO;
import com.tianji.exam.domain.vo.ExamSubjectVO;
import com.tianji.exam.domain.vo.ExamVO;
import com.tianji.exam.service.IExamService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * <p>
 * 考试记录表 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-12-10
 */
@Api(value = "考试相关接口")
@RestController
@RequestMapping("/exams")
@RequiredArgsConstructor
public class ExamController {
    private final IExamService examService;

    @ApiOperation("查询考试信息,并开始考试")
    @PostMapping
    public ExamVO querySubjectsAndBeginExam(@RequestBody ExamDTO dto){
        return examService.querySubjectsAndBeginExam(dto);
    }

    @ApiOperation("提交考试结果")
    @PostMapping("/details")
    public void submitExam(@RequestBody @Valid ExamSubmitDTO details){
        examService.submitExam(details);
    }

    @ApiOperation("分页查询我的考试记录")
    @GetMapping("/page")
    public PageDTO<ExamPageVO> pageQueryExamRecords(PageQuery query) {
        return examService.pageQueryExamRecords(query);
    }

    @ApiOperation("查询考试记录详情")
    @GetMapping("/{id}")
    public List<ExamSubjectVO> queryExamDetail(@PathVariable("id") Long id) {
        return examService.queryExamDetail(id);
    }

}
