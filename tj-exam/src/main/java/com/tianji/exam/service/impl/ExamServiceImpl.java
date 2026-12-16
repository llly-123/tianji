package com.tianji.exam.service.impl;

import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.client.course.CatalogueClient;
import com.tianji.api.client.course.CourseClient;
import com.tianji.api.client.learning.LearningClient;
import com.tianji.api.dto.course.CataSimpleInfoDTO;
import com.tianji.api.dto.course.CourseSimpleInfoDTO;
import com.tianji.api.dto.exam.QuestionDTO;
import com.tianji.api.dto.leanring.LearningRecordFormDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.DbException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.exam.domain.dto.ExamDTO;
import com.tianji.exam.domain.dto.ExamDetailDTO;
import com.tianji.exam.domain.dto.ExamFormDTO;
import com.tianji.exam.domain.dto.ExamSubmitDTO;
import com.tianji.exam.domain.po.Exam;
import com.tianji.exam.domain.po.ExamSubject;
import com.tianji.exam.domain.po.Question;
import com.tianji.exam.domain.vo.ExamPageVO;
import com.tianji.exam.domain.vo.ExamQuestionVO;
import com.tianji.exam.domain.vo.ExamSubjectVO;
import com.tianji.exam.domain.vo.ExamVO;
import com.tianji.exam.mapper.ExamMapper;
import com.tianji.exam.service.IExamService;
import com.tianji.exam.service.IExamSubjectService;
import com.tianji.exam.service.IQuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 考试记录表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-12-10
 */
@Service
@RequiredArgsConstructor
public class ExamServiceImpl extends ServiceImpl<ExamMapper, Exam> implements IExamService {

    private final LearningClient learningClient;
    private final IQuestionService questionService;
    private final IExamSubjectService examSubjectService;
    private final CourseClient courseClient;
    private final CatalogueClient catalogueClient;

    @Override
    @Transactional
    public ExamVO querySubjectsAndBeginExam(ExamDTO dto) {
        // 1.参数校验
        if (dto == null || dto.getCourseId() == null || dto.getSectionId() == null || dto.getType() == null) {
            throw new BadRequestException("信息不全，无法开始考试");
        }
        Long userId = UserContext.getUser();
        Long courseId = dto.getCourseId();
        Long sectionId = dto.getSectionId();
        boolean isExam = Integer.valueOf(2).equals(dto.getType());

        // 2.校验权限：必须购买/报名过该课程
        if (learningClient.isLessonValid(courseId) == null) {
            throw new BadRequestException("没有考试权限，请先购买课程");
        }

        // 3.一次查出该用户在该小节下的全部考试/练习记录，后面两个判断共用
        List<Exam> records = lambdaQuery()
                .eq(Exam::getUserId, userId)
                .eq(Exam::getSectionId, sectionId)
                .list();

        // 4.确定本次使用的考试记录
        Exam exam = null;
        if (isExam) {
            // 4.1.已经交过卷 → 考试只能考一次
            boolean submitted = records.stream()
                    .anyMatch(r -> Integer.valueOf(2).equals(r.getType()) && r.getSubmitTime() != null);
            if (submitted) {
                throw new BadRequestException("不可以重复考试");
            }
            // 4.2.存在未交卷的考试 → 复用同一场（中途退出再进来）
            exam = records.stream()
                    .filter(r -> Integer.valueOf(2).equals(r.getType()) && r.getSubmitTime() == null)
                    .max(Comparator.comparing(Exam::getId))
                    .orElse(null);
        }
        // 4.3.练习可以重复多次，每次开新的；exam 为 null 时下面统一新建

        // 5.查询题目
        List<QuestionDTO> questionDTOS = questionService.queryQuestionByBizId(sectionId);
        if (CollUtils.isEmpty(questionDTOS)) {
            throw new BadRequestException("该小节没有练习题");
        }
        List<ExamFormDTO> questions = BeanUtils.copyList(questionDTOS, ExamFormDTO.class);

        // 6.需要新建时插入一条考试记录（只插 exam，明细等交卷再写）
        if (exam == null) {
            exam = new Exam()
                    .setUserId(userId)
                    .setCourseId(courseId)
                    .setSectionId(sectionId)
                    .setType(dto.getType())
                    // 考试填 1，练习留 null：配合 uk_user_section_once 唯一索引保证考试仅一次
                    .setOnceKey(isExam ? 1 : null)
                    .setCreateTime(LocalDateTime.now());
            boolean success = save(exam);
            if (!success) {
                throw new DbException("新增考试记录失败");
            }
        }

        // 7.封装返回
        ExamVO vo = new ExamVO();
        vo.setId(exam.getId());
        vo.setQuestions(questions);
        return vo;
    }

