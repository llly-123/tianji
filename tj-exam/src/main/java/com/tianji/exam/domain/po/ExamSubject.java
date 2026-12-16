package com.tianji.exam.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考试题目表
 * </p>
 *
 * @author author
 * @since 2026-12-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("exam_subject")
public class ExamSubject implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试记录id
     */
    private Long examId;

    /**
     * 题目id（tj_exam.question.id）
     */
    private Long subjectId;

    /**
     * 题型：1单选 2多选 3不定项 4判断 5主观
     */
    private Integer questionType;

    /**
     * 题目满分
     */
    private Integer subjectScore;

    /**
     * 学员答案，多选用逗号分隔，如 1,2,3
     */
    private String answer;

    /**
     * 是否答对
     */
    private Boolean correct;

    /**
     * 学员本题得分
     */
    private Integer score;

    /**
     * 老师评语
     */
    private String comment;


}
