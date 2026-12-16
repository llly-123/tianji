package com.tianji.exam.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(description = "单题答题内容")
public class ExamDetailDTO {

    @ApiModelProperty("题目id")
    private Long questionId;

    @ApiModelProperty("学员答案，单选如 1，多选如 1,2")
    private String answer;

    @ApiModelProperty("题型：1单选 2多选 3不定项 4判断 5主观")
    private Integer questionType;
}