    @Override
    @Transactional
    public void submitExam(ExamSubmitDTO details) {
        Exam exam = checkExam(details.getId());
        List<ExamSubject> subjects = grade(details.getExamDetails(), exam);
        saveResult(exam, subjects);
        notifyLearning(exam);
    }

    //校验：存在、属于我、未提交
    private Exam checkExam(Long examId) {
        if (examId == null) {
            throw new BadRequestException("没有id,无法提交");
        }
        Exam exam = getById(examId);
        if (exam == null) {
            throw new BadRequestException("没有这场考试");
        }
        if (!Objects.equals(exam.getUserId(), UserContext.getUser())) {
            throw new BadRequestException("这场考试不属于该用户");
        }
        if (exam.getSubmitTime() != null) {
            throw new BadRequestException("不允许重复提交");
        }
        return exam;
    }

    // 查题 + 批阅，返回答题明细（每题带满分、对错、得分）
    private List<ExamSubject> grade(List<ExamDetailDTO> answers, Exam exam) {
        if (CollUtils.isEmpty(answers)) {
            throw new BadRequestException("没有答题内容");
        }
        List<Long> ids = answers.stream().map(ExamDetailDTO::getQuestionId).collect(Collectors.toList());
        Map<Long, QuestionDTO> questionMap = questionService.queryQuestionByIds(ids).stream()
                .collect(Collectors.toMap(QuestionDTO::getId, q -> q));

        List<ExamSubject> subjects = new ArrayList<>(answers.size());
        for (ExamDetailDTO a : answers) {
            QuestionDTO question = questionMap.get(a.getQuestionId());
            if (question == null) {
                continue;
            }
            int subjectScore = question.getScore() == null ? 0 : question.getScore();
            boolean correct = normalizeAnswer(a.getAnswer())
                    .equals(normalizeAnswer(question.getAnswer()));
            subjects.add(new ExamSubject()
                    .setExamId(exam.getId())
                    .setSubjectId(a.getQuestionId())
                    .setQuestionType(a.getQuestionType())
                    .setSubjectScore(subjectScore)
                    .setAnswer(a.getAnswer())
                    .setCorrect(correct)
                    .setScore(correct ? subjectScore : 0));
        }
        return subjects;
    }

    // 落库：明细、整场得分、题目统计
    private void saveResult(Exam exam, List<ExamSubject> subjects) {
        if (CollUtils.isEmpty(subjects)) {
            return;
        }
        // 1.批量插入明细
        if (!examSubjectService.saveBatch(subjects)) {
            throw new DbException("保存答题明细失败");
        }
        // 2.回写得分与交卷时间（isNull 保证并发只成功一次）
        int totalScore = subjects.stream().mapToInt(ExamSubject::getSubjectScore).sum();
        int gotScore = subjects.stream().mapToInt(ExamSubject::getScore).sum();
        boolean success = lambdaUpdate()
                .set(Exam::getScore, gotScore)
                .set(Exam::getTotalScore, totalScore)
                .set(Exam::getSubmitTime, LocalDateTime.now())
                .eq(Exam::getId, exam.getId())
                .isNull(Exam::getSubmitTime)
                .update();
        if (!success) {
            throw new BadRequestException("不允许重复提交");
        }
        // 3.更新题目作答统计
        List<Long> allIds = subjects.stream().map(ExamSubject::getSubjectId).collect(Collectors.toList());
        questionService.lambdaUpdate()
                .setSql("answer_times = answer_times + 1")
                .in(Question::getId, allIds)
                .update();
        List<Long> correctIds = subjects.stream()
                .filter(s -> Boolean.TRUE.equals(s.getCorrect()))
                .map(ExamSubject::getSubjectId).collect(Collectors.toList());
        if (CollUtils.isNotEmpty(correctIds)) {
            questionService.lambdaUpdate()
                    .setSql("correct_times = correct_times + 1")
                    .in(Question::getId, correctIds)
                    .update();
        }
    }

    // 通知 learning：考试小节学完了（练习不发，避免重复学习记录）
    private void notifyLearning(Exam exam) {
        if (!Integer.valueOf(2).equals(exam.getType())) {
            return;
        }
        Long lessonId = learningClient.isLessonValid(exam.getCourseId());
        if (lessonId == null) {
            return;
        }
        LearningRecordFormDTO dto = new LearningRecordFormDTO();
        dto.setLessonId(lessonId);
        dto.setSectionId(exam.getSectionId());
        dto.setSectionType(2);          // SectionType.EXAM
        dto.setMoment(0);
        dto.setDuration(0);
        dto.setCommitTime(LocalDateTime.now());
        learningClient.addLearningRecord(dto);
    }

