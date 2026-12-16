package com.tianji.exam.service;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.exam.domain.dto.ExamDTO;
import com.tianji.exam.domain.dto.ExamSubmitDTO;
import com.tianji.exam.domain.po.Exam;
import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.exam.domain.vo.ExamPageVO;
import com.tianji.exam.domain.vo.ExamSubjectVO;
import com.tianji.exam.domain.vo.ExamVO;

import java.util.List;

/**
 * <p>
 * 考试记录表 服务类
 * </p>
 *
 * @author author
 * @since 2026-12-10
 */
public interface IExamService extends IService<Exam> {

    //查询考试信息并开始考试
    ExamVO querySubjectsAndBeginExam(ExamDTO dto);

    //提交考试结果
    void submitExam(ExamSubmitDTO details);

    //分页查询我的考试记录
    PageDTO<ExamPageVO> pageQueryExamRecords(PageQuery query);

    //查询考试记录详情(每道题的作答情况)
    List<ExamSubjectVO> queryExamDetail(Long examId);
}
