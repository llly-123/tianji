package com.tianji.exam.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考试记录表
 * </p>
 *
 * @author author
 * @since 2026-12-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("exam")
public class Exam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 考试记录id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试人id
     */
    private Long userId;

    /**
     * 课程id
     */
    private Long courseId;

    /**
     * 章id
     */
    private Long chapterId;

    /**
     * 小节id（练习/考试都挂在节上）
     */
    private Long sectionId;

    /**
     * 考试类型：1-练习，2-考试
     */
    private Integer type;

    /**
     * 本次得分，未提交为 NULL
     */
    private Integer score;

    /**
     * 本次总分
     */
    private Integer totalScore;

    /**
     * 仅考试(type=2)填1，练习为NULL；配合唯一索引实现考试仅一次
     */
    private Integer onceKey;

    /**
     * 开始考试时间
     */
    private LocalDateTime createTime;

    /**
     * 提交时间，NULL 表示未提交
     */
    private LocalDateTime submitTime;


}