    // 答案归一化：多选顺序无关
    private String normalizeAnswer(String answer) {
        if (answer == null) {
            return "";
        }
        return Arrays.stream(answer.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).sorted()
                .collect(Collectors.joining(","));
    }

    @Override
    public PageDTO<ExamPageVO> pageQueryExamRecords(PageQuery query) {
        Long userId = UserContext.getUser();
        // 1.分页查当前用户已交卷的记录（未交卷的没成绩，个人中心不展示）
        Page<Exam> page = lambdaQuery()
                .eq(Exam::getUserId, userId)
                .isNotNull(Exam::getSubmitTime)
                .page(query.toMpPage(OrderItem.desc("submit_time")));
        List<Exam> records = page.getRecords();
        if (CollUtils.isEmpty(records)) {
            return PageDTO.empty(page);
        }
        // 2.批量查课程名、小节名
        Set<Long> courseIds = records.stream().map(Exam::getCourseId).collect(Collectors.toSet());
        Set<Long> sectionIds = records.stream().map(Exam::getSectionId).collect(Collectors.toSet());
        Map<Long, String> courseNameMap = courseClient.getSimpleInfoList(courseIds).stream()
                .collect(Collectors.toMap(CourseSimpleInfoDTO::getId, CourseSimpleInfoDTO::getName));
        Map<Long, String> sectionNameMap = catalogueClient.batchQueryCatalogue(sectionIds).stream()
                .collect(Collectors.toMap(CataSimpleInfoDTO::getId, CataSimpleInfoDTO::getName));
        // 3.封装
        List<ExamPageVO> list = new ArrayList<>(records.size());
        for (Exam e : records) {
            ExamPageVO vo = new ExamPageVO();
            vo.setId(e.getId());
            vo.setType(e.getType());
            vo.setScore(e.getScore());
            vo.setCommitTime(e.getSubmitTime());
            vo.setDuration(durationSeconds(e));
            vo.setCourseName(courseNameMap.getOrDefault(e.getCourseId(), ""));
            vo.setSectionName(sectionNameMap.getOrDefault(e.getSectionId(), ""));
            list.add(vo);
        }
        return PageDTO.of(page, list);
    }

    @Override
    public List<ExamSubjectVO> queryExamDetail(Long examId) {
        // 1.校验记录存在且属于当前用户（否则能看别人的答案）
        Exam exam = getById(examId);
        if (exam == null || !Objects.equals(exam.getUserId(), UserContext.getUser())) {
            throw new BadRequestException("考试记录不存在");
        }
        // 2.查答题明细
        List<ExamSubject> subjects = examSubjectService.lambdaQuery()
                .eq(ExamSubject::getExamId, examId)
                .list();
        if (CollUtils.isEmpty(subjects)) {
            return CollUtils.emptyList();
        }
        // 3.批量查题目（含选项、正确答案、解析）
        List<Long> questionIds = subjects.stream()
                .map(ExamSubject::getSubjectId).collect(Collectors.toList());
        Map<Long, QuestionDTO> questionMap = questionService.queryQuestionByIds(questionIds).stream()
                .collect(Collectors.toMap(QuestionDTO::getId, q -> q));
        // 4.封装
        List<ExamSubjectVO> list = new ArrayList<>(subjects.size());
        for (ExamSubject s : subjects) {
            ExamSubjectVO vo = new ExamSubjectVO();
            vo.setAnswer(s.getAnswer());
            vo.setComment(s.getComment());
            vo.setCorrect(s.getCorrect());
            vo.setScore(s.getScore());
            QuestionDTO q = questionMap.get(s.getSubjectId());
            if (q != null) {
                ExamQuestionVO qv = new ExamQuestionVO();
                qv.setId(q.getId());
                qv.setName(q.getName());
                qv.setType(q.getType() == null ? null : Integer.valueOf(q.getType()));
                qv.setScore(q.getScore());
                qv.setOptions(q.getOptions());
                qv.setAnswer(q.getAnswer());
                qv.setAnalysis(q.getAnalysis());
                qv.setDifficulty(q.getDifficulty());
                vo.setQuestion(qv);
            }
            list.add(vo);
        }
        return list;
    }

    // 考试用时（秒）= 提交时间 - 开始时间
    private Integer durationSeconds(Exam e) {
        if (e.getCreateTime() == null || e.getSubmitTime() == null) {
            return 0;
        }
        return (int) Duration.between(e.getCreateTime(), e.getSubmitTime()).getSeconds();
    }
}