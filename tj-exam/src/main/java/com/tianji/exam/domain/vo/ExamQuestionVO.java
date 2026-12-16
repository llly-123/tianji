package com.tianji.exam.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

@Data
@ApiModel("题目详情")
public class ExamQuestionVO {
    @ApiModelProperty("题目id")
    private Long id;
    @ApiModelProperty("题目名称")
    private String name;
    @ApiModelProperty("题型：1单选 2多选 3不定项 4判断 5主观")
    private Integer type;
    @ApiModelProperty("题目分值")
    private Integer score;
    @ApiModelProperty("选项")
    private List<String> options;
    @ApiModelProperty("正确答案")
    private String answer;
    @ApiModelProperty("答案解析")
    private String analysis;
    @ApiModelProperty("难度：1简单 2中等 3困难")
    private Integer difficulty;
}
